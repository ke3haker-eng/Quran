package com.qurani.app.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class PrayerDay(
    val dateKey: String,        // "yyyy-MM-dd"
    val dayNumber: Int,
    val dayNameAr: String,
    val gregorianLabel: String,
    val hijriLabel: String,
    val fajr: String,           // "HH:mm"
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

enum class PrayerKey(val labelAr: String, val labelEn: String) {
    FAJR("الفجر", "Fajr"),
    DHUHR("الظهر", "Dhuhr"),
    ASR("العصر", "Asr"),
    MAGHRIB("المغرب", "Maghrib"),
    ISHA("العشاء", "Isha")
}

data class PrayerConfig(
    val city: String = "Deir al-Balah",
    val country: String = "Palestine",
    val displayLocationAr: String = "دير البلح، فلسطين",
    val calculationMethod: Int = 3,          // 3=MWL, 4=Umm al-Qura, 5=Egypt, 2=ISNA, 1=Karachi
    val asrSchool: Int = 0,                  // 0=Shafi/Standard, 1=Hanafi
    val dstOffsetHours: Int = 0,             // 0 or +1 manual override
    val persistentNotification: Boolean = true,
    val preAlertEnabled: Boolean = true,
    val preAlertMinutes: Int = 10,
    val customSoundUri: String? = null,
    val customSoundName: String? = null,
    val fridayKahfReminder: Boolean = true,
    val silentDuringPrayer: Boolean = false,
    val offsetFajr: Int = 0,
    val offsetDhuhr: Int = 0,
    val offsetAsr: Int = 0,
    val offsetMaghrib: Int = 0,
    val offsetIsha: Int = 0
)

data class NextPrayerInfo(
    val key: PrayerKey,
    val timeText: String,
    val triggerMillis: Long,
    val remainingMinutes: Long,
    val progressFraction: Float
)

data class PresetCity(
    val labelAr: String,
    val city: String,
    val country: String,
    val defaultMethod: Int,
    val latitude: Double,
    val longitude: Double
)

object PrayerTimesManager {
    private const val PREFS_NAME = "qurani_prayer_prefs"
    private const val KEY_CONFIG = "prayer_config_json"
    private const val KEY_MONTH_CACHE = "prayer_month_cache_json"
    private const val KEY_CACHED_YEAR_MONTH = "cached_year_month"
    private const val KEY_LAST_SYNC_MS = "last_sync_ms"

    val PRESET_CITIES: List<PresetCity> = listOf(
        PresetCity("دير البلح، فلسطين", "Deir al-Balah", "Palestine", 3, 31.4170, 34.3510),
        PresetCity("غزة، فلسطين", "Gaza", "Palestine", 3, 31.5017, 34.4668),
        PresetCity("القدس، فلسطين", "Jerusalem", "Palestine", 3, 31.7683, 35.2137),
        PresetCity("رام الله، فلسطين", "Ramallah", "Palestine", 3, 31.9038, 35.2034),
        PresetCity("نابلس، فلسطين", "Nablus", "Palestine", 3, 32.2211, 35.2544),
        PresetCity("الخليل، فلسطين", "Hebron", "Palestine", 3, 31.5326, 35.0998),
        PresetCity("عمّان، الأردن", "Amman", "Jordan", 3, 31.9454, 35.9284),
        PresetCity("القاهرة، مصر", "Cairo", "Egypt", 5, 30.0444, 31.2357),
        PresetCity("مكة المكرمة، السعودية", "Makkah", "Saudi Arabia", 4, 21.4225, 39.8262),
        PresetCity("المدينة المنورة، السعودية", "Madinah", "Saudi Arabia", 4, 24.5247, 39.5692),
        PresetCity("الرياض، السعودية", "Riyadh", "Saudi Arabia", 4, 24.7136, 46.6753),
        PresetCity("دبي، الإمارات", "Dubai", "United Arab Emirates", 4, 25.2048, 55.2708),
        PresetCity("الكويت، الكويت", "Kuwait City", "Kuwait", 3, 29.3759, 47.9774),
        PresetCity("الدوحة، قطر", "Doha", "Qatar", 4, 25.2854, 51.5310),
        PresetCity("بغداد، العراق", "Baghdad", "Iraq", 3, 33.3152, 44.3661),
        PresetCity("دمشق، سوريا", "Damascus", "Syria", 3, 33.5138, 36.2765),
        PresetCity("إسطنبول، تركيا", "Istanbul", "Turkey", 3, 41.0082, 28.9784),
        PresetCity("الجزائر، الجزائر", "Algiers", "Algeria", 3, 36.7538, 3.0588),
        PresetCity("الرباط، المغرب", "Rabat", "Morocco", 3, 34.0209, -6.8416),
        PresetCity("تونس، تونس", "Tunis", "Tunisia", 3, 36.8065, 10.1815)
    )

    val CALCULATION_METHODS: List<Pair<Int, String>> = listOf(
        3 to "رابطة العالم الإسلامي (MWL)",
        4 to "أم القرى (مكة المكرمة)",
        5 to "الهيئة المصرية العامة للمساحة",
        2 to "أمريكا الشمالية (ISNA)",
        1 to "جامعة كراتشي"
    )

    fun loadConfig(context: Context): PrayerConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONFIG, null) ?: return PrayerConfig()
        return try {
            val j = JSONObject(raw)
            PrayerConfig(
                city = j.optString("city", "Deir al-Balah"),
                country = j.optString("country", "Palestine"),
                displayLocationAr = j.optString("displayLocationAr", "دير البلح، فلسطين"),
                calculationMethod = j.optInt("calculationMethod", 3),
                asrSchool = j.optInt("asrSchool", 0),
                dstOffsetHours = j.optInt("dstOffsetHours", 0),
                persistentNotification = j.optBoolean("persistentNotification", true),
                preAlertEnabled = j.optBoolean("preAlertEnabled", true),
                preAlertMinutes = j.optInt("preAlertMinutes", 10),
                customSoundUri = j.optString("customSoundUri", "").takeIf { it.isNotBlank() },
                customSoundName = j.optString("customSoundName", "").takeIf { it.isNotBlank() },
                fridayKahfReminder = j.optBoolean("fridayKahfReminder", true),
                silentDuringPrayer = j.optBoolean("silentDuringPrayer", false),
                offsetFajr = j.optInt("offsetFajr", 0),
                offsetDhuhr = j.optInt("offsetDhuhr", 0),
                offsetAsr = j.optInt("offsetAsr", 0),
                offsetMaghrib = j.optInt("offsetMaghrib", 0),
                offsetIsha = j.optInt("offsetIsha", 0)
            )
        } catch (_: Exception) {
            PrayerConfig()
        }
    }

    fun saveConfig(context: Context, config: PrayerConfig) {
        val j = JSONObject().apply {
            put("city", config.city)
            put("country", config.country)
            put("displayLocationAr", config.displayLocationAr)
            put("calculationMethod", config.calculationMethod)
            put("asrSchool", config.asrSchool)
            put("dstOffsetHours", config.dstOffsetHours)
            put("persistentNotification", config.persistentNotification)
            put("preAlertEnabled", config.preAlertEnabled)
            put("preAlertMinutes", config.preAlertMinutes)
            put("customSoundUri", config.customSoundUri ?: "")
            put("customSoundName", config.customSoundName ?: "")
            put("fridayKahfReminder", config.fridayKahfReminder)
            put("silentDuringPrayer", config.silentDuringPrayer)
            put("offsetFajr", config.offsetFajr)
            put("offsetDhuhr", config.offsetDhuhr)
            put("offsetAsr", config.offsetAsr)
            put("offsetMaghrib", config.offsetMaghrib)
            put("offsetIsha", config.offsetIsha)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONFIG, j.toString())
            .apply()
    }

    fun getLastSyncMillis(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_SYNC_MS, 0L)

    fun getCachedYearMonth(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CACHED_YEAR_MONTH, null)

    fun loadMonthlyCache(context: Context): List<PrayerDay> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MONTH_CACHE, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        PrayerDay(
                            dateKey = o.optString("dateKey"),
                            dayNumber = o.optInt("dayNumber"),
                            dayNameAr = o.optString("dayNameAr"),
                            gregorianLabel = o.optString("gregorianLabel"),
                            hijriLabel = o.optString("hijriLabel"),
                            fajr = o.optString("fajr"),
                            sunrise = o.optString("sunrise"),
                            dhuhr = o.optString("dhuhr"),
                            asr = o.optString("asr"),
                            maghrib = o.optString("maghrib"),
                            isha = o.optString("isha")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun isCurrentMonthCached(context: Context): Boolean {
        val cal = Calendar.getInstance()
        val ym = String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        return getCachedYearMonth(context) == ym && loadMonthlyCache(context).isNotEmpty()
    }

    suspend fun syncCurrentMonth(
        context: Context,
        config: PrayerConfig = loadConfig(context)
    ): Result<List<PrayerDay>> = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val ym = String.format(Locale.US, "%04d-%02d", year, month)

        val preset = PRESET_CITIES.firstOrNull {
            it.city.equals(config.city, ignoreCase = true)
        } ?: PRESET_CITIES.first()

        val encodedCity = URLEncoder.encode(config.city, "UTF-8")
        val encodedCountry = URLEncoder.encode(config.country, "UTF-8")
        val urlsToTry = listOf(
            "https://api.aladhan.com/v1/calendar/$year/$month" +
                "?latitude=${preset.latitude}&longitude=${preset.longitude}" +
                "&method=${config.calculationMethod}&school=${config.asrSchool}",
            "https://api.aladhan.com/v1/calendarByCity/$year/$month" +
                "?city=$encodedCity&country=$encodedCountry" +
                "&method=${config.calculationMethod}&school=${config.asrSchool}"
        )

        var fetchedBody: String? = null
        var lastError: Exception? = null
        for (urlStr in urlsToTry) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 12000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "QuraniAndroid/5.2 (Android)")
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    fetchedBody = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    break
                } else {
                    lastError = IllegalStateException("HTTP $code")
                }
            } catch (e: Exception) {
                lastError = e
            } finally {
                conn?.disconnect()
            }
        }

        if (fetchedBody == null) {
            // Instant offline astronomical fallback: never block on Aladhan HTTP 500 or missing internet
            val localDays = PrayTimesCalculator.computeMonth(
                year = year,
                month1Based = month,
                latitude = preset.latitude,
                longitude = preset.longitude,
                method = config.calculationMethod,
                asrSchool = config.asrSchool
            )
            saveMonthlyCache(context, ym, localDays)
            return@withContext Result.success(localDays)
        }

        try {
            val body = fetchedBody
            val root = JSONObject(body)
            val data = root.getJSONArray("data")
            val days = ArrayList<PrayerDay>(data.length())

            val weekdayMap = mapOf(
                "Sunday" to "الأحد",
                "Monday" to "الإثنين",
                "Tuesday" to "الثلاثاء",
                "Wednesday" to "الأربعاء",
                "Thursday" to "الخميس",
                "Friday" to "الجمعة",
                "Saturday" to "السبت"
            )

            for (i in 0 until data.length()) {
                val entry = data.getJSONObject(i)
                val timings = entry.getJSONObject("timings")
                val dateObj = entry.getJSONObject("date")
                val greg = dateObj.getJSONObject("gregorian")
                val hijri = dateObj.getJSONObject("hijri")

                val dayNum = greg.optString("day", "${i + 1}").toIntOrNull() ?: (i + 1)
                val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNum)
                val weekdayEn = greg.optJSONObject("weekday")?.optString("en", "") ?: ""
                val dayNameAr = weekdayMap[weekdayEn] ?: weekdayEn
                val gregMonthEn = greg.optJSONObject("month")?.optString("en", "") ?: ""
                val gregorianLabel = "$dayNum $gregMonthEn $year"

                val hDay = hijri.optString("day", "")
                val hMonthAr = hijri.optJSONObject("month")?.optString("ar", "") ?: ""
                val hYear = hijri.optString("year", "")
                val hijriLabel = "$hDay $hMonthAr $hYear".trim()

                days.add(
                    PrayerDay(
                        dateKey = dateKey,
                        dayNumber = dayNum,
                        dayNameAr = dayNameAr,
                        gregorianLabel = gregorianLabel,
                        hijriLabel = hijriLabel,
                        fajr = cleanTime(timings.optString("Fajr")),
                        sunrise = cleanTime(timings.optString("Sunrise")),
                        dhuhr = cleanTime(timings.optString("Dhuhr")),
                        asr = cleanTime(timings.optString("Asr")),
                        maghrib = cleanTime(timings.optString("Maghrib")),
                        isha = cleanTime(timings.optString("Isha"))
                    )
                )
            }

            saveMonthlyCache(context, ym, days)
            Result.success(days)
        } catch (_: Exception) {
            val localDays = PrayTimesCalculator.computeMonth(
                year = year,
                month1Based = month,
                latitude = preset.latitude,
                longitude = preset.longitude,
                method = config.calculationMethod,
                asrSchool = config.asrSchool
            )
            saveMonthlyCache(context, ym, localDays)
            Result.success(localDays)
        }
    }

    private fun saveMonthlyCache(context: Context, ym: String, days: List<PrayerDay>) {
        val arr = JSONArray()
        days.forEach { d ->
            arr.put(JSONObject().apply {
                put("dateKey", d.dateKey)
                put("dayNumber", d.dayNumber)
                put("dayNameAr", d.dayNameAr)
                put("gregorianLabel", d.gregorianLabel)
                put("hijriLabel", d.hijriLabel)
                put("fajr", d.fajr)
                put("sunrise", d.sunrise)
                put("dhuhr", d.dhuhr)
                put("asr", d.asr)
                put("maghrib", d.maghrib)
                put("isha", d.isha)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MONTH_CACHE, arr.toString())
            .putString(KEY_CACHED_YEAR_MONTH, ym)
            .putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
            .apply()
    }

    fun getToday(context: Context): PrayerDay? {
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        return loadMonthlyCache(context).firstOrNull { it.dateKey == todayKey }
    }

    fun adjustedTime(rawHhMm: String, offsetMinutes: Int, dstHours: Int): String {
        val parts = rawHhMm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return rawHhMm
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return rawHhMm
        val total = (h * 60 + m + offsetMinutes + dstHours * 60 + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
    }

    fun getAdjustedTimeFor(day: PrayerDay, key: PrayerKey, cfg: PrayerConfig): String = when (key) {
        PrayerKey.FAJR -> adjustedTime(day.fajr, cfg.offsetFajr, cfg.dstOffsetHours)
        PrayerKey.DHUHR -> adjustedTime(day.dhuhr, cfg.offsetDhuhr, cfg.dstOffsetHours)
        PrayerKey.ASR -> adjustedTime(day.asr, cfg.offsetAsr, cfg.dstOffsetHours)
        PrayerKey.MAGHRIB -> adjustedTime(day.maghrib, cfg.offsetMaghrib, cfg.dstOffsetHours)
        PrayerKey.ISHA -> adjustedTime(day.isha, cfg.offsetIsha, cfg.dstOffsetHours)
    }

    fun getAdjustedSunrise(day: PrayerDay, cfg: PrayerConfig): String =
        adjustedTime(day.sunrise, 0, cfg.dstOffsetHours)

    fun format12HourAr(hhmm: String): String {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return hhmm
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return hhmm
        val isPm = h >= 12
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val suffix = if (isPm) "م" else "ص"
        return String.format(Locale.US, "%d:%02d %s", h12, m, suffix)
    }

    fun getNextPrayer(context: Context, cfg: PrayerConfig = loadConfig(context)): NextPrayerInfo? {
        val today = getToday(context) ?: return null
        val now = Calendar.getInstance()
        val nowMs = now.timeInMillis

        val entries = PrayerKey.entries.map { key ->
            val timeStr = getAdjustedTimeFor(today, key, cfg)
            val triggerMs = toTodayMillis(timeStr, now)
            Triple(key, timeStr, triggerMs)
        }

        val upcoming = entries.firstOrNull { it.third > nowMs }
        if (upcoming != null) {
            val prevIdx = entries.indexOf(upcoming) - 1
            val prevMs = if (prevIdx >= 0) entries[prevIdx].third else (upcoming.third - 6L * 3600_000L)
            val span = (upcoming.third - prevMs).coerceAtLeast(1L)
            val prog = ((nowMs - prevMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            return NextPrayerInfo(
                key = upcoming.first,
                timeText = upcoming.second,
                triggerMillis = upcoming.third,
                remainingMinutes = ((upcoming.third - nowMs) / 60_000L).coerceAtLeast(0L),
                progressFraction = prog
            )
        }

        // Next prayer is tomorrow's Fajr
        val fajrTomorrow = getAdjustedTimeFor(today, PrayerKey.FAJR, cfg)
        val tomorrowCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val triggerMs = toTodayMillis(fajrTomorrow, tomorrowCal)
        return NextPrayerInfo(
            key = PrayerKey.FAJR,
            timeText = fajrTomorrow,
            triggerMillis = triggerMs,
            remainingMinutes = ((triggerMs - nowMs) / 60_000L).coerceAtLeast(0L),
            progressFraction = 0.05f
        )
    }

    private fun toTodayMillis(hhmm: String, base: Calendar): Long {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return (base.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun cleanTime(raw: String): String =
        raw.substringBefore(" ").trim().take(5)
}
