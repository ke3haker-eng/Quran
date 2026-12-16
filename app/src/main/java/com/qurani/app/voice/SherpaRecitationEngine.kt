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
    private val ringBuffer = ArrayList<Float>(40000)
    @Volatile private var hasActiveSpeechForDecode: Boolean = false
    @Volatile private var speechEndedJustNow: Boolean = false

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
        recitationPace: RecitationPace = RecitationPace.BALANCED
    ) {
        val readyForPack = loadedPackId == packId && when (engineType) {
            VoiceEngineType.SHERPA_ZIPFORMER, VoiceEngineType.SHERPA_NEMO_CTC -> recognizer != null
            VoiceEngineType.ONNX_FASTCONFORMER, VoiceEngineType.ONNX_WAV2VEC2 -> onnxEngine.isReady()
        }
        if (!readyForPack) {
            initModel(modelDir, packId, packDir, engineType) {
                startAudioCapture(noiseSuppressionEnabled, fastResponseMode, recitationPace)
            }
        } else {
            startAudioCapture(noiseSuppressionEnabled, fastResponseMode, recitationPace)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startAudioCapture(
        noiseSuppressionEnabled: Boolean,
        fastResponseMode: Boolean,
        recitationPace: RecitationPace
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

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBufBytes * 2
            )
        }.getOrNull()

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
            ringBuffer.clear()
        }
        hasActiveSpeechForDecode = false
        speechEndedJustNow = false

        recorder.startRecording()
        _state.value = VoiceEngineState.Listening

        val maxWindowSec = when (recitationPace) {
            RecitationPace.FAST_HADR -> 1.45f
            RecitationPace.BALANCED -> 1.75f
            RecitationPace.SLOW_TARTIL -> 2.25f
        }
        val maxWindowSamples = (sampleRate * maxWindowSec).toInt()
        val preRollSamples = (sampleRate * 0.32f).toInt()
        val minDecodeSamples = (sampleRate * 0.16f).toInt()
        val baseCadenceMs = when (recitationPace) {
            RecitationPace.FAST_HADR -> 95L
            RecitationPace.BALANCED -> if (fastResponseMode) 120L else 155L
            RecitationPace.SLOW_TARTIL -> 185L
        }
        var adaptiveCadenceMs = baseCadenceMs
        var prevWordCount = 0
        var prevWordTimeMs = System.currentTimeMillis()

        // Coroutine 1: Continuous non-blocking AudioRecord capture (50ms frames)
        recordingJob = engineScope.launch {
            val frameShorts = ShortArray(480) // 30ms at 16 kHz for snappy first-word onset
            var silenceFrames = 0
            var speechFrames = 0
            var noiseFloorRms = 0.010f

            while (isActive) {
                val read = recorder.read(frameShorts, 0, frameShorts.size)
                if (read <= 0) continue

                var sumSq = 0.0
                var peak = 0f
                val chunkFloats = FloatArray(read)
                for (i in 0 until read) {
                    val sample = frameShorts[i] / 32768.0f
                    chunkFloats[i] = sample
                    sumSq += sample * sample
                    val a = abs(sample)
                    if (a > peak) peak = a
                }
                val rms = sqrt(sumSq / read).toFloat()

                val speechThreshold = max(0.008f, noiseFloorRms * 1.65f)
                val isSpeechFrame = rms >= speechThreshold && peak >= 0.012f

                if (isSpeechFrame) {
                    silenceFrames = 0
                    speechFrames++
                    hasActiveSpeechForDecode = speechFrames >= 1
                } else {
                    silenceFrames++
                    noiseFloorRms = (noiseFloorRms * 0.90f + rms * 0.10f).coerceIn(0.005f, 0.028f)
                    if (speechFrames >= 1 && silenceFrames == 9) {
                        speechEndedJustNow = true
                    }
                    if (silenceFrames > 10) {
                        speechFrames = 0
                        hasActiveSpeechForDecode = false
                    }
                }

                synchronized(bufferLock) {
                    for (s in chunkFloats) ringBuffer.add(s)
                    if (speechFrames == 0 && silenceFrames > 10) {
                        if (ringBuffer.size > preRollSamples * 2) {
                            val tail = ringBuffer.takeLast(preRollSamples)
                            ringBuffer.clear()
                            ringBuffer.addAll(tail)
                        }
                    } else if (ringBuffer.size > maxWindowSamples) {
                        val trimmed = ringBuffer.takeLast(maxWindowSamples)
                        ringBuffer.clear()
                        ringBuffer.addAll(trimmed)
                    }
                }
            }
        }

        // Coroutine 2: Overlapping sliding-window decoder
        decodeJob = engineScope.launch {
            while (isActive) {
                delay(adaptiveCadenceMs)
                val shouldDecode = hasActiveSpeechForDecode || speechEndedJustNow
                if (!shouldDecode) continue

                val isPauseEdge = speechEndedJustNow
                speechEndedJustNow = false

                val samples: FloatArray? = synchronized(bufferLock) {
                    if (ringBuffer.size < minDecodeSamples) null else ringBuffer.toFloatArray()
                }
                if (samples != null) {
                    val decoded = decodeChunk(samples, sampleRate)
                    if (decoded.isNotBlank()) {
                        _partialTranscript.tryEmit(decoded)
                    }
                }

                if (isPauseEdge) {
                    synchronized(bufferLock) {
                        val keepCount = (sampleRate * 0.45f).toInt().coerceAtMost(ringBuffer.size)
                        val tail = ringBuffer.takeLast(keepCount)
                        ringBuffer.clear()
                        ringBuffer.addAll(tail)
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
                    _engineDiagnostics.value = "pack=$loadedPackId | decode=${dt}ms | out='${txt.take(40)}'"
                    txt
                } finally {
                    stream.release()
                }
            } catch (t: Throwable) {
                val detail = "Decode error ($loadedPackId): ${t::class.java.simpleName}: ${t.message}"
                _lastErrorDetail.value = detail
                _engineDiagnostics.value = detail
                _state.value = VoiceEngineState.Error(t.message ?: "Decode error")
                stopListening()
                ""
            }
        }
        if (onnxEngine.isReady()) {
            return try {
                _lastChunkDurationHintMs.value = (samples.size * 1000L) / sampleRate
                val txt = onnxEngine.decodeWaveform(samples)
                val dt = System.currentTimeMillis() - t0
                _engineDiagnostics.value = "pack=$loadedPackId | decode=${dt}ms | ${onnxEngine.getTensorSummary()} | out='${txt.take(40)}'"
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
                stopListening()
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
            ringBuffer.clear()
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
