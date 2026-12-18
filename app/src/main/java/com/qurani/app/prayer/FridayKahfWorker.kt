package com.qurani.app.prayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.qurani.app.MainActivity
import com.qurani.app.R
import com.qurani.app.data.local.PrayerTimesManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

class FridayKahfWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val cfg = PrayerTimesManager.loadConfig(applicationContext)
        if (!cfg.fridayKahfReminder) return Result.success()

        ensureChannel(applicationContext)
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openKahfIntent = PendingIntent.getActivity(
            applicationContext,
            7301,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_SURAH, 18)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_KAHF)
            .setSmallIcon(R.drawable.ic_stat_qurani)
            .setColor(0xFF0F6A4A.toInt())
            .setContentTitle("جمعة مباركة • تذكير سورة الكهف")
            .setContentText("لا تنسَ قراءة سورة الكهف اليوم والإكثار من الصلاة على النبي ﷺ")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openKahfIntent)
            .addAction(0, "فتح سورة الكهف", openKahfIntent)
            .build()

        runCatching { nm.notify(NOTIF_ID_KAHF, notif) }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "qurani_friday_kahf_reminder"
        const val CHANNEL_KAHF = "qurani_friday_kahf"
        const val NOTIF_ID_KAHF = 7105
        const val EXTRA_OPEN_SURAH = "extra_open_surah_number"

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_KAHF) == null) {
                val ch = NotificationChannel(
                    CHANNEL_KAHF,
                    "تذكير سورة الكهف (الجمعة)",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "تذكير أسبوعي صباح يوم الجمعة بقراءة سورة الكهف"
                }
                nm.createNotificationChannel(ch)
            }
        }

        fun syncSchedule(context: Context) {
            val cfg = PrayerTimesManager.loadConfig(context)
            val wm = WorkManager.getInstance(context)
            if (!cfg.fridayKahfReminder) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }

            val now = Calendar.getInstance()
            val target = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                var daysUntilFriday = (Calendar.FRIDAY - get(Calendar.DAY_OF_WEEK) + 7) % 7
                if (daysUntilFriday == 0 && timeInMillis <= now.timeInMillis) {
                    daysUntilFriday = 7
                }
                add(Calendar.DAY_OF_YEAR, daysUntilFriday)
            }

            val initialDelayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
            val req = PeriodicWorkRequestBuilder<FridayKahfWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .build()

            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }
    }
}
