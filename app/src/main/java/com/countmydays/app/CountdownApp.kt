package com.countmydays.app

import android.app.Application

/**
 * Application class: creates the notification channel up front and makes sure a daily
 * reminder is scheduled as soon as the process starts.
 */
class CountdownApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        ReminderScheduler.scheduleNext(this)
    }
}
