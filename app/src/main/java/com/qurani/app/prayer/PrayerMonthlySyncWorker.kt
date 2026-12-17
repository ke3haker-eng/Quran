package com.qurani.app.prayer

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.qurani.app.data.local.PrayerTimesManager
import java.util.concurrent.TimeUnit

class PrayerMonthlySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!PrayerTimesManager.isCurrentMonthCached(applicationContext)) {
            val res = PrayerTimesManager.syncCurrentMonth(applicationContext)
            if (res.isSuccess) {
                PrayerNotificationHelper.showOrUpdateDailyNotification(applicationContext)
                PrayerNotificationHelper.scheduleNextPrePrayerAlarm(applicationContext)
            } else {
                return Result.retry()
            }
        } else {
            PrayerNotificationHelper.showOrUpdateDailyNotification(applicationContext)
            PrayerNotificationHelper.scheduleNextPrePrayerAlarm(applicationContext)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "qurani_monthly_prayer_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<PrayerMonthlySyncWorker>(7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
