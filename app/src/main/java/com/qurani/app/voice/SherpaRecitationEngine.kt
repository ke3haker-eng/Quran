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
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
 * Offline Quranic ASR Engine powered by Sherpa-ONNX + Abdou/quran-asr-small (36 MB int8 Zipformer CTC).
 * Uses 16 kHz mono AudioRecord with adaptive noise-floor VAD, pre-roll buffering, and speech-gated decoding
 * so pure silence or ambient hum never triggers false word hallucinations.
 */
class SherpaRecitationEngine(private val context: Context) {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recognizer: OfflineRecognizer? = null
    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var recordingJob: Job? = null
    @Volatile private var pendingTrimConsumed: Boolean = false

    private val _state = MutableStateFlow<VoiceEngineState>(VoiceEngineState.Idle)
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    private val _partialTranscript = MutableSharedFlow<String>(extraBufferCapacity = 24)
    val partialTranscript: SharedFlow<String> = _partialTranscript.asSharedFlow()

    fun initModel(modelDir: String = "asr-quran", onReady: () -> Unit = {}) {
        if (recognizer != null) {
            _state.value = VoiceEngineState.Ready
            onReady()
            return
        }
        _state.value = VoiceEngineState.UnpackingModel
        engineScope.launch {
            runCatching {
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
                OfflineRecognizer(assetManager = context.assets, config = config)
            }.onSuccess { loaded ->
                recognizer = loaded
                _state.value = VoiceEngineState.Ready
                onReady()
            }.onFailure { err ->
                _state.value = VoiceEngineState.Error(err.message ?: "Quran ASR model init failed")
            }
        }
    }

    fun startListening(
        modelDir: String = "asr-quran",
        noiseSuppressionEnabled: Boolean = true,
        fastResponseMode: Boolean = true
    ) {
        if (recognizer == null) {
            initModel(modelDir) {
                startAudioCapture(noiseSuppressionEnabled, fastResponseMode)
            }
        } else {
            startAudioCapture(noiseSuppressionEnabled, fastResponseMode)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startAudioCapture(noiseSuppressionEnabled: Boolean, fastResponseMode: Boolean) {
        val activeRecognizer = recognizer ?: return
        stopListening()

        val sampleRate = 16000
        val minBufBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 2)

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
        recorder.startRecording()
        _state.value = VoiceEngineState.Listening

        recordingJob = engineScope.launch {
            val frameShorts = ShortArray(1600) // 100 ms chunks at 16 kHz
            val maxWindowSamples = (sampleRate * (if (fastResponseMode) 1.15f else 1.55f)).toInt()
            val speechBuffer = ArrayList<Float>(sampleRate * 2)
            val preRollSamples = (sampleRate * 0.28f).toInt() // 280ms pre-roll for whispered consonants
            var silenceFrames = 0
            var speechFramesInBuffer = 0
            var framesSinceLastDecode = 0
            var noiseFloorRms = 0.012f

            while (isActive) {
                val read = recorder.read(frameShorts, 0, frameShorts.size)
                if (read <= 0) continue

                var sumSq = 0.0
                var peak = 0f
                for (i in 0 until read) {
                    val sample = frameShorts[i] / 32768.0f
                    sumSq += sample * sample
                    val a = abs(sample)
                    if (a > peak) peak = a
                    speechBuffer.add(sample)
                }
                val rms = sqrt(sumSq / read).toFloat()

                // Adaptive threshold above ambient room noise
                val speechThreshold = max(0.015f, noiseFloorRms * 2.10f)
                val isSpeechFrame = rms >= speechThreshold && peak >= 0.032f

                if (isSpeechFrame) {
                    silenceFrames = 0
                    speechFramesInBuffer++
                } else {
                    silenceFrames++
                    // Slowly adapt noise floor only during quiet intervals
                    noiseFloorRms = (noiseFloorRms * 0.88f + rms * 0.12f).coerceIn(0.006f, 0.030f)
                }
                framesSinceLastDecode++

                // If pure silence with no real speech, trim buffer to pre-roll and never invoke ASR
                if (speechFramesInBuffer == 0) {
                    if (speechBuffer.size > preRollSamples * 2) {
                        val tail = speechBuffer.takeLast(preRollSamples)
                        speechBuffer.clear()
                        speechBuffer.addAll(tail)
                    }
                    framesSinceLastDecode = 0
                    continue
                }

                if (pendingTrimConsumed) {
                    pendingTrimConsumed = false
                    val keep = (sampleRate * 0.30f).toInt().coerceAtMost(speechBuffer.size)
                    val tail = speechBuffer.takeLast(keep)
                    speechBuffer.clear()
                    speechBuffer.addAll(tail)
                    framesSinceLastDecode = 0
                }

                // Cap rolling window so inference stays ~250-350ms
                if (speechBuffer.size > maxWindowSamples) {
                    val trimmed = speechBuffer.takeLast(maxWindowSamples)
                    speechBuffer.clear()
                    speechBuffer.addAll(trimmed)
                }

                // Real-time word-by-word cadence (~300ms in fast mode, ~400ms in balanced mode)
                val minSpeechSamples = (sampleRate * (if (fastResponseMode) 0.30f else 0.40f)).toInt()
                val minPeriodicSamples = (sampleRate * (if (fastResponseMode) 0.40f else 0.55f)).toInt()
                val decodeEveryFrames = if (fastResponseMode) 3 else 4
                val hasRealSpeech = speechFramesInBuffer >= 2 && speechBuffer.size >= minSpeechSamples
                val pauseTriggered = silenceFrames >= 3 && hasRealSpeech
                val periodicTriggered = framesSinceLastDecode >= decodeEveryFrames && hasRealSpeech && speechBuffer.size >= minPeriodicSamples

                if (pauseTriggered || periodicTriggered) {
                    val samples = speechBuffer.toFloatArray()
                    val decoded = decodeChunk(activeRecognizer, samples, sampleRate)
                    if (decoded.isNotBlank()) {
                        _partialTranscript.tryEmit(decoded)
                    }
                    framesSinceLastDecode = 0

                    if (pauseTriggered) {
                        val keepCount = (sampleRate * 0.35f).toInt().coerceAtMost(speechBuffer.size)
                        val tail = speechBuffer.takeLast(keepCount)
                        speechBuffer.clear()
                        speechBuffer.addAll(tail)
                        silenceFrames = 0
                        speechFramesInBuffer = 0
                    } else {
                        // Require fresh speech frame for the next periodic decode too
                        speechFramesInBuffer = 1
                    }
                }
            }
        }
    }

    private fun decodeChunk(
        activeRecognizer: OfflineRecognizer,
        samples: FloatArray,
        sampleRate: Int
    ): String {
        return runCatching {
            val stream = activeRecognizer.createStream()
            try {
                stream.acceptWaveform(samples, sampleRate)
                activeRecognizer.decode(stream)
                activeRecognizer.getResult(stream).text.trim()
            } finally {
                stream.release()
            }
        }.getOrDefault("")
    }

    fun trimConsumedAudio() {
        pendingTrimConsumed = true
    }

    fun stopListening() {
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
        if (_state.value is VoiceEngineState.Listening) {
            _state.value = VoiceEngineState.Ready
        }
    }

    fun release() {
        stopListening()
        runCatching { recognizer?.release() }
        recognizer = null
        engineScope.cancel()
    }
}
