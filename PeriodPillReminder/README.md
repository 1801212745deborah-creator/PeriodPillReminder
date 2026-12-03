# Period Pill Reminder (Native Android — Kotlin + Jetpack Compose)

A personal, offline, ad-free Android app for tracking a menstrual cycle and firing persistent twice-daily pill reminders on **Day 15 through Day 24**.

## Features Implemented
- **Single-Screen Compose UI (`MainActivity.kt`)**: Large, daylight-legible status display showing current cycle day, exact Day 15 medication start date, active medication day status, `"Previous round finished. Waiting for next period."` on Day 25+, and a prominent `"Mark Period Day 1"` button.
- **Local Persistence (`CyclePreferencesRepository.kt`)**: Stores the cycle anchor date locally with Jetpack `DataStore` Preferences.
- **Reliable Exact Scheduling (`PillAlarmScheduler.kt` & `BootReceiver.kt`)**: Schedules 20 exact `AlarmManager.setExactAndAllowWhileIdle` alarms (6:30 AM and 6:30 PM for Days 15–24) and restores them automatically after device reboot.
- **Persistent Foreground Service Notification (`PillReminderForegroundService.kt`)**: Posts a high-priority `setOngoing(true)` notification (`"Time to take your pill (morning & evening dose)."`) tied to a foreground service (`foregroundServiceType="specialUse"`), with a **"Taken"** action button that cancels the notification and stops the foreground service.

## How to Build the APK & Install on Your Phone

### Option 1: Android Studio (Easiest)
1. Install **Android Studio** (Ladybug / Meerkat or newer).
2. Open the `android-project` folder via **File → Open**.
3. Wait for Gradle Sync to finish downloading the Android SDK & dependencies.
4. Go to **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Once finished, click **locate** in the notification popup to find `app/build/outputs/apk/debug/app-debug.apk`.
6. Transfer `app-debug.apk` to your phone (USB, Google Drive, email, etc.), tap it on your phone, and allow **Install unknown apps** when prompted.

### Option 2: Command Line + ADB (USB Debugging)
1. Enable **Developer Options** and **USB Debugging** on your Android phone, then connect it via USB.
2. Inside the `android-project` directory (after generating the Gradle wrapper or using Android Studio's embedded Gradle):
   ```bash
   ./gradlew assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. On Android 13+, tap **Allow Notifications** and **Allow Exact Alarms & Reminders** inside the app on first launch.
