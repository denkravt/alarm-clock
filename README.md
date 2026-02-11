# Alarm Clock (Android)

Production-quality alarm clock app built with Kotlin, Jetpack Compose, and Material 3. The UI is styled to resemble the Google Alarm app (clean, minimal, high-contrast typography).

## Features
- Manual alarms with day-of-week recurrence and **every other week** option.
- Calendar-based alarms via the Android Calendar Provider (read-only).
- Exact alarm scheduling with `AlarmManager` and full-screen alert UI.
- Foreground ringing service with vibration + alarm audio.
- Debug logging and Firebase Crashlytics integration (setup instructions below).
- Unit tests for alarm scheduling logic.

## Setup
1. Open the project in Android Studio (Giraffe+).
2. Ensure Android SDK 34 is installed and `minSdk` is 24.
3. Add a Firebase project:
   - Create an Android app with applicationId `com.example.alarmclock`.
   - Download `google-services.json` and place it in `app/`.
   - Uncomment/enable Firebase plugins if you wish to enforce Crashlytics on build:
     - The build currently applies Firebase plugins only when `google-services.json` is present.
4. Run the app on a device (AlarmManager exact alarms require device permission prompts on Android 12+).

## Permissions
- `READ_CALENDAR` for calendar event alarms.
- `POST_NOTIFICATIONS` for full-screen alarm notifications (Android 13+).
- `SCHEDULE_EXACT_ALARM` for on-time delivery (Android 12+).

## Release signing
1. Create a keystore (Android Studio > Build > Generate Signed Bundle/APK) and keep it safe.
2. Create `keystore.properties` in the repo root (not committed):
```
storeFile=/absolute/path/to/justanalarm-release.jks
storePassword=your_store_password
keyAlias=justanalarm
keyPassword=your_key_password
```
3. Update `versionCode` and `versionName` in `app/build.gradle.kts` for each release.

## Release build
Generate a Play Store bundle:
```
./gradlew bundleRelease
```

## Testing
The project includes JVM unit tests under `app/src/test`. Run:
```
./gradlew test
```

> Note: The Gradle wrapper jar is not checked in. If needed, run `gradle wrapper` once you have Gradle installed, or use Android Studio’s Gradle sync.
