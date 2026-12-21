package com.qurani.app.prayer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.qurani.app.MainActivity
import com.qurani.app.R
import com.qurani.app.data.local.PrayerKey
import com.qurani.app.data.local.PrayerTimesManager

object PrayerNotificationHelper {
    const val CHANNEL_DAILY = "qurani_prayer_daily"
    const val CHANNEL_ALERT_PREFIX = "qurani_prayer_alert_"
    const val NOTIF_ID_DAILY = 7101
    const val NOTIF_ID_ALERT = 7102

    const val ACTION_PRE_PRAYER_ALERT = "com.qurani.app.ACTION_PRE_PRAYER_ALERT"
    const val ACTION_MUTE_DAILY = "com.qurani.app.ACTION_MUTE_DAILY"
    const val ACTION_REFRESH_DAILY = "com.qurani.app.ACTION_REFRESH_DAILY"
    const val ACTION_ENABLE_SILENT = "com.qurani.app.ACTION_ENABLE_SILENT"
    const val ACTION_RESTORE_RINGER = "com.qurani.app.ACTION_RESTORE_RINGER"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_MINUTES_LEFT = "extra_minutes_left"

    private const val ALARM_REQUEST_CODE = 7201
    private const val SILENT_START_REQUEST_CODE = 7202
    private const val SILENT_END_REQUEST_CODE = 7203
    private const val ROLLOVER_REQUEST_CODE = 7204
    private const val SILENT_PREFS = "qurani_silent_prefs"
    private const val KEY_PREV_RINGER = "prev_ringer_mode"
    private const val SILENT_DURATION_MS = 15L * 60_000L

    fun hasDndPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun openDndSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                )
            }
        }
    }

    fun enableSilentMode(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val prefs = context.getSharedPreferences(SILENT_PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_PREV_RINGER)) {
            prefs.edit().putInt(KEY_PREV_RINGER, am.ringerMode).apply()
        }
        runCatching {
            am.ringerMode = if (hasDndPermission(context)) {
                AudioManager.RINGER_MODE_SILENT
            } else {
                AudioManager.RINGER_MODE_VIBRATE
            }
        }
    }

    fun restoreRingerMode(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val prefs = context.getSharedPreferences(SILENT_PREFS, Context.MODE_PRIVATE)
        val prev = prefs.getInt(KEY_PREV_RINGER, AudioManager.RINGER_MODE_NORMAL)
        prefs.edit().remove(KEY_PREV_RINGER).apply()
        runCatching {
            am.ringerMode = prev
        }
    }

    private fun ensureDailyChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_DAILY) == null) {
            val ch = NotificationChannel(
                CHANNEL_DAILY,
                "مواعيد الصلاة اليومية",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار دائم يعرض جميع مواعيد الصلاة لليوم الحالي"
                setShowBadge(false)
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun ensureAlertChannel(context: Context, customSoundUri: String?): String {
        val channelId = if (customSoundUri.isNullOrBlank()) {
            "${CHANNEL_ALERT_PREFIX}default"
        } else {
            "${CHANNEL_ALERT_PREFIX}${customSoundUri.hashCode()}"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(channelId) == null) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val ch = NotificationChannel(
                    channelId,
                    "تنبيه ما قبل الصلاة",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيه قبل موعد الصلاة بالوقت والصوت المخصص"
                    enableVibration(true)
                    val soundUri = if (!customSoundUri.isNullOrBlank()) {
                        Uri.parse(customSoundUri)
                    } else {
                        Uri.parse("android.resource://${context.packageName}/${R.raw.qurani_alert_chime}")
                    }
                    runCatching { setSound(soundUri, attrs) }
                }
                nm.createNotificationChannel(ch)
            }
        }
        return channelId
    }

    fun showOrUpdateDailyNotification(context: Context) {
        val cfg = PrayerTimesManager.loadConfig(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!cfg.persistentNotification) {
            nm.cancel(NOTIF_ID_DAILY)
            return
        }
        val today = PrayerTimesManager.getToday(context) ?: return
        val next = PrayerTimesManager.getNextPrayer(context, cfg)
        ensureDailyChannel(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val muteIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_MUTE_DAILY
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val refreshIntent = PendingIntent.getBroadcast(
            context,
            4,
            Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_REFRESH_DAILY
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fajrRaw = PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.FAJR, cfg)
        val sunriseRaw = PrayerTimesManager.getAdjustedSunrise(today, cfg)
        val dhuhrRaw = PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.DHUHR, cfg)
        val asrRaw = PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.ASR, cfg)
        val maghribRaw = PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.MAGHRIB, cfg)
        val ishaRaw = PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.ISHA, cfg)

        val remText = if (next != null) {
            val h = next.remainingMinutes / 60
            val m = next.remainingMinutes % 60
            if (h > 0) "بعد $h س $m د" else "بعد $m د"
        } else ""

        val chronoBase = if (next != null) {
            SystemClock.elapsedRealtime() + (next.triggerMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        } else {
            SystemClock.elapsedRealtime()
        }

        val collapsedView = RemoteViews(context.packageName, R.layout.notification_prayer_daily_collapsed).apply {
            setTextViewText(R.id.notif_collapsed_title, if (next != null) "التالي: ${next.key.labelAr}" else "مواعيد الصلاة اليوم")
            val nextTimeLabel = if (next != null) PrayerTimesManager.format12HourAr(next.timeText) else ""
            setTextViewText(R.id.notif_collapsed_subtitle, "${cfg.displayLocationAr.substringBefore("،")} • $nextTimeLabel")
            if (next != null) {
                setChronometer(R.id.notif_collapsed_chronometer, chronoBase, null, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    setChronometerCountDown(R.id.notif_collapsed_chronometer, true)
                }
            }
        }

        val expandedView = RemoteViews(context.packageName, R.layout.notification_prayer_daily).apply {
            setTextViewText(R.id.notif_city, cfg.displayLocationAr)
            val dateLine = if (today.hijriLabel.isNotBlank()) "${today.dayNameAr} • ${today.hijriLabel}" else "${today.dayNameAr} • ${today.gregorianLabel}"
            setTextViewText(R.id.notif_date, dateLine)
            if (next != null) {
                setChronometer(R.id.notif_next_chronometer, chronoBase, null, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    setChronometerCountDown(R.id.notif_next_chronometer, true)
                }
            }
            setTextViewText(R.id.time_fajr, fajrRaw)
            setTextViewText(R.id.time_sunrise, sunriseRaw)
            setTextViewText(R.id.time_dhuhr, dhuhrRaw)
            setTextViewText(R.id.time_asr, asrRaw)
            setTextViewText(R.id.time_maghrib, maghribRaw)
            setTextViewText(R.id.time_isha, ishaRaw)

            val activeTxt = 0xFF7CF03A.toInt()
            val whiteTxt = 0xFFFFFFFF.toInt()
            val dimTxt = 0xB8FFFFFF.toInt()

            val cols = listOf(
                Triple(PrayerKey.FAJR, R.id.col_fajr, Pair(R.id.lbl_fajr, R.id.time_fajr)),
                Triple(PrayerKey.DHUHR, R.id.col_dhuhr, Pair(R.id.lbl_dhuhr, R.id.time_dhuhr)),
                Triple(PrayerKey.ASR, R.id.col_asr, Pair(R.id.lbl_asr, R.id.time_asr)),
                Triple(PrayerKey.MAGHRIB, R.id.col_maghrib, Pair(R.id.lbl_maghrib, R.id.time_maghrib)),
                Triple(PrayerKey.ISHA, R.id.col_isha, Pair(R.id.lbl_isha, R.id.time_isha))
            )
            cols.forEach { (key, colId, ids) ->
                val isNext = next?.key == key
                setInt(
                    colId,
                    "setBackgroundResource",
                    if (isNext) R.drawable.bg_notif_prayer_active else 0
                )
                setTextColor(ids.first, if (isNext) activeTxt else dimTxt)
                setTextColor(ids.second, if (isNext) activeTxt else whiteTxt)
            }
            setOnClickPendingIntent(R.id.notif_btn_open, openAppIntent)
            setOnClickPendingIntent(R.id.notif_btn_refresh, refreshIntent)
            setOnClickPendingIntent(R.id.notif_btn_mute, muteIntent)
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(R.drawable.ic_stat_qurani)
            .setColor(0xFF0F6A4A.toInt())
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .build()

        runCatching { nm.notify(NOTIF_ID_DAILY, notif) }
    }

    fun showPrePrayerAlert(context: Context, prayerNameAr: String, minutesLeft: Int) {
        val cfg = PrayerTimesManager.loadConfig(context)
        val channelId = ensureAlertChannel(context, cfg.customSoundUri)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openAppIntent = PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_qurani)
            .setColor(0xFF0F6A4A.toInt())
            .setContentTitle("اقتربت صلاة $prayerNameAr")
            .setContentText("باقي $minutesLeft دقائق على الأذان")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "فتح المصحف", openAppIntent)

        if (!cfg.customSoundUri.isNullOrBlank()) {
            runCatching { builder.setSound(Uri.parse(cfg.customSoundUri)) }
        }

        runCatching { nm.notify(NOTIF_ID_ALERT, builder.build()) }
    }

    fun scheduleNextPrePrayerAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cfg = PrayerTimesManager.loadConfig(context)

        val pendingCancel = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_PRE_PRAYER_ALERT
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingCancel != null) {
            alarmManager.cancel(pendingCancel)
        }

        val rolloverCancel = PendingIntent.getBroadcast(
            context,
            ROLLOVER_REQUEST_CODE,
            Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_REFRESH_DAILY
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (rolloverCancel != null) {
            alarmManager.cancel(rolloverCancel)
        }

        val next = PrayerTimesManager.getNextPrayer(context, cfg) ?: return

        // Always schedule an exact rollover refresh 2s after prayer time arrives so the countdown immediately starts for the next prayer
        if (cfg.persistentNotification && next.triggerMillis + 2_000L > System.currentTimeMillis()) {
            scheduleExactSafe(
                alarmManager,
                next.triggerMillis + 2_000L,
                PendingIntent.getBroadcast(
                    context,
                    ROLLOVER_REQUEST_CODE,
                    Intent(context, PrayerAlarmReceiver::class.java).apply { action = ACTION_REFRESH_DAILY },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }

        // Schedule automatic silent window for the next prayer if enabled
        cancelSilentAlarms(alarmManager, context)
        if (cfg.silentDuringPrayer && next.triggerMillis > System.currentTimeMillis() + 5_000L) {
            scheduleExactSafe(
                alarmManager,
                next.triggerMillis,
                PendingIntent.getBroadcast(
                    context,
                    SILENT_START_REQUEST_CODE,
                    Intent(context, PrayerAlarmReceiver::class.java).apply { action = ACTION_ENABLE_SILENT },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            scheduleExactSafe(
                alarmManager,
                next.triggerMillis + SILENT_DURATION_MS,
                PendingIntent.getBroadcast(
                    context,
                    SILENT_END_REQUEST_CODE,
                    Intent(context, PrayerAlarmReceiver::class.java).apply { action = ACTION_RESTORE_RINGER },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }

        if (!cfg.preAlertEnabled) return
        val alertTimeMs = next.triggerMillis - (cfg.preAlertMinutes * 60_000L)
        if (alertTimeMs <= System.currentTimeMillis() + 5_000L) return

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRE_PRAYER_ALERT
            putExtra(EXTRA_PRAYER_NAME, next.key.labelAr)
            putExtra(EXTRA_MINUTES_LEFT, cfg.preAlertMinutes)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactSafe(alarmManager, alertTimeMs, pi)
    }

    private fun scheduleExactSafe(alarmManager: AlarmManager, timeMs: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMs, pi)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMs, pi)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, timeMs, pi)
            }
        } catch (_: SecurityException) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMs, pi)
            }
        }
    }

    private fun cancelSilentAlarms(alarmManager: AlarmManager, context: Context) {
        val startPi = PendingIntent.getBroadcast(
            context,
            SILENT_START_REQUEST_CODE,
            Intent(context, PrayerAlarmReceiver::class.java).apply { action = ACTION_ENABLE_SILENT },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (startPi != null) alarmManager.cancel(startPi)
        val endPi = PendingIntent.getBroadcast(
            context,
            SILENT_END_REQUEST_CODE,
            Intent(context, PrayerAlarmReceiver::class.java).apply { action = ACTION_RESTORE_RINGER },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (endPi != null) alarmManager.cancel(endPi)
    }

    fun cancelAll(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID_DAILY)
        nm.cancel(NOTIF_ID_ALERT)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val rolloverPi = PendingIntent.getBroadcast(
            context,
            ROLLOVER_REQUEST_CODE,
            Intent(context, PrayerAlarmReceiver::class.java).apply { action = ACTION_REFRESH_DAILY },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (rolloverPi != null) alarmManager.cancel(rolloverPi)
    }
}
