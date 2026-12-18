package com.qurani.app.prayer

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AlertSoundPreset(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val url: String
)

object PrayerSoundPackManager {
    private const val DIR_NAME = "prayer_sounds"

    val PRESETS: List<AlertSoundPreset> = listOf(
        AlertSoundPreset(
            id = "adhan_makkah",
            titleAr = "أذان مكة المكرمة",
            subtitleAr = "صوت هادئ وخاشع — تحميل مرة واحدة",
            url = "https://www.islamcan.com/audio/adhan/azan1.mp3"
        ),
        AlertSoundPreset(
            id = "adhan_madinah",
            titleAr = "أذان المسجد النبوي",
            subtitleAr = "توقيت المدينة — تحميل مرة واحدة",
            url = "https://www.islamcan.com/audio/adhan/azan2.mp3"
        ),
        AlertSoundPreset(
            id = "takbeer_short",
            titleAr = "تكبير قصير للتنبيه",
            subtitleAr = "مناسب لتنبيه ما قبل الصلاة",
            url = "https://www.islamcan.com/audio/adhan/azan3.mp3"
        )
    )

    private var activePlayer: MediaPlayer? = null

    private fun soundFile(context: Context, id: String): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$id.mp3")
    }

    fun isDownloaded(context: Context, id: String): Boolean {
        val f = soundFile(context, id)
        return f.exists() && f.length() > 10_000L
    }

    fun getContentUri(context: Context, id: String): Uri? {
        val f = soundFile(context, id)
        if (!f.exists() || f.length() < 10_000L) return null
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
        }.getOrNull()
    }

    suspend fun downloadOnce(context: Context, preset: AlertSoundPreset): Result<Uri> =
        withContext(Dispatchers.IO) {
            val target = soundFile(context, preset.id)
            if (isDownloaded(context, preset.id)) {
                val uri = getContentUri(context, preset.id)
                if (uri != null) return@withContext Result.success(uri)
            }
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(preset.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "QuraniAndroid/5.3")
                }
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode}"))
                }
                val tmp = File(target.parentFile, "${preset.id}.tmp")
                conn.inputStream.use { input ->
                    tmp.outputStream().use { out -> input.copyTo(out) }
                }
                if (tmp.length() < 10_000L) {
                    tmp.delete()
                    return@withContext Result.failure(IllegalStateException("ملف غير صالح"))
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                val uri = getContentUri(context, preset.id)
                    ?: return@withContext Result.failure(IllegalStateException("FileProvider error"))
                Result.success(uri)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }

    fun togglePreview(context: Context, id: String): Boolean {
        stopPreview()
        val f = soundFile(context, id)
        if (!f.exists()) return false
        return try {
            activePlayer = MediaPlayer().apply {
                setDataSource(f.absolutePath)
                setOnCompletionListener { stopPreview() }
                prepare()
                start()
            }
            true
        } catch (_: Exception) {
            stopPreview()
            false
        }
    }

    fun stopPreview() {
        runCatching {
            activePlayer?.stop()
            activePlayer?.release()
        }
        activePlayer = null
    }
}
