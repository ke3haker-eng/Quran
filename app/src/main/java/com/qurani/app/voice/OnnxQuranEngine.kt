package com.qurani.app.voice

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.json.JSONObject
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Direct ONNX Runtime inference engine for optional downloadable Quran ASR / Phonetic packs:
 * - ONNX_FASTCONFORMER (80-band Log-Mel spectrogram -> CTC greedy decode over tokens.txt)
 * - ONNX_WAV2VEC2 (normalized 16kHz PCM waveform -> CTC greedy decode over vocab.json)
 */
class OnnxQuranEngine {

    private var ortEnv: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var engineType: VoiceEngineType? = null
    private var idToToken: Array<String> = emptyArray()
    private var blankId: Int = 0
    private var tensorSummary: String = ""

    fun getTensorSummary(): String = tensorSummary

    // Precomputed Mel filterbank & Hann window (computed once per init)
    private val nFft = 512
    private val winLen = 400
    private val hopLen = 160
    private val nMels = 80
    private val sampleRate = 16000
    private val hannWindow = FloatArray(winLen) { i ->
        (0.5 - 0.5 * cos(2.0 * PI * i / (winLen - 1))).toFloat()
    }
    private val melBank: Array<FloatArray> by lazy { buildMelFilterbank() }

    fun isReady(): Boolean = session != null

    fun initPack(packDir: File, type: VoiceEngineType) {
        release()
        val modelFile = File(packDir, "model.onnx")
        require(modelFile.exists() && modelFile.length() > 1024L) {
            "Missing ONNX model file"
        }

        when (type) {
            VoiceEngineType.ONNX_FASTCONFORMER -> {
                val tokensFile = File(packDir, "tokens.txt")
                require(tokensFile.exists()) { "Missing tokens.txt" }
                loadTokensTxt(tokensFile)
            }
            VoiceEngineType.ONNX_WAV2VEC2 -> {
                val vocabFile = File(packDir, "vocab.json")
                require(vocabFile.exists()) { "Missing vocab.json" }
                loadVocabJson(vocabFile)
            }
            else -> throw IllegalArgumentException("Unsupported ONNX engine type: $type")
        }

        val env = OrtEnvironment.getEnvironment()
        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(2)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        val created = env.createSession(modelFile.absolutePath, opts)
        val inDesc = created.inputInfo.entries.joinToString { "${it.key}:${it.value.info}" }
        val outDesc = created.outputInfo.entries.joinToString { "${it.key}:${it.value.info}" }
        tensorSummary = "vocab=${idToToken.size}, blank=$blankId | in=[$inDesc] | out=[$outDesc]"
        ortEnv = env
        session = created
        engineType = type
    }

    fun decodeWaveform(samples: FloatArray): String {
        val env = ortEnv ?: return ""
        val activeSession = session ?: return ""
        val type = engineType ?: return ""
        if (samples.size < 1600 || idToToken.isEmpty()) return ""

        return when (type) {
            VoiceEngineType.ONNX_WAV2VEC2 -> decodeWav2Vec2(env, activeSession, samples)
            VoiceEngineType.ONNX_FASTCONFORMER -> decodeFastConformer(env, activeSession, samples)
            else -> ""
        }
    }

    private fun decodeWav2Vec2(env: OrtEnvironment, activeSession: OrtSession, samples: FloatArray): String {
        val norm = FloatArray(samples.size)
        var sum = 0.0
        for (s in samples) sum += s
        val mean = (sum / samples.size).toFloat()
        var sq = 0.0
        for (s in samples) {
            val d = s - mean
            sq += d * d
        }
        val std = sqrt(sq / samples.size + 1e-7).toFloat()
        for (i in samples.indices) {
            norm[i] = (samples[i] - mean) / std
        }

        val inputName = activeSession.inputNames.firstOrNull() ?: "input_values"
        val tensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(norm), longArrayOf(1L, norm.size.toLong()))
        return tensor.use { t ->
            activeSession.run(mapOf(inputName to t)).use { result ->
                ctcGreedyFromOutput(result[0].value)
            }
        }
    }

    private fun decodeFastConformer(env: OrtEnvironment, activeSession: OrtSession, samples: FloatArray): String {
        val (melFlat, numFrames) = computeLogMel(samples)
        if (numFrames <= 0) return ""

        val inputNames = activeSession.inputNames.toList()
        val signalName = inputNames.firstOrNull { it.contains("signal", ignoreCase = true) || it.contains("feature", ignoreCase = true) }
            ?: inputNames.first()
        val lengthName = inputNames.firstOrNull { it.contains("length", ignoreCase = true) }

        val signalTensor = OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(melFlat),
            longArrayOf(1L, nMels.toLong(), numFrames.toLong())
        )
        val lengthTensor = if (lengthName != null) {
            OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(numFrames.toLong())), longArrayOf(1L))
        } else {
            null
        }

        return try {
            val inputs = LinkedHashMap<String, OnnxTensor>()
            inputs[signalName] = signalTensor
            if (lengthName != null && lengthTensor != null) {
                inputs[lengthName] = lengthTensor
            }
            activeSession.run(inputs).use { result ->
                ctcGreedyFromOutput(result[0].value)
            }
        } finally {
            signalTensor.close()
            lengthTensor?.close()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun ctcGreedyFromOutput(rawOutput: Any?): String {
        val batch = rawOutput as? Array<*> ?: return ""
        val frames = batch.firstOrNull() as? Array<*> ?: return ""
        val sb = StringBuilder()
        var prevId = -1
        for (frameObj in frames) {
            val logits = frameObj as? FloatArray ?: continue
            var bestId = 0
            var bestVal = Float.NEGATIVE_INFINITY
            for (i in logits.indices) {
                if (logits[i] > bestVal) {
                    bestVal = logits[i]
                    bestId = i
                }
            }
            if (bestId != prevId && bestId != blankId && bestId in idToToken.indices) {
                val tok = idToToken[bestId]
                if (tok != "<blk>" && tok != "<pad>" && tok != "[PAD]" && tok != "[UNK]" && tok != "<s>" && tok != "</s>") {
                    sb.append(tok.replace('\u2581', ' ').replace('|', ' '))
                }
            }
            prevId = bestId
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }

    private fun computeLogMel(samples: FloatArray): Pair<FloatArray, Int> {
        val numFrames = ((samples.size - winLen) / hopLen + 1).coerceAtLeast(0)
        if (numFrames <= 0) return FloatArray(0) to 0

        val mel = FloatArray(nMels * numFrames)
        val re = FloatArray(nFft)
        val im = FloatArray(nFft)
        val spec = FloatArray(nFft / 2 + 1)

        for (t in 0 until numFrames) {
            val offset = t * hopLen
            re.fill(0f)
            im.fill(0f)
            for (i in 0 until winLen) {
                re[i] = samples[offset + i] * hannWindow[i]
            }
            fftInPlace(re, im)
            for (k in 0..nFft / 2) {
                spec[k] = re[k] * re[k] + im[k] * im[k]
            }
            for (m in 0 until nMels) {
                val weights = melBank[m]
                var energy = 1e-10f
                for (k in spec.indices) {
                    energy += weights[k] * spec[k]
                }
                mel[m * numFrames + t] = ln(energy)
            }
        }

        // Per-feature normalization
        for (m in 0 until nMels) {
            val rowOffset = m * numFrames
            var sum = 0.0
            for (t in 0 until numFrames) sum += mel[rowOffset + t]
            val mean = (sum / numFrames).toFloat()
            var sq = 0.0
            for (t in 0 until numFrames) {
                val d = mel[rowOffset + t] - mean
                sq += d * d
            }
            val std = sqrt(sq / numFrames + 1e-5).toFloat()
            for (t in 0 until numFrames) {
                mel[rowOffset + t] = (mel[rowOffset + t] - mean) / std
            }
        }
        return mel to numFrames
    }

    private fun fftInPlace(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wLenRe = cos(ang).toFloat()
            val wLenIm = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                for (k in 0 until len / 2) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + len / 2] * wRe - im[i + k + len / 2] * wIm
                    val vIm = re[i + k + len / 2] * wIm + im[i + k + len / 2] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + len / 2] = uRe - vRe
                    im[i + k + len / 2] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun buildMelFilterbank(): Array<FloatArray> {
        val nBins = nFft / 2 + 1
        fun hzToMel(hz: Double) = 2595.0 * ln(1.0 + hz / 700.0) / ln(10.0)
        fun melToHz(mel: Double) = 700.0 * (10.0.pow(mel / 2595.0) - 1.0)

        val lowMel = hzToMel(0.0)
        val highMel = hzToMel(sampleRate / 2.0)
        val melPoints = DoubleArray(nMels + 2) { i ->
            lowMel + (highMel - lowMel) * i / (nMels + 1)
        }
        val bins = IntArray(nMels + 2) { i ->
            ((nFft + 1) * melToHz(melPoints[i]) / sampleRate).toInt().coerceIn(0, nBins - 1)
        }
        return Array(nMels) { m ->
            FloatArray(nBins) { k ->
                when {
                    k in bins[m] until bins[m + 1] && bins[m + 1] > bins[m] ->
                        (k - bins[m]).toFloat() / (bins[m + 1] - bins[m]).toFloat()
                    k in bins[m + 1]..bins[m + 2] && bins[m + 2] > bins[m + 1] ->
                        (bins[m + 2] - k).toFloat() / (bins[m + 2] - bins[m + 1]).toFloat()
                    else -> 0f
                }
            }
        }
    }

    private fun loadTokensTxt(file: File) {
        val map = LinkedHashMap<Int, String>()
        var maxIdx = 0
        var detectedBlank = -1
        file.readLines(Charsets.UTF_8).forEachIndexed { lineIdx, raw ->
            val line = raw.trimEnd()
            if (line.isEmpty()) return@forEachIndexed
            val parts = line.split(Regex("\\s+"))
            val (tok, idx) = if (parts.size >= 2 && parts.last().toIntOrNull() != null) {
                parts.dropLast(1).joinToString(" ") to parts.last().toInt()
            } else if (parts.size >= 2 && parts.first().toIntOrNull() != null) {
                parts.drop(1).joinToString(" ") to parts.first().toInt()
            } else {
                line to lineIdx
            }
            map[idx] = tok
            if (idx > maxIdx) maxIdx = idx
            if (tok == "<blk>" || tok == "<blank>" || tok == "[PAD]") {
                detectedBlank = idx
            }
        }
        val arr = Array(maxIdx + 1) { "" }
        map.forEach { (k, v) -> if (k in arr.indices) arr[k] = v }
        idToToken = arr
        blankId = if (detectedBlank >= 0) detectedBlank else maxIdx
    }

    private fun loadVocabJson(file: File) {
        val json = JSONObject(file.readText(Charsets.UTF_8))
        val map = LinkedHashMap<Int, String>()
        var maxIdx = 0
        var detectedBlank = 0
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = json.opt(k)
            val idx = (v as? Number)?.toInt() ?: k.toIntOrNull()
            val tok = if (v is Number) k else v?.toString() ?: ""
            if (idx != null) {
                map[idx] = tok
                if (idx > maxIdx) maxIdx = idx
                if (tok == "[PAD]" || tok == "<pad>" || tok == "<blk>") {
                    detectedBlank = idx
                }
            }
        }
        val arr = Array(maxIdx + 1) { "" }
        map.forEach { (k, v) -> if (k in arr.indices) arr[k] = v }
        idToToken = arr
        blankId = detectedBlank
    }

    fun release() {
        runCatching { session?.close() }
        session = null
        engineType = null
        idToToken = emptyArray()
        tensorSummary = ""
    }
}
