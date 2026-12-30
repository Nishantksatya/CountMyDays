package com.countmydays.app

import android.content.Context
import java.time.LocalDate

/**
 * Small wrapper around SharedPreferences holding all user settings.
 * Default target date: 10 March 2027.
 */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** The date the user counts down to, as an epoch day (days since 1970-01-01). */
    var targetEpochDay: Long
        get() = sp.getLong(KEY_TARGET_EPOCH_DAY, LocalDate.of(2027, 3, 10).toEpochDay())
        set(value) = sp.edit().putLong(KEY_TARGET_EPOCH_DAY, value).apply()

    /** Whether the daily reminder notification is switched on. */
    var reminderEnabled: Boolean
        get() = sp.getBoolean(KEY_REMINDER_ENABLED, true)
        set(value) = sp.edit().putBoolean(KEY_REMINDER_ENABLED, value).apply()

    /** Hour of day (0-23) for the daily reminder. */
    var reminderHour: Int
        get() = sp.getInt(KEY_REMINDER_HOUR, 8)
        set(value) = sp.edit().putInt(KEY_REMINDER_HOUR, value).apply()

    /** Minute of hour (0-59) for the daily reminder. */
    var reminderMinute: Int
        get() = sp.getInt(KEY_REMINDER_MINUTE, 0)
        set(value) = sp.edit().putInt(KEY_REMINDER_MINUTE, value).apply()

    private companion object {
        const val FILE_NAME = "countmydays_prefs"
        const val KEY_TARGET_EPOCH_DAY = "target_epoch_day"
        const val KEY_REMINDER_ENABLED = "reminder_enabled"
        const val KEY_REMINDER_HOUR = "reminder_hour"
        const val KEY_REMINDER_MINUTE = "reminder_minute"
    }
}
