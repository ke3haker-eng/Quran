package com.qurani.app.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
 * Uses 16 kHz mono AudioRecord with RMS speech detection and sliding/pause-triggered decoding.
 */
class SherpaRecitationEngine(private val context: Context) {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recognizer: OfflineRecognizer? = null
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null

    private val _state = MutableStateFlow<VoiceEngineState>(VoiceEngineState.Idle)
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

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
                // Verify assets exist before native JNI load
                context.assets.open(modelPath).close()
                context.assets.open(tokensPath).close()

                val config = OfflineRecognizerConfig(
                    featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                    modelConfig = OfflineModelConfig(
                        zipformerCtc = OfflineZipformerCtcModelConfig(model = modelPath),
                        tokens = tokensPath,
                        numThreads = 2,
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

    fun startListening(modelDir: String = "asr-quran") {
        if (recognizer == null) {
            initModel(modelDir) {
                startAudioCapture()
            }
        } else {
            startAudioCapture()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startAudioCapture() {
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
        recorder.startRecording()
        _state.value = VoiceEngineState.Listening

        recordingJob = engineScope.launch {
            val frameShorts = ShortArray(1600) // 100 ms chunks at 16 kHz
            val speechBuffer = ArrayList<Float>(sampleRate * 5)
            var silenceFrames = 0
            var framesSinceLastDecode = 0
            val rmsThreshold = 0.012f

            while (isActive) {
                val read = recorder.read(frameShorts, 0, frameShorts.size)
                if (read <= 0) continue

                var sumSq = 0.0
                for (i in 0 until read) {
                    val sample = frameShorts[i] / 32768.0f
                    sumSq += sample * sample
                    speechBuffer.add(sample)
                }
                val rms = sqrt(sumSq / read).toFloat()

                if (rms >= rmsThreshold) {
                    silenceFrames = 0
                } else {
                    silenceFrames++
                }
                framesSinceLastDecode++

                // Decode every ~1.2s of active speech OR on a 400ms pause after speech
                val hasEnoughAudio = speechBuffer.size >= sampleRate / 2 // >= 0.5s
                val pauseTriggered = silenceFrames >= 4 && speechBuffer.size >= sampleRate / 2
                val periodicTriggered = framesSinceLastDecode >= 12 && speechBuffer.size >= sampleRate

                if (hasEnoughAudio && (pauseTriggered || periodicTriggered)) {
                    val samples = speechBuffer.toFloatArray()
                    val decoded = decodeChunk(activeRecognizer, samples, sampleRate)
                    if (decoded.isNotBlank()) {
                        _partialTranscript.value = decoded
                    }
                    framesSinceLastDecode = 0

                    if (pauseTriggered || speechBuffer.size > sampleRate * 5) {
                        // Keep a small 0.35s overlap tail for seamless word boundary continuity
                        val keepCount = (sampleRate * 0.35f).toInt().coerceAtMost(speechBuffer.size)
                        val tail = speechBuffer.takeLast(keepCount)
                        speechBuffer.clear()
                        speechBuffer.addAll(tail)
                        silenceFrames = 0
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

    fun stopListening() {
        recordingJob?.cancel()
        recordingJob = null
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
