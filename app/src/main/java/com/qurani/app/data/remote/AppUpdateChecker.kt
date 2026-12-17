package com.qurani.app.data.remote

import android.content.Context
import com.qurani.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val minSupportedVersionCode: Int,
    val title: String,
    val message: String,
    val changelog: List<String>,
    val downloadUrl: String
)

object AppUpdateChecker {
    // Raw GitHub URL pointing directly to update.json on the main branch
    const val UPDATE_JSON_URL =
        "https://raw.githubusercontent.com/ke3haker-e/qurani-updates/main/update.json"

    private const val PREFS_NAME = "qurani_update_prefs"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_DISMISSED_CODE = "dismissed_version_code"
    private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L // 6 hours

    suspend fun checkForUpdate(
        context: Context,
        forceManual: Boolean = false
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!forceManual) {
            val lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
            if (now - lastCheck < AUTO_CHECK_INTERVAL_MS) {
                return@withContext null
            }
        }

        val connection = try {
            (URL(UPDATE_JSON_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
                useCaches = false
                setRequestProperty("Accept", "application/json")
            }
        } catch (_: Exception) {
            return@withContext null
        }

        try {
            if (connection.responseCode !in 200..299) {
                return@withContext null
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)

            prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply()

            val latestCode = json.optInt("latest_version_code", 0)
            val latestName = json.optString("latest_version", "").trim()
            val minSupported = json.optInt("min_supported_version_code", 1)
            val title = json.optString("update_title", "يتوفر تحديث جديد!").trim()
            val message = json.optString(
                "update_message",
                "يرجى التحديث للحصول على الميزات الجديدة وإصلاحات الأداء."
            ).trim()
            val downloadUrl = json.optString("download_url", "").trim()

            val changelogList = buildList {
                val arr = json.optJSONArray("changelog")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "").trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }

            if (downloadUrl.isBlank() || latestName.isBlank()) {
                return@withContext null
            }

            val currentCode = BuildConfig.VERSION_CODE
            val isNewerByCode = latestCode > currentCode
            val isNewerByName = latestCode == 0 && compareVersionNames(latestName, BuildConfig.VERSION_NAME) > 0

            if (!isNewerByCode && !isNewerByName) {
                return@withContext null
            }

            if (!forceManual) {
                val dismissed = prefs.getInt(KEY_DISMISSED_CODE, -1)
                val isForced = currentCode < minSupported
                if (!isForced && latestCode > 0 && dismissed == latestCode) {
                    return@withContext null
                }
            }

            AppUpdateInfo(
                latestVersionCode = latestCode,
                latestVersionName = latestName,
                minSupportedVersionCode = minSupported,
                title = title,
                message = message,
                changelog = changelogList,
                downloadUrl = downloadUrl
            )
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    fun dismissVersion(context: Context, versionCode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_DISMISSED_CODE, versionCode)
            .apply()
    }

    private fun compareVersionNames(a: String, b: String): Int {
        val pa = a.split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
