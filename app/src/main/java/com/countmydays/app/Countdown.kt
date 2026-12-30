package com.countmydays.app

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Date math for the countdown. */
object Countdown {

    /** Whole days between today and the target date. Negative when the date has passed. */
    fun daysLeft(targetEpochDay: Long): Long =
        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.ofEpochDay(targetEpochDay))

    fun targetDate(targetEpochDay: Long): LocalDate = LocalDate.ofEpochDay(targetEpochDay)

    /** Example: "Mon, 10 Mar 2027". */
    fun formatDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH))
}
