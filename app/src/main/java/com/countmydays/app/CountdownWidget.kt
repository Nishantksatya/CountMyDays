package com.countmydays.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import android.widget.RemoteViews
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Home screen widget showing the days left, the target date and the quote of the day.
 * The system refreshes it periodically (see res/xml/widget_info.xml); it is also
 * refreshed whenever any activity resumes or the widget is resized.
 *
 * The quote font size is fitted to the widget's current size: larger widgets get a
 * larger quote text, and long quotes shrink until they fit the available space.
 */
class CountdownWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        renderAll(context, appWidgetManager)
    }

    override fun onEnabled(context: Context) {
        renderAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        // Re-render on every resize so the quote font re-fits the new dimensions.
        renderAll(context, appWidgetManager)
    }

    companion object {

        private const val QUOTE_MAX_SP = 22f
        private const val QUOTE_MIN_SP = 7f
        private const val QUOTE_STEP_SP = 0.5f
        private const val QUOTE_LINE_SPACING = 1.15f

        private const val FALLBACK_WIDTH_DP = 250
        private const val FALLBACK_HEIGHT_DP = 140

        private data class QuoteSizing(
            val textSizeSp: Float,
            val maxLines: Int
        )

        fun renderAll(context: Context, manager: AppWidgetManager? = null) {
            val widgetManager = manager ?: AppWidgetManager.getInstance(context)
            val ids = widgetManager.getAppWidgetIds(ComponentName(context, CountdownWidget::class.java))
            if (ids.isEmpty()) return

            val prefs = Prefs(context)
            val days = Countdown.daysLeft(prefs.targetEpochDay)
            val target = Countdown.formatDate(Countdown.targetDate(prefs.targetEpochDay))
            val quote = QuoteStore.quoteForToday(context).quote
            val quoteText = "\"${quote.text}\""
            val label = when {
                days > 0L -> context.getString(R.string.widget_days_left)
                days == 0L -> context.getString(R.string.widget_today)
                else -> context.getString(R.string.widget_days_since)
            }
            val dateText = context.getString(
                if (days >= 0L) R.string.until_date else R.string.since_date,
                target
            )

            for (appWidgetId in ids) {
                val options = widgetManager.getAppWidgetOptions(appWidgetId)
                val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                val sizing = computeQuoteSizing(context, quoteText, widthDp, heightDp)

                val views = RemoteViews(context.packageName, R.layout.widget_countdown).apply {
                    setTextViewText(R.id.widget_days, abs(days).toString())
                    setTextViewText(R.id.widget_label, label)
                    setTextViewText(R.id.widget_date, dateText)
                    setTextViewText(R.id.widget_quote, quoteText)
                    setTextViewTextSize(
                        R.id.widget_quote,
                        TypedValue.COMPLEX_UNIT_SP,
                        sizing.textSizeSp
                    )
                    setInt(R.id.widget_quote, "setMaxLines", sizing.maxLines)
                    setTextViewText(R.id.widget_author, quote.author)
                    setOnClickPendingIntent(R.id.widget_root, contentIntent(context))
                }
                widgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        /**
         * Finds the largest quote font size (between QUOTE_MIN_SP and QUOTE_MAX_SP)
         * whose wrapped text fits in the space left inside the widget after the
         * header, date, author and padding.
         */
        private fun computeQuoteSizing(
            context: Context,
            quoteText: String,
            widthDp: Int,
            heightDp: Int
        ): QuoteSizing {
            val metrics = context.resources.displayMetrics
            val density = metrics.density
            val scaledDensity = metrics.scaledDensity

            val actualWidthDp = if (widthDp > 0) widthDp else FALLBACK_WIDTH_DP
            val actualHeightDp = if (heightDp > 0) heightDp else FALLBACK_HEIGHT_DP

            val widgetWidthPx = actualWidthDp * density
            val widgetHeightPx = actualHeightDp * density

            val availableWidthPx = max(
                1f,
                widgetWidthPx - 36f * density - 2f * density
            )

            // Everything except the quote itself: vertical padding (18dp top/bottom),
            // days number (42sp), label (13sp), date (12sp + 8dp margin),
            // quote top margin (10dp), author (11sp + 4dp margin), and a safety gap.
            val fixedHeightPx =
                36f * density +
                    lineHeightPx(42f, scaledDensity) +
                    lineHeightPx(13f, scaledDensity) +
                    (8f * density + lineHeightPx(12f, scaledDensity)) +
                    10f * density +
                    (4f * density + lineHeightPx(11f, scaledDensity)) +
                    4f * density
            val availableHeightPx = max(1f, widgetHeightPx - fixedHeightPx)

            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
            var chosenSizeSp = QUOTE_MIN_SP
            var chosenLines = 1
            var fitted = false

            var sizeSp = QUOTE_MAX_SP
            while (sizeSp >= QUOTE_MIN_SP) {
                paint.textSize = sizeSp * scaledDensity
                val layout = buildLayout(quoteText, paint, availableWidthPx)
                if (layout.height <= availableHeightPx) {
                    chosenSizeSp = sizeSp
                    chosenLines = layout.lineCount
                    fitted = true
                    break
                }
                sizeSp -= QUOTE_STEP_SP
            }

            if (!fitted) {
                paint.textSize = QUOTE_MIN_SP * scaledDensity
                val layout = buildLayout(quoteText, paint, availableWidthPx)
                val firstLineHeight = max(1f, (layout.getLineBottom(0) - layout.getLineTop(0)).toFloat())
                val linesThatFit = max(1, (availableHeightPx / firstLineHeight).toInt())
                chosenSizeSp = QUOTE_MIN_SP
                chosenLines = min(layout.lineCount, linesThatFit)
            }

            return QuoteSizing(chosenSizeSp, max(1, chosenLines))
        }

        private fun lineHeightPx(sp: Float, scaledDensity: Float): Float =
            sp * scaledDensity * 1.2f

        @Suppress("DEPRECATION")
        private fun buildLayout(text: String, paint: TextPaint, widthPx: Float): StaticLayout =
            StaticLayout(
                text,
                paint,
                max(1, widthPx.toInt()),
                Layout.Alignment.ALIGN_NORMAL,
                QUOTE_LINE_SPACING,
                0f,
                false
            )

        private fun contentIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
