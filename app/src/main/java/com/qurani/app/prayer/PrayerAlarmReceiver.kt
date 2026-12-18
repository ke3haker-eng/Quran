package com.qurani.app.prayer

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PrayerNotificationHelper.ACTION_PRE_PRAYER_ALERT -> {
                val prayerName = intent.getStringExtra(PrayerNotificationHelper.EXTRA_PRAYER_NAME) ?: "الصلاة"
                val minsLeft = intent.getIntExtra(PrayerNotificationHelper.EXTRA_MINUTES_LEFT, 10)
                PrayerNotificationHelper.showPrePrayerAlert(context, prayerName, minsLeft)
                PrayerNotificationHelper.showOrUpdateDailyNotification(context)
                PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
            }
            PrayerNotificationHelper.ACTION_MUTE_DAILY -> {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(PrayerNotificationHelper.NOTIF_ID_DAILY)
            }
            PrayerNotificationHelper.ACTION_REFRESH_DAILY -> {
                PrayerNotificationHelper.showOrUpdateDailyNotification(context)
                PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
            }
            PrayerNotificationHelper.ACTION_ENABLE_SILENT -> {
                PrayerNotificationHelper.enableSilentMode(context)
            }
            PrayerNotificationHelper.ACTION_RESTORE_RINGER -> {
                PrayerNotificationHelper.restoreRingerMode(context)
                PrayerNotificationHelper.showOrUpdateDailyNotification(context)
                PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                PrayerNotificationHelper.showOrUpdateDailyNotification(context)
                PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
                FridayKahfWorker.syncSchedule(context)
            }
        }
    }
}
