package com.qurani.app.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig
import com.qurani.app.data.model.RecitationPace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

sealed interface VoiceEngineState {
    data object Idle : VoiceEngineState
    data object UnpackingModel : VoiceEngineState
    data object Ready : VoiceEngineState
    data object Listening : VoiceEngineState
    data class Error(val message: String) : VoiceEngineState
}

/**
 * Offline Quranic ASR Engine supporting:
 * - Built-in Sherpa-ONNX Abdou/quran-asr-small (36 MB int8 Zipformer CTC)
 * - Downloadable Sherpa-ONNX NeMo CTC packs (QuranKarim ~88 MB with full Tashkeel)
 * - Downloadable ONNX Runtime packs (FastConformer INT8 / Wav2Vec2 CTC INT8)
 *
 * Uses a dual-coroutine architecture:
 * 1) Continuous AudioRecord reader coroutine (zero dropped frames while decoding).
 * 2) Adaptive sliding-window decoder coroutine tuned for Hadr (fast), Balanced, or Tartil (slow/madd).
 */
class SherpaRecitationEngine(private val context: Context) {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recognizer: OfflineRecognizer? = null
    private val onnxEngine = OnnxQuranEngine()
    private var loadedPackId: String = ""
    private var loadedEngineType: VoiceEngineType = VoiceEngineType.SHERPA_ZIPFORMER

    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var recordingJob: Job? = null
    private var decodeJob: Job? = null

    private val bufferLock = Any()
    // Zero-allocation primitive rolling PCM buffer (prevents Float boxing GC spikes)
    private val maxRingCap = 48000
    private val ringArray = FloatArray(maxRingCap)
    private var ringCount = 0
    @Volatile private var ringWriteSeq: Long = 0L
    @Volatile private var lastDecodedRingSeq: Long = -1L

    private fun ringClear() {
        ringCount = 0
    }

    private fun ringAppend(src: FloatArray, len: Int) {
        if (len >= maxRingCap) {
            System.arraycopy(src, len - maxRingCap, ringArray, 0, maxRingCap)
            ringCount = maxRingCap
            return
        }
        val overflow = (ringCount + len) - maxRingCap
        if (overflow > 0) {
            System.arraycopy(ringArray, overflow, ringArray, 0, ringCount - overflow)
            ringCount -= overflow
        }
        System.arraycopy(src, 0, ringArray, ringCount, len)
        ringCount += len
        ringWriteSeq++
    }

    private fun ringTrimLast(keep: Int) {
        val k = keep.coerceIn(0, ringCount)
        if (k == ringCount) return
        if (k == 0) {
            ringCount = 0
            return
        }
        System.arraycopy(ringArray, ringCount - k, ringArray, 0, k)
        ringCount = k
    }

    private fun ringSnapshot(): FloatArray {
        val out = FloatArray(ringCount)
        System.arraycopy(ringArray, 0, out, 0, ringCount)
        return out
    }
    @Volatile private var hasActiveSpeechForDecode: Boolean = false
    @Volatile private var speechEndedJustNow: Boolean = false
    @Volatile private var immediateFlushRequested: Boolean = false
    private var lastEmittedTranscript: String = ""
    private var lastEmittedAtMs: Long = 0L
    @Volatile private var activeVadLabel: String = "local"
    private val vadDetector = SileroVadDetector(context)

    fun requestImmediateFlush() {
        immediateFlushRequested = true
    }

    private val _state = MutableStateFlow<VoiceEngineState>(VoiceEngineState.Idle)
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    private val _partialTranscript = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val partialTranscript: SharedFlow<String> = _partialTranscript.asSharedFlow()

    private val _lastChunkDurationHintMs = MutableStateFlow(0L)
    val lastChunkDurationHintMs: StateFlow<Long> = _lastChunkDurationHintMs.asStateFlow()

    private val _lastErrorDetail = MutableStateFlow<String?>(null)
    val lastErrorDetail: StateFlow<String?> = _lastErrorDetail.asStateFlow()

    private val _engineDiagnostics = MutableStateFlow("pack=builtin | status=idle")
    val engineDiagnostics: StateFlow<String> = _engineDiagnostics.asStateFlow()

    fun initModel(
        modelDir: String = "asr-quran",
        packId: String = "builtin",
        packDir: File? = null,
        engineType: VoiceEngineType = VoiceEngineType.SHERPA_ZIPFORMER,
        onReady: () -> Unit = {}
    ) {
        val alreadyLoaded = loadedPackId == packId && when (engineType) {
            VoiceEngineType.SHERPA_ZIPFORMER, VoiceEngineType.SHERPA_NEMO_CTC -> recognizer != null
            VoiceEngineType.ONNX_FASTCONFORMER, VoiceEngineType.ONNX_WAV2VEC2 -> onnxEngine.isReady()
        }
        if (alreadyLoaded) {
            _state.value = VoiceEngineState.Ready
            onReady()
            return
        }

        _state.value = VoiceEngineState.UnpackingModel
        engineScope.launch {
            try {
                _lastErrorDetail.value = null
                runCatching { recognizer?.release() }
                recognizer = null
                onnxEngine.release()
        vadDetector.release()

                var fileInfo = "assets/asr-quran"
                when (engineType) {
                    VoiceEngineType.SHERPA_ZIPFORMER -> {
                        val modelPath = "$modelDir/model.int8.onnx"
                        val tokensPath = "$modelDir/tokens.txt"
                        context.assets.open(modelPath).close()
                        context.assets.open(tokensPath).close()

                        val config = OfflineRecognizerConfig(
                            featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                            modelConfig = OfflineModelConfig(
                                zipformerCtc = OfflineZipformerCtcModelConfig(model = modelPath),
                                tokens = tokensPath,
                                numThreads = 4,
                                provider = "cpu"
                            ),
                            decodingMethod = "greedy_search"
                        )
                        recognizer = OfflineRecognizer(assetManager = context.assets, config = config)
                    }

                    VoiceEngineType.SHERPA_NEMO_CTC -> {
                        val dir = requireNotNull(packDir) { "Missing pack directory" }
                        val modelFile = File(dir, "model.onnx")
                        val tokensFile = File(dir, "tokens.txt")
                        require(modelFile.exists() && tokensFile.exists()) {
                            "Downloaded pack files missing in ${dir.absolutePath}"
                        }
                        fileInfo = "model=${modelFile.length() / (1024 * 1024)}MB, tokens=${tokensFile.length() / 1024}KB"

                        val config = OfflineRecognizerConfig(
                            featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                            modelConfig = OfflineModelConfig(
                                nemo = OfflineNemoEncDecCtcModelConfig(model = modelFile.absolutePath),
                                tokens = tokensFile.absolutePath,
                                numThreads = 4,
                                provider = "cpu"
                            ),
                            decodingMethod = "greedy_search"
                        )
                        recognizer = OfflineRecognizer(config = config)
                    }

                    VoiceEngineType.ONNX_FASTCONFORMER,
                    VoiceEngineType.ONNX_WAV2VEC2 -> {
                        val dir = requireNotNull(packDir) { "Missing pack directory" }
                        val modelFile = File(dir, "model.onnx")
                        fileInfo = "model=${if (modelFile.exists()) modelFile.length() / (1024 * 1024) else 0}MB | ${onnxEngine.getTensorSummary()}"
                        onnxEngine.initPack(dir, engineType)
                        fileInfo = "model=${modelFile.length() / (1024 * 1024)}MB | ${onnxEngine.getTensorSummary()}"
                    }
                }
                loadedPackId = packId
                loadedEngineType = engineType
                _engineDiagnostics.value = "pack=$packId | engine=${engineType.name} | $fileInfo | ready"
                _state.value = VoiceEngineState.Ready
                onReady()
            } catch (t: Throwable) {
                loadedPackId = ""
                val detail = buildString {
                    appendLine("pack=$packId (${engineType.name})")
                    append("${t::class.java.simpleName}: ${t.message ?: "Unknown error"}")
                    t.cause?.let { c -> appendLine("\nCause: ${c::class.java.simpleName}: ${c.message}") }
                }
                _lastErrorDetail.value = detail
                _engineDiagnostics.value = "pack=$packId | FAILED: ${t::class.java.simpleName}: ${t.message}"
                _state.value = VoiceEngineState.Error(t.message ?: "Quran ASR model init failed")
            }
        }
    }

    fun startListening(
        modelDir: String = "asr-quran",
        packId: String = "builtin",
        packDir: File? = null,
        engineType: VoiceEngineType = VoiceEngineType.SHERPA_ZIPFORMER,
        noiseSuppressionEnabled: Boolean = true,
        fastResponseMode: Boolean = true,
        recitationPace: RecitationPace = RecitationPace.BALANCED,
        autoCalibrateMicSensitivity: Boolean = true,
        quietVoiceModeEnabled: Boolean = false,
        sileroVadEnabled: Boolean = true,
        onRawPcmFrame: ((ShortArray, Int) -> Unit)? = null
    ) {
        val readyForPack = loadedPackId == packId && when (engineType) {
            VoiceEngineType.SHERPA_ZIPFORMER, VoiceEngineType.SHERPA_NEMO_CTC -> recognizer != null
            VoiceEngineType.ONNX_FASTCONFORMER, VoiceEngineType.ONNX_WAV2VEC2 -> onnxEngine.isReady()
        }
        if (!readyForPack) {
            initModel(modelDir, packId, packDir, engineType) {
                startAudioCapture(noiseSuppressionEnabled, fastResponseMode, recitationPace, autoCalibrateMicSensitivity, quietVoiceModeEnabled, sileroVadEnabled, onRawPcmFrame)
            }
        } else {
            startAudioCapture(noiseSuppressionEnabled, fastResponseMode, recitationPace, autoCalibrateMicSensitivity, quietVoiceModeEnabled, sileroVadEnabled, onRawPcmFrame)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startAudioCapture(
        noiseSuppressionEnabled: Boolean,
        fastResponseMode: Boolean,
        recitationPace: RecitationPace,
        autoCalibrateMicSensitivity: Boolean,
        quietVoiceModeEnabled: Boolean,
        sileroVadEnabled: Boolean,
        onRawPcmFrame: ((ShortArray, Int) -> Unit)? = null
    ) {
        val hasEngine = recognizer != null || onnxEngine.isReady()
        if (!hasEngine) return
        stopListening()

        val sampleRate = 16000
        val minBufBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate)

        val primaryRec = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBufBytes * 2
            )
        }.getOrNull()
        val recorder = if (primaryRec != null && primaryRec.state == AudioRecord.STATE_INITIALIZED) {
            primaryRec
        } else {
            runCatching { primaryRec?.release() }
            runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBufBytes * 2
                )
            }.getOrNull()
        }

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            _state.value = VoiceEngineState.Error("Microphone unavailable")
            recorder?.release()
            return
        }

        audioRecord = recorder
        if (noiseSuppressionEnabled) {
            runCatching {
                if (NoiseSuppressor.isAvailable()) {
                    noiseSuppressor = NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
                }
            }
            runCatching {
                if (AcousticEchoCanceler.isAvailable()) {
                    echoCanceler = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
                }
            }
        }

        synchronized(bufferLock) {
            ringClear()
            ringWriteSeq = 0L
            lastDecodedRingSeq = -1L
        }
        hasActiveSpeechForDecode = false
        speechEndedJustNow = false

        recorder.startRecording()
        _state.value = VoiceEngineState.Listening

        val maxWindowSec = when (recitationPace) {
            RecitationPace.FAST_HADR -> 2.10f
            RecitationPace.BALANCED -> 2.50f
            RecitationPace.SLOW_TARTIL -> 3.00f
        }
        val maxWindowSamples = (sampleRate * maxWindowSec).toInt()
        val preRollSamples = (sampleRate * 0.40f).toInt()
        val minDecodeSamples = (sampleRate * 0.20f).toInt()
        val baseCadenceMs = when (recitationPace) {
            RecitationPace.FAST_HADR -> if (fastResponseMode) 125L else 165L
            RecitationPace.BALANCED -> if (fastResponseMode) 150L else 205L
            RecitationPace.SLOW_TARTIL -> if (fastResponseMode) 195L else 255L
        }
        var adaptiveCadenceMs = baseCadenceMs
        var prevWordCount = 0
        var prevWordTimeMs = System.currentTimeMillis()

        // Coroutine 1: Continuous non-blocking AudioRecord capture (50ms frames)
        recordingJob = engineScope.launch {
            val frameShorts = ShortArray(640) // 40ms at 16 kHz for smooth capture without CPU starvation
            val reusableFloats = FloatArray(frameShorts.size)
            var silenceFrames = 0
            var speechFrames = 0
            var consecutiveReadErrors = 0
            var noiseFloorRms = if (quietVoiceModeEnabled) 0.006f else 0.009f

            while (isActive) {
                val read = recorder.read(frameShorts, 0, frameShorts.size)
                if (read <= 0) {
                    if (read == AudioRecord.ERROR_INVALID_OPERATION ||
                        read == AudioRecord.ERROR_BAD_VALUE ||
                        read == AudioRecord.ERROR_DEAD_OBJECT
                    ) {
                        consecutiveReadErrors++
                        if (consecutiveReadErrors >= 5) {
                            _state.value = VoiceEngineState.Error("Microphone stream interrupted ($read)")
                            engineScope.launch { stopListening() }
                            break
                        }
                        delay(20L)
                    }
                    continue
                }
                consecutiveReadErrors = 0
                onRawPcmFrame?.invoke(frameShorts, read)

                var sumSq = 0.0
                var peak = 0f
                val chunkFloats = if (read == reusableFloats.size) reusableFloats else FloatArray(read)
                for (i in 0 until read) {
                    val sample = frameShorts[i] / 32768.0f
                    chunkFloats[i] = sample
                    sumSq += sample * sample
                    val a = abs(sample)
                    if (a > peak) peak = a
                }
                val rms = sqrt(sumSq / read).toFloat()

                val isSpeechFrame = vadDetector.isSpeech(
                    samples = chunkFloats,
                    rms = rms,
                    peak = peak,
                    noiseFloorRms = noiseFloorRms,
                    useSileroIfAvailable = sileroVadEnabled,
                    quietVoiceMode = quietVoiceModeEnabled
                )
                if (isSpeechFrame && quietVoiceModeEnabled) {
                    vadDetector.applySoftGainInPlace(chunkFloats, rms, peak)
                }

                activeVadLabel = vadDetector.statusLabel(sileroVadEnabled)
                val minOnsetFrames = if (quietVoiceModeEnabled || sileroVadEnabled) 1 else 2
                if (isSpeechFrame) {
                    silenceFrames = 0
                    speechFrames++
                    hasActiveSpeechForDecode = speechFrames >= minOnsetFrames
                } else {
                    silenceFrames++
                    if (autoCalibrateMicSensitivity) {
                        val floorMin = if (quietVoiceModeEnabled) 0.0035f else 0.0045f
                        noiseFloorRms = if (rms < noiseFloorRms) {
                            (noiseFloorRms * 0.85f + rms * 0.15f).coerceIn(floorMin, 0.018f)
                        } else {
                            (noiseFloorRms * 0.99f + rms * 0.01f).coerceIn(floorMin, 0.018f)
                        }
                    }
                    val pauseEdgeFrames = when (recitationPace) {
                        RecitationPace.FAST_HADR -> 14
                        RecitationPace.BALANCED -> 18
                        RecitationPace.SLOW_TARTIL -> 24
                    }
                    if (speechFrames >= 1 && silenceFrames == pauseEdgeFrames) {
                        speechEndedJustNow = true
                    }
                    if (silenceFrames > pauseEdgeFrames + 2) {
                        speechFrames = 0
                        hasActiveSpeechForDecode = false
                    }
                }

                synchronized(bufferLock) {
                    ringAppend(chunkFloats, read)
                    val silenceResetLimit = when (recitationPace) {
                        RecitationPace.FAST_HADR -> 18
                        RecitationPace.BALANCED -> 24
                        RecitationPace.SLOW_TARTIL -> 30
                    }
                    if (speechFrames == 0 && silenceFrames > silenceResetLimit) {
                        if (ringCount > preRollSamples * 2) {
                            ringTrimLast(preRollSamples)
                        }
                    } else if (ringCount > maxWindowSamples) {
                        ringTrimLast(maxWindowSamples)
                    }
                }
            }
        }

        // Coroutine 2: Overlapping sliding-window decoder
        decodeJob = engineScope.launch {
            while (isActive) {
                delay(adaptiveCadenceMs)
                val isFlushNow = immediateFlushRequested
                val shouldDecode = hasActiveSpeechForDecode || speechEndedJustNow || isFlushNow
                if (!shouldDecode) continue

                val isTruePauseEdge = speechEndedJustNow && !isFlushNow
                speechEndedJustNow = false
                immediateFlushRequested = false

                var snapshotSeq = -1L
                val samples: FloatArray? = synchronized(bufferLock) {
                    val minNeed = if (isFlushNow) (sampleRate * 0.18f).toInt() else minDecodeSamples
                    val hasNewAudio = ringWriteSeq != lastDecodedRingSeq
                    if (ringCount < minNeed || (!hasNewAudio && !isFlushNow)) {
                        null
                    } else {
                        snapshotSeq = ringWriteSeq
                        ringSnapshot()
                    }
                }
                if (samples != null) {
                    lastDecodedRingSeq = snapshotSeq
                    val decStartMs = System.currentTimeMillis()
                    val decoded = decodeChunk(samples, sampleRate)
                    val decElapsedMs = (System.currentTimeMillis() - decStartMs).coerceAtLeast(10L)
                    adaptiveCadenceMs = maxOf(baseCadenceMs, (decElapsedMs * 0.55f).toLong()).coerceIn(baseCadenceMs, 380L)
                    if (decoded.isNotBlank()) {
                        val nowEmit = System.currentTimeMillis()
                        val isDuplicate = decoded == lastEmittedTranscript && (nowEmit - lastEmittedAtMs) < 650L
                        if (!isDuplicate || isFlushNow) {
                            lastEmittedTranscript = decoded
                            lastEmittedAtMs = nowEmit
                            _partialTranscript.tryEmit(decoded)
                        }
                    }
                }

                if (isTruePauseEdge) {
                    synchronized(bufferLock) {
                        val keepCount = (sampleRate * 0.45f).toInt().coerceAtMost(ringCount)
                        ringTrimLast(keepCount)
                    }
                    if (!hasActiveSpeechForDecode) {
                        vadDetector.resetState()
                    }
                }
            }
        }
    }

    private fun decodeChunk(samples: FloatArray, sampleRate: Int): String {
        val t0 = System.currentTimeMillis()
        val activeRec = recognizer
        if (activeRec != null) {
            return try {
                val stream = activeRec.createStream()
                try {
                    stream.acceptWaveform(samples, sampleRate)
                    activeRec.decode(stream)
                    val res = activeRec.getResult(stream)
                    val ts = res.timestamps
                    if (ts.size >= 2) {
                        val spanMs = ((ts.last() - ts.first()) * 1000f).toLong().coerceAtLeast(0L)
                        _lastChunkDurationHintMs.value = spanMs
                    } else {
                        _lastChunkDurationHintMs.value = (samples.size * 1000L) / sampleRate
                    }
                    val txt = res.text.trim()
                    val dt = System.currentTimeMillis() - t0
                    _engineDiagnostics.value = "pack=$loadedPackId | vad=$activeVadLabel | decode=${dt}ms | out='${txt.take(40)}'"
                    txt
                } finally {
                    stream.release()
                }
            } catch (t: Throwable) {
                val detail = "Decode error ($loadedPackId): ${t::class.java.simpleName}: ${t.message}"
                _lastErrorDetail.value = detail
                _engineDiagnostics.value = detail
                _state.value = VoiceEngineState.Error(t.message ?: "Decode error")
                engineScope.launch { stopListening() }
                ""
            }
        }
        if (onnxEngine.isReady()) {
            return try {
                _lastChunkDurationHintMs.value = (samples.size * 1000L) / sampleRate
                val txt = onnxEngine.decodeWaveform(samples)
                val dt = System.currentTimeMillis() - t0
                _engineDiagnostics.value = "pack=$loadedPackId | vad=$activeVadLabel | decode=${dt}ms | ${onnxEngine.getTensorSummary()} | out='${txt.take(40)}'"
                txt
            } catch (t: Throwable) {
                val detail = buildString {
                    appendLine("ONNX decode error ($loadedPackId)")
                    appendLine("${t::class.java.simpleName}: ${t.message ?: "Unknown error"}")
                    append(onnxEngine.getTensorSummary())
                }
                _lastErrorDetail.value = detail
                _engineDiagnostics.value = "pack=$loadedPackId | FAILED: ${t::class.java.simpleName}: ${t.message}"
                _state.value = VoiceEngineState.Error(t.message ?: "ONNX decode error")
                engineScope.launch { stopListening() }
                ""
            }
        }
        return ""
    }

    fun trimConsumedAudio() {
        // Intentional no-op: continuous overlapping window prevents missing short/adjacent words.
    }

    fun stopListening() {
        decodeJob?.cancel()
        decodeJob = null
        recordingJob?.cancel()
        recordingJob = null
        runCatching {
            noiseSuppressor?.release()
            echoCanceler?.release()
        }
        noiseSuppressor = null
        echoCanceler = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        synchronized(bufferLock) {
            ringClear()
        }
        if (_state.value is VoiceEngineState.Listening) {
            _state.value = VoiceEngineState.Ready
        }
    }

    fun release() {
        stopListening()
        runCatching { recognizer?.release() }
        recognizer = null
        onnxEngine.release()
        loadedPackId = ""
        engineScope.cancel()
    }
}
