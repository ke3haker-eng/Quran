package com.qurani.app.data.local

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure offline astronomical Prayer Times calculator (standard PrayTimes / NOAA solar equations).
 * Guarantees instant full-month prayer schedules with zero network dependency or HTTP errors.
 */
object PrayTimesCalculator {

    private val AR_MONTHS = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val AR_DAYS = mapOf(
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة",
        Calendar.SATURDAY to "السبت"
    )

    private data class MethodParams(
        val fajrAngle: Double,
        val ishaAngle: Double,
        val ishaIsMinutesAfterMaghrib: Boolean = false,
        val ishaMinutes: Double = 0.0
    )

    private fun paramsFor(method: Int): MethodParams = when (method) {
        1 -> MethodParams(18.0, 18.0)                                // Karachi
        2 -> MethodParams(15.0, 15.0)                                // ISNA
        4 -> MethodParams(18.5, 0.0, true, 90.0)                     // Umm al-Qura
        5 -> MethodParams(19.5, 17.5)                                // Egypt
        else -> MethodParams(18.0, 17.0)                             // MWL (3)
    }

    fun computeMonth(
        year: Int,
        month1Based: Int,
        latitude: Double,
        longitude: Double,
        method: Int,
        asrSchool: Int
    ): List<PrayerDay> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month1Based - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val tz = TimeZone.getDefault()
        val p = paramsFor(method)
        val asrFactor = if (asrSchool == 1) 2.0 else 1.0
        val result = ArrayList<PrayerDay>(daysInMonth)

        for (day in 1..daysInMonth) {
            cal.set(year, month1Based - 1, day, 12, 0, 0)
            val tzHours = tz.getOffset(cal.timeInMillis) / 3_600_000.0
            val jd = julianDate(year, month1Based, day) - longitude / (15.0 * 24.0)

            val sunEq = sunPosition(jd)
            val decl = sunEq.first
            val eqT = sunEq.second

            val dhuhr = 12.0 + tzHours - longitude / 15.0 - eqT
            val sunrise = dhuhr - hourAngle(latitude, decl, 0.833) / 15.0
            val sunset = dhuhr + hourAngle(latitude, decl, 0.833) / 15.0
            val fajr = dhuhr - hourAngle(latitude, decl, p.fajrAngle) / 15.0
            val asr = dhuhr + asrHourAngle(latitude, decl, asrFactor) / 15.0
            val maghrib = sunset
            val isha = if (p.ishaIsMinutesAfterMaghrib) {
                maghrib + p.ishaMinutes / 60.0
            } else {
                dhuhr + hourAngle(latitude, decl, p.ishaAngle) / 15.0
            }

            val dayNameAr = AR_DAYS[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
            val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, day)
            val gregLabel = "$day ${AR_MONTHS[(month1Based - 1).coerceIn(0, 11)]} $year"

            result.add(
                PrayerDay(
                    dateKey = dateKey,
                    dayNumber = day,
                    dayNameAr = dayNameAr,
                    gregorianLabel = gregLabel,
                    hijriLabel = "",
                    fajr = formatHours(fajr),
                    sunrise = formatHours(sunrise),
                    dhuhr = formatHours(dhuhr),
                    asr = formatHours(asr),
                    maghrib = formatHours(maghrib),
                    isha = formatHours(isha)
                )
            )
        }
        return result
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqT = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqT
    }

    private fun hourAngle(lat: Double, decl: Double, angle: Double): Double {
        val num = -dsin(angle) - dsin(lat) * dsin(decl)
        val den = dcos(lat) * dcos(decl)
        val cosH = (num / den).coerceIn(-1.0, 1.0)
        return darccos(cosH)
    }

    private fun asrHourAngle(lat: Double, decl: Double, factor: Double): Double {
        val diff = kotlin.math.abs(lat - decl)
        val altAngle = -darccot(factor + dtan(diff))
        return hourAngle(lat, decl, altAngle)
    }

    private fun formatHours(hoursRaw: Double): String {
        val totalMinutes = ((fixHour(hoursRaw) * 60.0) + 0.5).toInt()
        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun fixAngle(a: Double): Double = (a - 360.0 * floor(a / 360.0))
    private fun fixHour(a: Double): Double = (a - 24.0 * floor(a / 24.0))
    private fun dsin(d: Double): Double = sin(d * PI / 180.0)
    private fun dcos(d: Double): Double = cos(d * PI / 180.0)
    private fun dtan(d: Double): Double = tan(d * PI / 180.0)
    private fun darcsin(x: Double): Double = asin(x) * 180.0 / PI
    private fun darccos(x: Double): Double = acos(x) * 180.0 / PI
    private fun darctan2(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI
    private fun darccot(x: Double): Double = atan(1.0 / x) * 180.0 / PI
}
