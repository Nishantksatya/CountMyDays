package com.countmydays.app

import android.os.Bundle
import android.text.format.DateFormat
import androidx.appcompat.app.AppCompatActivity
import com.countmydays.app.databinding.ActivitySettingsBinding
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = Prefs(this)

        binding.buttonBack.setOnClickListener { finish() }
        binding.cardTargetDate.setOnClickListener { showDatePicker(prefs) }
        binding.switchReminder.isChecked = prefs.reminderEnabled
        binding.switchReminder.setOnCheckedChangeListener { _, checked ->
            prefs.reminderEnabled = checked
            ReminderScheduler.scheduleNext(this)
            refresh(prefs)
        }
        binding.rowReminderTime.setOnClickListener { showTimePicker(prefs) }

        refresh(prefs)
    }

    override fun onResume() {
        super.onResume()
        refresh(Prefs(this))
    }

    private fun refresh(prefs: Prefs) {
        val date = Countdown.targetDate(prefs.targetEpochDay)
        val days = Countdown.daysLeft(prefs.targetEpochDay)

        binding.textTargetValue.text = Countdown.formatDate(date)
        binding.textTargetHint.text = getString(
            if (days >= 0L) R.string.settings_days_remaining else R.string.settings_days_passed,
            kotlin.math.abs(days)
        )

        binding.textReminderTime.text = String.format(
            Locale.ENGLISH,
            "%02d:%02d",
            prefs.reminderHour,
            prefs.reminderMinute
        )
        binding.rowReminderTime.alpha = if (prefs.reminderEnabled) 1f else 0.4f
    }

    private fun showDatePicker(prefs: Prefs) {
        // MaterialDatePicker works in UTC: epochDay * millis per day lines up exactly.
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.pick_target_date)
            .setSelection(prefs.targetEpochDay * MILLIS_PER_DAY)
            .build()
        picker.addOnPositiveButtonClickListener { selectionUtcMillis ->
            prefs.targetEpochDay = selectionUtcMillis / MILLIS_PER_DAY
            refresh(Prefs(this))
            CountdownWidget.renderAll(this)
        }
        picker.show(supportFragmentManager, "target_date_picker")
    }

    private fun showTimePicker(prefs: Prefs) {
        val timeFormat =
            if (DateFormat.is24HourFormat(this)) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(timeFormat)
            .setHour(prefs.reminderHour)
            .setMinute(prefs.reminderMinute)
            .setTitleText(R.string.pick_reminder_time)
            .build()
        picker.addOnPositiveButtonClickListener {
            prefs.reminderHour = picker.hour
            prefs.reminderMinute = picker.minute
            ReminderScheduler.scheduleNext(this)
            refresh(Prefs(this))
        }
        picker.show(supportFragmentManager, "reminder_time_picker")
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
