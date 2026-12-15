package com.qurani.app.data.local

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

data class QcfFontPackState(
    val downloadedPages: Int = 0,
    val totalPages: Int = 604,
    val isDownloading: Boolean = false,
    val errorMessage: String? = null
) {
    val isComplete: Boolean get() = downloadedPages >= totalPages
    val progress: Float get() = (downloadedPages.toFloat() / totalPages.coerceAtLeast(1)).coerceIn(0f, 1f)
}

class FontPackManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val _state = MutableStateFlow(QcfFontPackState())
    val state: StateFlow<QcfFontPackState> = _state.asStateFlow()

    init {
        refreshCount()
    }

    private fun fontsDir(): File {
        val dir = File(context.filesDir, "qcf-v2-fonts")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getPageFontFile(pageNumber: Int): File? {
        val safePage = pageNumber.coerceIn(1, 604)
        val file = File(fontsDir(), "p$safePage.ttf")
        return if (file.exists() && file.length() > 8_192L) file else null
    }

    fun refreshCount() {
        val dir = fontsDir()
        val count = dir.listFiles()?.count {
            it.isFile && it.name.startsWith("p") && it.name.endsWith(".ttf") && it.length() > 8_192L
        } ?: 0
        _state.value = _state.value.copy(
            downloadedPages = count.coerceAtMost(604),
            isDownloading = downloadJob?.isActive == true
        )
    }

    private fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun downloadAllPages(wifiOnly: Boolean, wifiRequiredMsg: String) {
        if (downloadJob?.isActive == true) return
        if (wifiOnly && !isWifiConnected()) {
            _state.value = _state.value.copy(errorMessage = wifiRequiredMsg)
            return
        }
        _state.value = _state.value.copy(isDownloading = true, errorMessage = null)
        downloadJob = scope.launch {
            try {
                val dir = fontsDir()
                val buf = ByteArray(16 * 1024)
                var completed = dir.listFiles()?.count {
                    it.isFile && it.name.startsWith("p") && it.name.endsWith(".ttf") && it.length() > 8_192L
                } ?: 0
                _state.value = _state.value.copy(downloadedPages = completed.coerceAtMost(604))

                for (page in 1..604) {
                    if (!isActive) break
                    val target = File(dir, "p$page.ttf")
                    if (target.exists() && target.length() > 8_192L) continue

                    val part = File(dir, "p$page.ttf.part")
                    val url = "https://verses.quran.foundation/fonts/quran/hafs/v2/ttf/p$page.ttf"
                    var conn: HttpURLConnection? = null
                    try {
                        conn = (URL(url).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 15_000
                            readTimeout = 25_000
                            instanceFollowRedirects = true
                            setRequestProperty("User-Agent", "Qurani-Android/4.8.2")
                        }
                        conn.connect()
                        val code = conn.responseCode
                        if (code !in 200..299) {
                            throw IllegalStateException("HTTP $code (p$page.ttf)")
                        }
                        conn.inputStream.use { input ->
                            FileOutputStream(part, false).use { out ->
                                while (isActive) {
                                    val r = input.read(buf)
                                    if (r <= 0) break
                                    out.write(buf, 0, r)
                                }
                            }
                        }
                        if (!isActive) throw CancellationException("Cancelled")
                        if (target.exists()) target.delete()
                        if (!part.renameTo(target)) {
                            part.copyTo(target, overwrite = true)
                            part.delete()
                        }
                        completed++
                        _state.value = _state.value.copy(downloadedPages = completed.coerceAtMost(604))
                    } finally {
                        runCatching { conn?.disconnect() }
                        if (part.exists()) runCatching { part.delete() }
                    }
                }
                refreshCount()
            } catch (_: CancellationException) {
                refreshCount()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isDownloading = false,
                    errorMessage = e.message ?: "Download failed"
                )
            } finally {
                _state.value = _state.value.copy(isDownloading = false)
            }
        }
    }

    fun pauseOrCancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        refreshCount()
    }

    fun deletePack() {
        downloadJob?.cancel()
        downloadJob = null
        val dir = fontsDir()
        if (dir.exists()) {
            runCatching { dir.deleteRecursively() }
        }
        _state.value = QcfFontPackState(downloadedPages = 0, totalPages = 604, isDownloading = false)
    }
}
