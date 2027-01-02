# CountMyDays

A clean, minimal Android countdown app with a daily quote. Pick a date (default:
**10 March 2027**), and the app shows how many days are left with a new motivational,
life, success or wisdom quote every day. **741 quotes are bundled inside the app** so it
works 100% offline.

Built for **Android 16 (API 36)** with Kotlin, Material 3 and ViewBinding. Runs on
Android 8.0 (API 26) and newer.

## Features

- **Countdown** to any user-chosen target date; big day counter with "days left",
  "days since" or "It is today!" states.
- **Quote of the day**: 741 offline quotes (Motivation, Life, Success, Wisdom). One new
  quote appears every day at midnight - the pick is deterministic
  (epoch day modulo quote count), so it is stable all day long.
- **Daily reminder notification** via WorkManager, with a user-configurable time
  (default 08:00). Re-armed automatically after device reboot and after each notification.
- **Home screen widget** showing the day count, target date and today's quote. The
  quote font automatically fits the widget: it scales up on larger widgets and shrinks
  to fit long quotes, updating whenever the widget is resized.
- **Settings screen** with Material date picker, reminder toggle and time picker.
- Clean minimal Material 3 design, English only, no internet permission needed.

## Project structure

```
CountMyDays/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── assets/quotes.json              <- bundled quote library (741 quotes)
│   ├── java/com/countmydays/app/
│   │   ├── CountdownApp.kt             <- Application: channel + first reminder schedule
│   │   ├── MainActivity.kt             <- countdown screen
│   │   ├── SettingsActivity.kt         <- date picker, reminder toggle and time
│   │   ├── QuoteStore.kt               <- offline quote loading + quote-of-the-day logic
│   │   ├── Countdown.kt                <- date math
│   │   ├── Prefs.kt                    <- SharedPreferences wrapper
│   │   ├── NotificationHelper.kt       <- channel + daily reminder notification
│   │   ├── ReminderScheduler.kt        <- WorkManager scheduling
│   │   ├── ReminderWorker.kt           <- posts notification, re-arms next day
│   │   ├── BootReceiver.kt             <- re-arms reminder after reboot
│   │   └── CountdownWidget.kt          <- home screen widget
│   └── res/
│       ├── layout/activity_main.xml    <- countdown screen
│       ├── layout/activity_settings.xml
│       ├── layout/widget_countdown.xml
│       ├── values/ (strings, colors, themes)
│       ├── drawable/ (icons, widget background)
│       ├── mipmap-anydpi-v26/ (adaptive launcher icon)
│       └── xml/widget_info.xml
├── build.gradle.kts                    <- AGP 8.10.1, Kotlin 2.1.21
├── settings.gradle.kts
└── gradle/wrapper/                     <- Gradle 8.11.1
```

## How to build

1. Install **Android Studio Meerkat (2024.3.1) or newer** with JDK 17.
2. Open the `CountMyDays` folder (File > Open) and let Gradle sync.
3. Run the `app` configuration on a device or emulator with Android 8.0+.

Or from the command line:

```
./gradlew assembleDebug      # debug APK at app/build/outputs/apk/debug/
./gradlew assembleRelease    # unsigned release APK (minified + resource-shrunk)
```

## Customising

- **Default target date**: change `LocalDate.of(2027, 3, 10)` in
  `app/src/main/java/com/countmydays/app/Prefs.kt`.
- **Default reminder time**: change the defaults in `Prefs.kt` (`reminderHour`,
  `reminderMinute`).
- **Quotes**: edit `app/src/main/assets/quotes.json` (a JSON array of objects with
  `id`, `text`, `author`, `category`). Category labels shown in the UI are the
  capitalized category names (`motivation`, `life`, `success`, `wisdom`).

## Permissions

- `POST_NOTIFICATIONS` - requested at runtime (Android 13+) so the daily reminder can show.
- `RECEIVE_BOOT_COMPLETED` - re-arms the daily reminder after the device restarts.

No internet access, location, storage or any other permission is used.

## Notes

- Quote texts are real, well-known sayings with their commonly cited authors; where the
  original source is uncertain the author is listed as "Unknown" or "Proverb". A few
  entries use the attribution that is popular in mainstream quote collections even when
  scholars debate it (for example some Ralph Waldo Emerson and Mahatma Gandhi lines).
- The daily reminder uses WorkManager (inexact timing), so the notification may arrive
  within a small window around the chosen time, which preserves battery life and avoids
  the exact-alarm permission on modern Android.
