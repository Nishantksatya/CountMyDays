package com.countmydays.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlin.math.abs

/**
 * Home screen widget showing the days left, the target date and the quote of the day.
 * The system refreshes it periodically (see res/xml/widget_info.xml); it is also
 * refreshed whenever any activity resumes.
 */
class CountdownWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        renderAll(context, appWidgetManager)
    }

    override fun onEnabled(context: Context) {
        renderAll(context)
    }

    companion object {

        fun renderAll(context: Context, manager: AppWidgetManager? = null) {
            val widgetManager = manager ?: AppWidgetManager.getInstance(context)
            val ids = widgetManager.getAppWidgetIds(ComponentName(context, CountdownWidget::class.java))
            if (ids.isEmpty()) return

            val prefs = Prefs(context)
            val days = Countdown.daysLeft(prefs.targetEpochDay)
            val target = Countdown.formatDate(Countdown.targetDate(prefs.targetEpochDay))
            val quote = QuoteStore.quoteForToday(context).quote

            val views = RemoteViews(context.packageName, R.layout.widget_countdown).apply {
                setTextViewText(R.id.widget_days, abs(days).toString())
                setTextViewText(
                    R.id.widget_label,
                    when {
                        days > 0L -> context.getString(R.string.widget_days_left)
                        days == 0L -> context.getString(R.string.widget_today)
                        else -> context.getString(R.string.widget_days_since)
                    }
                )
                setTextViewText(
                    R.id.widget_date,
                    context.getString(
                        if (days >= 0L) R.string.until_date else R.string.since_date,
                        target
                    )
                )
                setTextViewText(R.id.widget_quote, "\"${quote.text}\"")
                setTextViewText(R.id.widget_author, quote.author)
                setOnClickPendingIntent(R.id.widget_root, contentIntent(context))
            }

            for (appWidgetId in ids) {
                widgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun contentIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
