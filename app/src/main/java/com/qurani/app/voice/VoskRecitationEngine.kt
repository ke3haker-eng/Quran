package com.qurani.app.voice

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.io.IOException

sealed interface VoiceEngineState {
    data object Idle : VoiceEngineState
    data object UnpackingModel : VoiceEngineState
    data object Ready : VoiceEngineState
    data object Listening : VoiceEngineState
    data class Error(val message: String) : VoiceEngineState
}

class VoskRecitationEngine(private val context: Context) : RecognitionListener {

    private val json = Json { ignoreUnknownKeys = true }
    private var model: Model? = null
    private var speechService: SpeechService? = null
    private var activeModelName: String = "model-ar"

    private val _state = MutableStateFlow<VoiceEngineState>(VoiceEngineState.Idle)
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    fun initModel(modelAssetName: String = "model-ar", onReady: () -> Unit = {}) {
        if (model != null && activeModelName == modelAssetName) {
            _state.value = VoiceEngineState.Ready
            onReady()
            return
        }
        activeModelName = modelAssetName
        _state.value = VoiceEngineState.UnpackingModel
        StorageService.unpack(
            context,
            modelAssetName,
            modelAssetName,
            { loadedModel ->
                model?.close()
                model = loadedModel
                _state.value = VoiceEngineState.Ready
                onReady()
            },
            { exception ->
                _state.value = VoiceEngineState.Error(exception.message ?: "Model unpack failed")
            }
        )
    }

    fun startListening(modelAssetName: String = "model-ar") {
        if (model == null || activeModelName != modelAssetName) {
            initModel(modelAssetName) {
                startRecognizerInternal()
            }
        } else {
            startRecognizerInternal()
        }
    }

    private fun startRecognizerInternal() {
        val loaded = model ?: return
        try {
            stopListening()
            val recognizer = Recognizer(loaded, 16000.0f)
            speechService = SpeechService(recognizer, 16000.0f).also {
                it.startListening(this)
            }
            _state.value = VoiceEngineState.Listening
        } catch (e: IOException) {
            _state.value = VoiceEngineState.Error(e.message ?: "Audio init error")
        }
    }

    fun stopListening() {
        speechService?.stop()
        speechService?.shutdown()
        speechService = null
        if (_state.value is VoiceEngineState.Listening) {
            _state.value = VoiceEngineState.Ready
        }
    }

    fun release() {
        stopListening()
        model?.close()
        model = null
    }

    override fun onPartialResult(hypothesis: String?) {
        val text = extractField(hypothesis, "partial")
        if (text.isNotBlank()) {
            _partialTranscript.value = text
        }
    }

    override fun onResult(hypothesis: String?) {
        val text = extractField(hypothesis, "text")
        if (text.isNotBlank()) {
            _partialTranscript.value = text
        }
    }

    override fun onFinalResult(hypothesis: String?) {
        val text = extractField(hypothesis, "text")
        if (text.isNotBlank()) {
            _partialTranscript.value = text
        }
    }

    override fun onError(exception: Exception?) {
        _state.value = VoiceEngineState.Error(exception?.message ?: "Recognition error")
    }

    override fun onTimeout() {
        stopListening()
    }

    private fun extractField(rawJson: String?, key: String): String {
        if (rawJson.isNullOrBlank()) return ""
        return runCatching {
            json.parseToJsonElement(rawJson).jsonObject[key]?.jsonPrimitive?.content ?: ""
        }.getOrDefault("")
    }
}
