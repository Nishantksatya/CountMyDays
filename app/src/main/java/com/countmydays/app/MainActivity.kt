package com.countmydays.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.countmydays.app.databinding.ActivityMainBinding
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            // Nothing to do on denial: the reminder schedule stays armed and the user can
            // grant the permission later from system settings.
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        requestNotificationPermissionIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        // Keep the home screen widget in sync whenever the app is used.
        CountdownWidget.renderAll(this)
    }

    private fun refresh() {
        val prefs = Prefs(this)
        val days = Countdown.daysLeft(prefs.targetEpochDay)
        val target = Countdown.formatDate(Countdown.targetDate(prefs.targetEpochDay))

        binding.textDays.text = abs(days).toString()
        binding.textDaysLabel.setText(
            when {
                days > 0L -> R.string.days_left
                days == 0L -> R.string.today_is_the_day
                else -> R.string.days_since
            }
        )
        binding.textTargetDate.text = getString(
            if (days >= 0L) R.string.until_date else R.string.since_date,
            target
        )

        val indexed = QuoteStore.quoteForToday(this)
        binding.textQuote.text = indexed.quote.text
        binding.textAuthor.text = getString(R.string.quote_author, indexed.quote.author)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            Prefs(this).reminderEnabled &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
