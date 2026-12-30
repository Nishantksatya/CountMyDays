package com.countmydays.app

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

/**
 * Posts the daily reminder notification and re-arms itself for the next day.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        val appContext = applicationContext
        NotificationHelper.showDailyReminder(appContext)
        // The reminder fires shortly after midnight, so refresh the widget too -
        // this is what makes the widget flip to the new day and new quote.
        CountdownWidget.renderAll(appContext)
        ReminderScheduler.scheduleNext(appContext)
        return Result.success()
    }
}
