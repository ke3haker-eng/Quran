package com.qurani.app.voice

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class ReciterInfo(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val baseUrl: String
)

val AVAILABLE_RECITERS = listOf(
    ReciterInfo("afs", "مشاري راشد العفاسي", "Mishary Alafasy", "https://server8.mp3quran.net/afs/"),
    ReciterInfo("husary", "محمود خليل الحصري", "Mahmoud Al-Husary", "https://server13.mp3quran.net/husr/"),
    ReciterInfo("minsh", "محمد صديق المنشاوي", "Muhammad Al-Minshawi", "https://server10.mp3quran.net/minsh/"),
    ReciterInfo("maher", "ماهر المعيقلي", "Maher Al-Muaiqly", "https://server12.mp3quran.net/maher/"),
    ReciterInfo("basit", "عبد الباسط عبد الصمد", "Abdul Basit", "https://server7.mp3quran.net/basit/")
)

class SurahAudioDownloader(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<Int, Job>()

    private val _downloadingProgress = MutableStateFlow<Map<Int, Float>>(emptyMap())
    val downloadingProgress: StateFlow<Map<Int, Float>> = _downloadingProgress.asStateFlow()

    private val _downloadedTick = MutableStateFlow(0)
    val downloadedTick: StateFlow<Int> = _downloadedTick.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun getAudioFile(surahNumber: Int, reciterId: String): File {
        val dir = File(context.filesDir, "audio/$reciterId")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, String.format("%03d.mp3", surahNumber))
    }

    fun isDownloaded(surahNumber: Int, reciterId: String): Boolean {
        val f = getAudioFile(surahNumber, reciterId)
        return f.exists() && f.length() > 8192L
    }

    fun getSurahSizeMb(surahNumber: Int, reciterId: String): Float {
        val f = getAudioFile(surahNumber, reciterId)
        return if (f.exists()) f.length() / (1024f * 1024f) else 0f
    }

    fun getTotalDownloadedMb(): Float {
        val root = File(context.filesDir, "audio")
        if (!root.exists()) return 0f
        var bytes = 0L
        root.walkTopDown().forEach { if (it.isFile && it.name.endsWith(".mp3")) bytes += it.length() }
        return bytes / (1024f * 1024f)
    }

    fun deleteSurah(surahNumber: Int, reciterId: String) {
        cancelDownload(surahNumber)
        val f = getAudioFile(surahNumber, reciterId)
        if (f.exists()) f.delete()
        _downloadedTick.value += 1
    }

    fun cancelDownload(surahNumber: Int) {
        jobs.remove(surahNumber)?.cancel()
        _downloadingProgress.value = _downloadingProgress.value - surahNumber
        DownloadNotificationHelper.cancel(context, 4600 + surahNumber)
    }

    fun clearError() {
        _lastError.value = null
    }

    private fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }


    fun downloadMultipleSurahs(
        surahNumbers: List<Int>,
        reciterId: String,
        wifiOnly: Boolean,
        wifiRequiredMsg: String
    ) {
        if (wifiOnly && !isWifiConnected()) {
            _lastError.value = wifiRequiredMsg
            return
        }
        val toDownload = surahNumbers.distinct().filter { !isDownloaded(it, reciterId) && !jobs.containsKey(it) }
        if (toDownload.isEmpty()) return
        scope.launch {
            toDownload.chunked(2).forEach { batch ->
                val batchJobs = batch.map { sNum ->
                    launch {
                        downloadSurah(sNum, reciterId, wifiOnly, wifiRequiredMsg)
                        jobs[sNum]?.join()
                    }
                }
                batchJobs.forEach { it.join() }
            }
        }
    }

    fun downloadSurah(
        surahNumber: Int,
        reciterId: String,
        wifiOnly: Boolean,
        wifiRequiredMsg: String
    ) {
        if (isDownloaded(surahNumber, reciterId) || jobs.containsKey(surahNumber)) return
        if (wifiOnly && !isWifiConnected()) {
            _lastError.value = wifiRequiredMsg
            return
        }
        val reciter = AVAILABLE_RECITERS.firstOrNull { it.id == reciterId } ?: AVAILABLE_RECITERS.first()
        val urlStr = "${reciter.baseUrl}${String.format("%03d.mp3", surahNumber)}"
        val targetFile = getAudioFile(surahNumber, reciter.id)
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")

        _lastError.value = null
        _downloadingProgress.value = _downloadingProgress.value + (surahNumber to 0.02f)

        val job = scope.launch {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                }
                conn.connect()
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode}")
                }
                val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
                var downloaded = 0L
                var lastNotifMs = 0L
                val notifId = 4600 + surahNumber
                val notifTitle = "${reciter.nameAr} • سورة $surahNumber"
                val buf = ByteArray(16 * 1024)
                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val prog = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.99f)
                            _downloadingProgress.value = _downloadingProgress.value + (surahNumber to prog)
                            val now = System.currentTimeMillis()
                            if (now - lastNotifMs >= 450L) {
                                lastNotifMs = now
                                val pct = (prog * 100f).toInt().coerceIn(0, 99)
                                DownloadNotificationHelper.showProgress(context, notifId, notifTitle, "$pct%", pct)
                            }
                        }
                    }
                }
                if (tempFile.exists() && tempFile.length() > 8192L) {
                    if (targetFile.exists()) targetFile.delete()
                    tempFile.renameTo(targetFile)
                    _downloadedTick.value += 1
                    DownloadNotificationHelper.showCompleted(context, notifId, notifTitle, "تم التحميل")
                } else {
                    tempFile.delete()
                    DownloadNotificationHelper.cancel(context, notifId)
                }
            } catch (e: Exception) {
                runCatching { tempFile.delete() }
                DownloadNotificationHelper.cancel(context, 4600 + surahNumber)
                _lastError.value = e.message ?: "Download failed"
            } finally {
                runCatching { conn?.disconnect() }
                jobs.remove(surahNumber)
                _downloadingProgress.value = _downloadingProgress.value - surahNumber
            }
        }
        jobs[surahNumber] = job
    }
}
