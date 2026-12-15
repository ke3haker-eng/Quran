package com.qurani.app.voice

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

enum class VoiceEngineType {
    SHERPA_ZIPFORMER,
    SHERPA_NEMO_CTC,
    ONNX_FASTCONFORMER,
    ONNX_WAV2VEC2
}

enum class VoicePackDownloadStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    PAUSED,
    DOWNLOADED,
    ERROR
}

data class VoicePackFileSpec(
    val url: String,
    val localFileName: String
)

data class VoicePackSpec(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val sizeMb: Int,
    val engineType: VoiceEngineType,
    val isBuiltIn: Boolean,
    val summaryAr: String,
    val summaryEn: String,
    val effectivenessAr: String,
    val effectivenessEn: String,
    val drawbacksAr: String,
    val drawbacksEn: String,
    val ramNoteAr: String,
    val ramNoteEn: String,
    val files: List<VoicePackFileSpec>
)

data class VoicePackProgress(
    val status: VoicePackDownloadStatus = VoicePackDownloadStatus.NOT_DOWNLOADED,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null
)

val AVAILABLE_VOICE_PACKS: List<VoicePackSpec> = listOf(
    VoicePackSpec(
        id = "builtin",
        nameAr = "المحرك المدمج (Abdou ASR + تحليل المدة)",
        nameEn = "Built-in Engine (Abdou ASR + Duration)",
        sizeMb = 0,
        engineType = VoiceEngineType.SHERPA_ZIPFORMER,
        isBuiltIn = true,
        summaryAr = "مدمج في التطبيق (36 MB) ويعمل فوراً بدون تحميل إضافي.",
        summaryEn = "Bundled in-app (36 MB) and works immediately with zero extra download.",
        effectivenessAr = "سريع جداً واستجابته لحظية لكلمة بكلمة، يستهلك ~90 MB RAM فقط، ومزود بتحليل زمني خفيف للمدود والغنة عبر طوابع CTC بدون ضغط على المعالج.",
        effectivenessEn = "Ultra-fast word-by-word tracking, ~90 MB RAM footprint, with zero-overhead CTC timestamp duration hints for Madd and Ghunnah.",
        drawbacksAr = "يتعرف على الكلمات بدون إخراج التشكيل الكامل حرفياً، ويعتمد في ضبط الأخطاء الدقيقة على القواعد الصوتية.",
        drawbacksEn = "Outputs un-diacritized Arabic words; fine Tajweed checks rely on phonetic rules rather than full harakat decoding.",
        ramNoteAr = "خفيف جداً (~90 MB RAM)",
        ramNoteEn = "Very light (~90 MB RAM)",
        files = emptyList()
    ),
    VoicePackSpec(
        id = "qurankarim",
        nameAr = "حزمة QuranKarim (FastConformer مخفف)",
        nameEn = "QuranKarim Pack (Mixed FastConformer)",
        sizeMb = 88,
        engineType = VoiceEngineType.SHERPA_NEMO_CTC,
        isBuiltIn = false,
        summaryAr = "نموذج NeMo FastConformer مضغوط (INT4/INT8) متوافق مع Sherpa-ONNX.",
        summaryEn = "Mixed INT4/INT8 NeMo FastConformer compatible with Sherpa-ONNX.",
        effectivenessAr = "دقة عالية جداً في الآيات (~98%) مع إخراج التشكيل الكامل والحركات الدقيقة (Tashkeel) عبر محرك Sherpa-ONNX مباشرة.",
        effectivenessEn = "High verse accuracy (~98%) with full Arabic diacritics (Tashkeel) output directly through Sherpa-ONNX.",
        drawbacksAr = "حجم التحميل ~88 MB، ويحتاج ~280 MB RAM ومعالجاً متوسطاً أو حديثاً لتلاوة سلسة.",
        drawbacksEn = "~88 MB download; uses ~280 MB RAM and works best on mid-range or modern devices.",
        ramNoteAr = "متوسط (~280 MB RAM)",
        ramNoteEn = "Moderate (~280 MB RAM)",
        files = listOf(
            VoicePackFileSpec(
                url = "https://huggingface.co/TheGreatQuran/QuranKarim-SpeechToText-onnxModel/resolve/main/tokens.txt",
                localFileName = "tokens.txt"
            ),
            VoicePackFileSpec(
                url = "https://huggingface.co/TheGreatQuran/QuranKarim-SpeechToText-onnxModel/resolve/main/qurankarim-fastconformer-mixed.onnx",
                localFileName = "model.onnx"
            )
        )
    ),
    VoicePackSpec(
        id = "fastconformer",
        nameAr = "حزمة FastConformer CTC (Saboorhsn FP16)",
        nameEn = "FastConformer CTC Pack (FP16)",
        sizeMb = 219,
        engineType = VoiceEngineType.ONNX_FASTCONFORMER,
        isBuiltIn = false,
        summaryAr = "نموذج FastConformer CTC مدرّب على EveryAyah عبر مكتبة ONNX Runtime.",
        summaryEn = "FastConformer CTC trained on EveryAyah running via ONNX Runtime.",
        effectivenessAr = "يلتقط الحروف مع علامات التشكيل والتجويد بدقة قوية ويعمل عبر مكتبة ONNX Runtime المدمجة داخل التطبيق.",
        effectivenessEn = "Captures letters with Tajweed diacritics using the integrated ONNX Runtime library.",
        drawbacksAr = "حجم كبير (~219 MB) واستهلاك ذاكرة أعلى (~380 MB RAM) مع زمن تحليل أطول قليلاً على الهواتف الضعيفة.",
        drawbacksEn = "Larger ~219 MB download, ~380 MB RAM usage, and slightly higher latency on older CPUs.",
        ramNoteAr = "مرتفع (~350 MB RAM)",
        ramNoteEn = "Higher (~350 MB RAM)",
        files = listOf(
            VoicePackFileSpec(
                url = "https://huggingface.co/Saboorhsn/quran-stt-onnx/resolve/main/tokens.txt",
                localFileName = "tokens.txt"
            ),
            VoicePackFileSpec(
                url = "https://huggingface.co/Saboorhsn/quran-stt-onnx/resolve/main/onnx/model_fp16.onnx",
                localFileName = "model.onnx"
            )
        )
    ),
    VoicePackSpec(
        id = "wav2vec2_aligner",
        nameAr = "حزمة المحاذاة الصوتية (Wav2Vec2 CTC INT8)",
        nameEn = "Phonetic Aligner Pack (Wav2Vec2 INT8)",
        sizeMb = 340,
        engineType = VoiceEngineType.ONNX_WAV2VEC2,
        isBuiltIn = false,
        summaryAr = "محاذاة صوتية على مستوى الحروف عبر Wav2Vec2 XLSR-53 (ONNX Runtime).",
        summaryEn = "Character-level acoustic CTC model using Wav2Vec2 XLSR-53 (ONNX Runtime).",
        effectivenessAr = "يقارن الصوت الخام (16kHz) حرفاً بحرف لاكتشاف إبدال الحروف ومخارج النطق عبر ONNX Runtime.",
        effectivenessEn = "Processes raw 16kHz waveforms for character-level pronunciation and Makharij checking.",
        drawbacksAr = "يستهلك ~450 MB RAM وأثقل على البطارية؛ مخصص للتدقيق البطيء أكثر من التلاوة السريعة (الحدر).",
        drawbacksEn = "Uses ~450 MB RAM and more battery; suited for careful Tartil rather than fast Hadr.",
        ramNoteAr = "عالي (~450 MB RAM)",
        ramNoteEn = "Heavy (~450 MB RAM)",
        files = listOf(
            VoicePackFileSpec(
                url = "https://huggingface.co/Synthesium/quran-recitation-v2-onnx/resolve/main/wav2vec2-ar-ctc-aligner/vocab.json",
                localFileName = "vocab.json"
            ),
            VoicePackFileSpec(
                url = "https://huggingface.co/Synthesium/quran-recitation-v2-onnx/resolve/main/wav2vec2-ar-ctc-aligner/model.int8.onnx",
                localFileName = "model.onnx"
            )
        )
    )
)

class VoicePackDownloader(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val pauseRequested = ConcurrentHashMap<String, Boolean>()

    private val _packStates = MutableStateFlow<Map<String, VoicePackProgress>>(emptyMap())
    val packStates: StateFlow<Map<String, VoicePackProgress>> = _packStates.asStateFlow()

    private val _installedTick = MutableStateFlow(0)
    val installedTick: StateFlow<Int> = _installedTick.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    init {
        refreshAllStates()
    }

    fun getPackDir(packId: String): File {
        val dir = File(context.filesDir, "asr-packs/$packId")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun isPackInstalled(packId: String): Boolean {
        val spec = AVAILABLE_VOICE_PACKS.firstOrNull { it.id == packId } ?: return false
        if (spec.isBuiltIn) return true
        val dir = File(context.filesDir, "asr-packs/$packId")
        if (!dir.exists()) return false
        return spec.files.all { fileSpec ->
            val f = File(dir, fileSpec.localFileName)
            val minBytes = if (fileSpec.localFileName.endsWith(".onnx")) 100_000L else 32L
            f.exists() && f.length() > minBytes
        }
    }

    fun getInstalledSizeMb(packId: String): Float {
        val spec = AVAILABLE_VOICE_PACKS.firstOrNull { it.id == packId } ?: return 0f
        if (spec.isBuiltIn) return 0f
        val dir = File(context.filesDir, "asr-packs/$packId")
        if (!dir.exists()) return 0f
        var bytes = 0L
        dir.listFiles()?.forEach { if (it.isFile && !it.name.endsWith(".part")) bytes += it.length() }
        return bytes / (1024f * 1024f)
    }

    fun getTotalInstalledPacksMb(): Float {
        val root = File(context.filesDir, "asr-packs")
        if (!root.exists()) return 0f
        var bytes = 0L
        root.walkTopDown().forEach {
            if (it.isFile && !it.name.endsWith(".part")) bytes += it.length()
        }
        return bytes / (1024f * 1024f)
    }

    fun refreshAllStates() {
        val updated = LinkedHashMap<String, VoicePackProgress>()
        AVAILABLE_VOICE_PACKS.forEach { spec ->
            if (jobs.containsKey(spec.id)) {
                updated[spec.id] = _packStates.value[spec.id] ?: VoicePackProgress(VoicePackDownloadStatus.DOWNLOADING)
            } else if (isPackInstalled(spec.id)) {
                val sz = (getInstalledSizeMb(spec.id) * 1024f * 1024f).toLong()
                updated[spec.id] = VoicePackProgress(
                    status = VoicePackDownloadStatus.DOWNLOADED,
                    progress = 1f,
                    downloadedBytes = sz,
                    totalBytes = sz
                )
            } else {
                val dir = File(context.filesDir, "asr-packs/${spec.id}")
                val partFile = File(dir, "model.onnx.part")
                if (partFile.exists() && partFile.length() > 0L) {
                    val estTotal = spec.sizeMb * 1024L * 1024L
                    val prog = (partFile.length().toFloat() / estTotal.coerceAtLeast(1L).toFloat()).coerceIn(0.01f, 0.99f)
                    updated[spec.id] = VoicePackProgress(
                        status = VoicePackDownloadStatus.PAUSED,
                        progress = prog,
                        downloadedBytes = partFile.length(),
                        totalBytes = estTotal
                    )
                } else {
                    updated[spec.id] = VoicePackProgress(VoicePackDownloadStatus.NOT_DOWNLOADED)
                }
            }
        }
        _packStates.value = updated
    }

    private fun notificationIdFor(packId: String): Int = 4700 + (packId.hashCode() and 0x0FFF)

    private fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun downloadOrResumePack(
        packId: String,
        wifiOnly: Boolean,
        wifiRequiredMsg: String,
        isArabic: Boolean = true
    ) {
        val spec = AVAILABLE_VOICE_PACKS.firstOrNull { it.id == packId } ?: return
        if (spec.isBuiltIn || isPackInstalled(packId) || jobs.containsKey(packId)) return
        if (wifiOnly && !isWifiConnected()) {
            _lastError.value = wifiRequiredMsg
            return
        }

        pauseRequested[packId] = false
        _lastError.value = null
        val packDir = getPackDir(packId)
        val notifId = notificationIdFor(packId)
        val packTitle = if (isArabic) spec.nameAr else spec.nameEn

        val existingPartBytes = File(packDir, "model.onnx.part").takeIf { it.exists() }?.length() ?: 0L
        val estTotal = spec.sizeMb.toLong() * 1024L * 1024L
        _packStates.value = _packStates.value + (
            packId to VoicePackProgress(
                status = VoicePackDownloadStatus.DOWNLOADING,
                progress = if (estTotal > 0L) (existingPartBytes.toFloat() / estTotal.toFloat()).coerceIn(0.01f, 0.98f) else 0.01f,
                downloadedBytes = existingPartBytes,
                totalBytes = estTotal
            )
        )

        val job = scope.launch {
            try {
                for (fileSpec in spec.files) {
                    if (!isActive || pauseRequested[packId] == true) break
                    val targetFile = File(packDir, fileSpec.localFileName)
                    val minReadyBytes = if (fileSpec.localFileName.endsWith(".onnx")) 100_000L else 32L
                    if (targetFile.exists() && targetFile.length() > minReadyBytes) continue

                    val partFile = File(packDir, "${fileSpec.localFileName}.part")
                    val existingBytes = if (partFile.exists()) partFile.length() else 0L

                    var conn: HttpURLConnection? = null
                    try {
                        var currentUrl = fileSpec.url
                        var hops = 0
                        var code = 0
                        var activeRangeBytes = existingBytes
                        while (true) {
                            conn?.disconnect()
                            conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 20_000
                                readTimeout = 45_000
                                instanceFollowRedirects = false
                                setRequestProperty("User-Agent", "Qurani-Android/4.7.6")
                                if (activeRangeBytes > 0L) {
                                    setRequestProperty("Range", "bytes=$activeRangeBytes-")
                                }
                            }
                            conn.connect()
                            code = conn.responseCode
                            if (code in listOf(301, 302, 303, 307, 308)) {
                                val location = conn.getHeaderField("Location")
                                    ?: throw IllegalStateException("HTTP $code (${fileSpec.localFileName}): missing Location")
                                currentUrl = URL(URL(currentUrl), location).toString()
                                hops++
                                if (hops > 6) {
                                    throw IllegalStateException("Too many redirects (${fileSpec.localFileName})")
                                }
                                continue
                            }
                            if (code == 416 && activeRangeBytes > 0L) {
                                // Range not satisfiable -> restart this file cleanly from 0
                                partFile.delete()
                                activeRangeBytes = 0L
                                currentUrl = fileSpec.url
                                hops = 0
                                continue
                            }
                            break
                        }
                        val isResumed = (code == HttpURLConnection.HTTP_PARTIAL && activeRangeBytes > 0L)
                        if (code !in 200..299 && code != HttpURLConnection.HTTP_PARTIAL) {
                            throw IllegalStateException("HTTP $code (${fileSpec.localFileName})")
                        }

                        val resumeOffset = if (isResumed) activeRangeBytes else 0L
                        val contentLen = conn.contentLengthLong
                        val totalFileBytes = when {
                            contentLen > 0L -> resumeOffset + contentLen
                            fileSpec.localFileName == "model.onnx" -> spec.sizeMb.toLong() * 1024L * 1024L
                            else -> 16_384L
                        }

                        var downloaded = resumeOffset
                        var lastNotifMs = 0L
                        val buf = ByteArray(32 * 1024)

                        conn.inputStream.use { input ->
                            FileOutputStream(partFile, isResumed).use { output ->
                                while (isActive && pauseRequested[packId] != true) {
                                    val read = input.read(buf)
                                    if (read <= 0) break
                                    output.write(buf, 0, read)
                                    downloaded += read

                                    if (fileSpec.localFileName == "model.onnx") {
                                        val prog = (downloaded.toFloat() / totalFileBytes.coerceAtLeast(1L).toFloat()).coerceIn(0.01f, 0.99f)
                                        _packStates.value = _packStates.value + (
                                            packId to VoicePackProgress(
                                                status = VoicePackDownloadStatus.DOWNLOADING,
                                                progress = prog,
                                                downloadedBytes = downloaded,
                                                totalBytes = totalFileBytes
                                            )
                                        )
                                        val now = System.currentTimeMillis()
                                        if (now - lastNotifMs >= 450L) {
                                            lastNotifMs = now
                                            val pct = (prog * 100f).toInt().coerceIn(0, 99)
                                            val dlMb = String.format("%.1f", downloaded / (1024f * 1024f))
                                            val totMb = String.format("%.1f", totalFileBytes / (1024f * 1024f))
                                            DownloadNotificationHelper.showProgress(
                                                context = context,
                                                notificationId = notifId,
                                                title = packTitle,
                                                subtitle = "$pct% • $dlMb / $totMb MB",
                                                progressPct = pct
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!isActive || pauseRequested[packId] == true) {
                            throw CancellationException("Paused")
                        }

                        if (targetFile.exists()) targetFile.delete()
                        if (!partFile.renameTo(targetFile)) {
                            partFile.copyTo(targetFile, overwrite = true)
                            partFile.delete()
                        }
                    } finally {
                        runCatching { conn?.disconnect() }
                    }
                }

                if (isPackInstalled(packId)) {
                    val sz = (getInstalledSizeMb(packId) * 1024f * 1024f).toLong()
                    _packStates.value = _packStates.value + (
                        packId to VoicePackProgress(
                            status = VoicePackDownloadStatus.DOWNLOADED,
                            progress = 1f,
                            downloadedBytes = sz,
                            totalBytes = sz
                        )
                    )
                    _installedTick.value += 1
                    DownloadNotificationHelper.showCompleted(
                        context = context,
                        notificationId = notifId,
                        title = packTitle,
                        subtitle = if (isArabic) "اكتمل التحميل وأصبح جاهزاً للتفعيل" else "Download complete and ready to activate"
                    )
                } else {
                    throw IllegalStateException(
                        if (isArabic) "تعذر التحقق من ملفات الحزمة بعد التحميل" else "Pack verification failed after download"
                    )
                }
            } catch (_: CancellationException) {
                DownloadNotificationHelper.cancel(context, notifId)
                if (pauseRequested[packId] == true) {
                    val partLen = File(packDir, "model.onnx.part").takeIf { it.exists() }?.length() ?: 0L
                    val est = spec.sizeMb.toLong() * 1024L * 1024L
                    val prog = if (est > 0L) (partLen.toFloat() / est.toFloat()).coerceIn(0.01f, 0.99f) else 0f
                    _packStates.value = _packStates.value + (
                        packId to VoicePackProgress(
                            status = VoicePackDownloadStatus.PAUSED,
                            progress = prog,
                            downloadedBytes = partLen,
                            totalBytes = est
                        )
                    )
                } else {
                    _packStates.value = _packStates.value + (packId to VoicePackProgress(VoicePackDownloadStatus.NOT_DOWNLOADED))
                }
            } catch (e: Exception) {
                DownloadNotificationHelper.cancel(context, notifId)
                val msg = e.message ?: "Download failed"
                _lastError.value = msg
                val partLen = File(packDir, "model.onnx.part").takeIf { it.exists() }?.length() ?: 0L
                val est = spec.sizeMb.toLong() * 1024L * 1024L
                _packStates.value = _packStates.value + (
                    packId to VoicePackProgress(
                        status = VoicePackDownloadStatus.ERROR,
                        progress = if (est > 0L) (partLen.toFloat() / est.toFloat()).coerceIn(0f, 0.99f) else 0f,
                        downloadedBytes = partLen,
                        totalBytes = est,
                        errorMessage = msg
                    )
                )
            } finally {
                jobs.remove(packId)
            }
        }
        jobs[packId] = job
    }

    fun pauseDownload(packId: String) {
        pauseRequested[packId] = true
        jobs.remove(packId)?.cancel()
        DownloadNotificationHelper.cancel(context, notificationIdFor(packId))
        refreshAllStates()
    }

    fun cancelDownload(packId: String) {
        pauseRequested[packId] = false
        jobs.remove(packId)?.cancel()
        DownloadNotificationHelper.cancel(context, notificationIdFor(packId))
        val dir = File(context.filesDir, "asr-packs/$packId")
        if (dir.exists()) {
            dir.listFiles()?.forEach { f ->
                if (f.name.endsWith(".part") || !isPackInstalled(packId)) {
                    runCatching { f.delete() }
                }
            }
        }
        refreshAllStates()
    }

    fun deletePack(packId: String) {
        val spec = AVAILABLE_VOICE_PACKS.firstOrNull { it.id == packId } ?: return
        if (spec.isBuiltIn) return
        pauseRequested[packId] = false
        jobs.remove(packId)?.cancel()
        DownloadNotificationHelper.cancel(context, notificationIdFor(packId))
        val dir = File(context.filesDir, "asr-packs/$packId")
        if (dir.exists()) {
            runCatching { dir.deleteRecursively() }
        }
        _installedTick.value += 1
        refreshAllStates()
    }

    fun clearError() {
        _lastError.value = null
    }
}
