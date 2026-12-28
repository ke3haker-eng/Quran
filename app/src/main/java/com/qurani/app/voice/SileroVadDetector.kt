package com.qurani.app.voice

import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer

/**
 * Hybrid Voice Activity Detector (VAD) for Quran recitation:
 * - Uses Silero VAD v5 ONNX model automatically when `filesDir/vad/silero_vad.onnx`
 *   (or `assets/vad/silero_vad.onnx`) is present.
 * - Accumulates continuous 512-sample (32 ms) windows at 16 kHz so frame phase
 *   is never broken by artificial zero-padding.
 * - Thread-safe via `vadLock`; cleanly resets `loadAttempted` on `release()`.
 * - Falls back seamlessly to a fast Energy + Zero-Crossing Rate (ZCR) human-voice gate.
 * - Includes Soft AGC tuned down to whispered quiet-voice levels.
 */
class SileroVadDetector(private val context: Context) {
    private val vadLock = Any()
    private var ortEnv: OrtEnvironment? = null
    private var ortSession: OrtSession? = null
    private var stateTensor: Array<Array<FloatArray>> = Array(2) { Array(1) { FloatArray(128) } }
    @Volatile private var modelLoaded = false
    private var loadAttempted = false

    // Continuous 512-sample rolling buffer for Silero VAD v5 (avoids zero-padding phase breaks)
    private val sileroWindow = FloatArray(512)
    private var sileroFilled = 0
    private val srBuffer = LongBuffer.wrap(longArrayOf(16000L))
    private var cachedSrTensor: OnnxTensor? = null
    private val inputMap = HashMap<String, OnnxTensor>(3)

    fun statusLabel(enabled: Boolean): String = when {
        !enabled -> "off"
        modelLoaded -> "silero"
        else -> "local"
    }

    fun hasOnnxModel(): Boolean {
        val f = File(File(context.filesDir, "vad"), "silero_vad.onnx")
        return f.exists() && f.length() > 100_000L
    }

    fun ensureLoaded(): Boolean = synchronized(vadLock) {
        if (modelLoaded) return true
        if (loadAttempted) return false
        loadAttempted = true
        val vadDir = File(context.filesDir, "vad").apply { mkdirs() }
        val modelFile = File(vadDir, "silero_vad.onnx")
        if (!modelFile.exists() || modelFile.length() < 100_000L) {
            runCatching {
                context.assets.open("vad/silero_vad.onnx").use { inp ->
                    modelFile.outputStream().use { out -> inp.copyTo(out) }
                }
            }
        }
        if (!modelFile.exists() || modelFile.length() < 100_000L) return false
        return runCatching {
            val env = OrtEnvironment.getEnvironment()
            val opts = OrtSession.SessionOptions().apply {
                setIntraOpNumThreads(1)
            }
            ortEnv = env
            ortSession = env.createSession(modelFile.absolutePath, opts)
            modelLoaded = true
            true
        }.getOrDefault(false)
    }

    fun resetState() = synchronized(vadLock) {
        for (i in stateTensor.indices) {
            for (j in stateTensor[i].indices) {
                stateTensor[i][j].fill(0f)
            }
        }
        sileroWindow.fill(0f)
        sileroFilled = 0
    }

    private fun pushIntoWindowLocked(samples: FloatArray) {
        val len = samples.size
        if (len >= 512) {
            System.arraycopy(samples, len - 512, sileroWindow, 0, 512)
            sileroFilled = 512
            return
        }
        val overflow = (sileroFilled + len) - 512
        if (overflow > 0) {
            System.arraycopy(sileroWindow, overflow, sileroWindow, 0, sileroFilled - overflow)
            sileroFilled -= overflow
        }
        System.arraycopy(samples, 0, sileroWindow, sileroFilled, len)
        sileroFilled += len
    }

    /**
     * Evaluates whether a 16 kHz mono frame contains human speech.
     * Supports quiet/soft voices when [quietVoiceMode] is true.
     */
    fun isSpeech(
        samples: FloatArray,
        rms: Float,
        peak: Float,
        noiseFloorRms: Float,
        useSileroIfAvailable: Boolean,
        quietVoiceMode: Boolean
    ): Boolean {
        // Zero-crossing rate (human voiced speech sits roughly in 0.008..0.42 at 16 kHz)
        var zeroCrossings = 0
        for (i in 1 until samples.size) {
            if ((samples[i] >= 0f) != (samples[i - 1] >= 0f)) zeroCrossings++
        }
        val zcr = if (samples.size > 1) zeroCrossings.toFloat() / (samples.size - 1) else 0f

        val minRmsFloor = if (quietVoiceMode) 0.0032f else 0.0082f
        val mult = if (quietVoiceMode) 1.45f else 1.85f
        val energyThreshold = maxOf(minRmsFloor, noiseFloorRms * mult)
        val peakThreshold = if (quietVoiceMode) 0.0070f else 0.0135f
        // Lower ZCR floor (0.004f) preserves low-frequency nasal Ghunnah/madd resonance
        val energyPass = rms >= energyThreshold && peak >= peakThreshold && zcr in 0.004f..0.42f

        if (!useSileroIfAvailable || !ensureLoaded()) {
            return energyPass
        }

        synchronized(vadLock) {
            pushIntoWindowLocked(samples)
            if (sileroFilled < 512) {
                return energyPass
            }
            // Fast energy pre-check only skips true dead silence so soft Ghunnah/nasal hums still reach Silero
            if (rms < (if (quietVoiceMode) 0.0018f else 0.0032f)) {
                return false
            }
            val prob = runSileroInferenceLocked(sileroWindow)
            // Tuned for Quranic madd/ghunnah/tartil + Hybrid OR so nasal resonance is never clipped
            val probThreshold = if (quietVoiceMode) 0.14f else 0.24f
            val strongEnergyPass = rms >= (energyThreshold * 1.20f) && peak >= peakThreshold && zcr in 0.004f..0.42f
            return if (prob >= 0f) (prob >= probThreshold) || strongEnergyPass else energyPass
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun runSileroInferenceLocked(window512: FloatArray): Float {
        val env = ortEnv ?: return -1f
        val session = ortSession ?: return -1f
        return runCatching {
            val srTensor = cachedSrTensor ?: run {
                srBuffer.rewind()
                OnnxTensor.createTensor(env, srBuffer, longArrayOf(1)).also { cachedSrTensor = it }
            }
            val inputTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(window512), longArrayOf(1, 512))
            val stTensor = OnnxTensor.createTensor(env, stateTensor)
            inputTensor.use { inp ->
                stTensor.use { st ->
                    inputMap.clear()
                    inputMap["input"] = inp
                    inputMap["sr"] = srTensor
                    inputMap["state"] = st
                    val res = session.run(inputMap)
                    res.use { outputs ->
                        val outVal = (outputs[0].value as? Array<FloatArray>)?.firstOrNull()?.firstOrNull() ?: -1f
                        val nextState = outputs.get(1).value as? Array<Array<FloatArray>>
                        if (nextState != null) {
                            stateTensor = nextState
                        }
                        outVal
                    }
                }
            }
        }.getOrDefault(-1f)
    }

    /**
     * Soft Automatic Gain Control (AGC) for quiet/whispered recitation.
     * Gently boosts soft speech frames (down to 0.0028 RMS) while preventing clipping.
     */
    fun applySoftGainInPlace(samples: FloatArray, rms: Float, peak: Float) {
        if (rms < 0.0028f || rms >= 0.048f || peak <= 0.001f) return
        val targetRms = 0.065f
        val desiredGain = (targetRms / rms).coerceIn(1.0f, 3.6f)
        val maxSafeGain = (0.90f / peak).coerceAtLeast(1.0f)
        val gain = minOf(desiredGain, maxSafeGain)
        if (gain <= 1.05f) return
        for (i in samples.indices) {
            samples[i] = (samples[i] * gain).coerceIn(-0.98f, 0.98f)
        }
    }

    fun release() = synchronized(vadLock) {
        runCatching { cachedSrTensor?.close() }
        cachedSrTensor = null
        runCatching { ortSession?.close() }
        ortSession = null
        ortEnv = null
        modelLoaded = false
        loadAttempted = false
        sileroWindow.fill(0f)
        sileroFilled = 0
        for (i in stateTensor.indices) {
            for (j in stateTensor[i].indices) {
                stateTensor[i][j].fill(0f)
            }
        }
    }
}
