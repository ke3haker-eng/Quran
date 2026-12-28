package com.qurani.app.voice

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches and caches the full public catalog of Quran reciters from mp3quran.net
 * and persists any reciters the user adopts so they appear alongside built-in reciters.
 */
object OnlineReciterCatalog {
    private const val API_URL = "https://mp3quran.net/api/v3/reciters?language=ar"
    private const val PREFS_NAME = "qurani_custom_reciters"
    private const val KEY_ADOPTED = "adopted_reciters_json"
    private const val KEY_CACHED_CATALOG = "cached_catalog_json"

    @Volatile
    private var memoryCatalog: List<ReciterInfo>? = null

    fun getAdoptedReciters(context: Context): List<ReciterInfo> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ADOPTED, null) ?: return emptyList()
        return parseReciterInfoList(raw)
    }

    fun getAllReciters(context: Context): List<ReciterInfo> {
        val adopted = getAdoptedReciters(context)
        val builtInIds = AVAILABLE_RECITERS.map { it.id }.toSet()
        return AVAILABLE_RECITERS + adopted.filter { it.id !in builtInIds }
    }

    fun findById(context: Context, reciterId: String): ReciterInfo? {
        return getAllReciters(context).firstOrNull { it.id == reciterId }
            ?: AVAILABLE_RECITERS.firstOrNull()
    }

    fun adoptReciter(context: Context, reciter: ReciterInfo) {
        if (AVAILABLE_RECITERS.any { it.id == reciter.id }) return
        val current = getAdoptedReciters(context).toMutableList()
        if (current.none { it.id == reciter.id }) {
            current.add(0, reciter)
            saveReciterInfoList(context, KEY_ADOPTED, current)
        }
    }

    fun removeAdoptedReciter(context: Context, reciterId: String) {
        val current = getAdoptedReciters(context).filter { it.id != reciterId }
        saveReciterInfoList(context, KEY_ADOPTED, current)
    }

    suspend fun searchReciters(context: Context, query: String): Result<List<ReciterInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val catalog = loadOrFetchCatalog(context)
                val q = normalizeArabic(query.trim())
                if (q.isEmpty()) {
                    catalog.take(50)
                } else {
                    val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
                    catalog.filter { rec ->
                        val normAr = normalizeArabic(rec.nameAr)
                        val normEn = rec.nameEn.lowercase()
                        tokens.all { tok -> normAr.contains(tok) || normEn.contains(tok) }
                    }.take(50)
                }
            }
        }

    private fun loadOrFetchCatalog(context: Context): List<ReciterInfo> {
        memoryCatalog?.takeIf { it.isNotEmpty() }?.let { return it }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val fetched = runCatching { fetchFromNetwork() }.getOrNull()
        if (!fetched.isNullOrEmpty()) {
            memoryCatalog = fetched
            saveReciterInfoList(context, KEY_CACHED_CATALOG, fetched)
            return fetched
        }

        val cachedRaw = prefs.getString(KEY_CACHED_CATALOG, null)
        if (!cachedRaw.isNullOrBlank()) {
            val parsed = parseReciterInfoList(cachedRaw)
            if (parsed.isNotEmpty()) {
                memoryCatalog = parsed
                return parsed
            }
        }
        error("تعذر الاتصال بقاعدة بيانات القراء. تحقق من الإنترنت.")
    }

    private fun fetchFromNetwork(): List<ReciterInfo> {
        val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                error("HTTP ${conn.responseCode}")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val arr = root.optJSONArray("reciters") ?: JSONArray()
            val out = mutableListOf<ReciterInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("id", -1)
                val nameAr = obj.optString("name", "").trim()
                if (id < 0 || nameAr.isBlank()) continue
                val moshafArr = obj.optJSONArray("moshaf") ?: continue
                for (j in 0 until moshafArr.length()) {
                    val m = moshafArr.optJSONObject(j) ?: continue
                    val surahTotal = m.optInt("surah_total", 0)
                    val server = m.optString("server", "").trim()
                    if (surahTotal < 1 || !server.startsWith("http")) continue
                    val normalizedServer = if (server.endsWith("/")) server else "$server/"
                    val moshafName = m.optString("name", "").trim()
                    val partialTag = if (surahTotal < 114) " [$surahTotal سورة]" else ""
                    val displayName = if (moshafName.isNotBlank() && j > 0) {
                        "$nameAr ($moshafName)"
                    } else if (moshafName.isNotBlank() && !moshafName.contains("حفص عن عاصم - مرتل")) {
                        "$nameAr ($moshafName)"
                    } else {
                        nameAr
                    }
                    val moshafId = m.optInt("id", j)
                    out.add(
                        ReciterInfo(
                            id = "mp3q_${id}_$moshafId",
                            nameAr = displayName + partialTag,
                            nameEn = displayName + partialTag,
                            baseUrl = normalizedServer
                        )
                    )
                }
            }
            out.distinctBy { it.baseUrl }
        } finally {
            conn.disconnect()
        }
    }

    private fun normalizeArabic(text: String): String {
        return text
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    private fun saveReciterInfoList(context: Context, key: String, list: List<ReciterInfo>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("nameAr", r.nameAr)
                    put("nameEn", r.nameEn)
                    put("baseUrl", r.baseUrl)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, arr.toString())
            .apply()
    }

    private fun parseReciterInfoList(raw: String): List<ReciterInfo> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "")
                    val nameAr = o.optString("nameAr", "")
                    val nameEn = o.optString("nameEn", nameAr)
                    val baseUrl = o.optString("baseUrl", "")
                    if (id.isNotBlank() && nameAr.isNotBlank() && baseUrl.startsWith("http")) {
                        add(ReciterInfo(id, nameAr, nameEn, baseUrl))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
