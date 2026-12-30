# Keep model classes parsed with reflection-free JSON (org.json reads fields directly,
# so no extra JSON keep rules are needed). Custom rules below are only a safety net
# for the WorkManager worker and widget provider.

-keep class com.countmydays.app.ReminderWorker { *; }
-keep class com.countmydays.app.CountdownWidget { *; }
-keep class com.countmydays.app.BootReceiver { *; }
