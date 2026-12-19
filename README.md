# My Health 0.1.0 — Android starter
Native Java Android app, no INTERNET permission, no external libraries. Source only: APK has not been compiled or device-tested here.

Features: local dashboard, adult profile/BMI, manual calorie/protein goals, editable approximate food entries, water tracking, weight entries, seven-day summary, dark/light switch, daily meal/water alarms, notification test, boot and time-change rescheduling. Not full MVP: advanced reminders, meal status, automatic calorie needs, charts, activity, sleep logs, backup/restore, and full editing/history are pending.

Build: JDK 17 + Gradle 8.9 + Android SDK 35; `gradle :app:assembleDebug`. GitHub Actions workflow is included. The first test APK may use an ephemeral debug signing key. For upgrades without uninstalling, configure MY_HEALTH_DEBUG_KEY before first real-use build: a base64-encoded personal debug keystore (alias androiddebugkey, store/key password android). Keep the keystore private and backed up. Never upload health data to GitHub. The app disables Android automatic backup; uninstall erases local data. For initial tests use dummy data.

Food defaults are rough illustrative serving estimates, not validated food-composition database values. Edit them using package labels or a reliable source; user-entered goals are not clinical advice. No precise delivery guarantee for alarms, especially without exact alarm permission, after force stop, or under device battery restrictions.
