package com.countmydays.app

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Schedules the daily reminder with WorkManager as a one-time job that fires at the next
 * occurrence of the user's chosen time; the worker reschedules itself for the next day
 * after every run. The job is also re-armed on device boot (see [BootReceiver]).
 */
object ReminderScheduler {

    private const val WORK_NAME = "daily_quote_reminder"

    fun scheduleNext(context: Context) {
        val workManager = WorkManager.getInstance(context)
        val prefs = Prefs(context)
        if (!prefs.reminderEnabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }

        val now = LocalDateTime.now()
        var next = now.with(LocalTime.of(prefs.reminderHour, prefs.reminderMinute))
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(Duration.between(now, next))
            .build()

        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
