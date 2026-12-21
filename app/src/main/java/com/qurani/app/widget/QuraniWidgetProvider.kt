package com.qurani.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.qurani.app.MainActivity
import com.qurani.app.R
import com.qurani.app.data.local.PrayerTimesManager

class QuraniWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val cfg = PrayerTimesManager.loadConfig(context)
        val next = PrayerTimesManager.getNextPrayer(context, cfg)
        val city = cfg.displayLocationAr.substringBefore("،")

        for (widgetId in appWidgetIds) {
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val views = RemoteViews(context.packageName, R.layout.qurani_widget).apply {
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                if (next != null) {
                    setTextViewText(R.id.widget_title, "التالي: ${next.key.labelAr}")
                    setTextViewText(R.id.widget_subtitle, "$city • ${PrayerTimesManager.format12HourAr(next.timeText)}")
                    val h = next.remainingMinutes / 60
                    val m = next.remainingMinutes % 60
                    setTextViewText(R.id.widget_prayer_badge, if (h > 0) "${h}س ${m}د" else "${m}د")
                }
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
