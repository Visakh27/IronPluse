# IronPulse

An offline-first Android app for tracking gym workouts, progressive overload, and body metrics—with **read-only** integration for **Fitbit Air** data via **Android Health Connect**.

## Features
- **Active Workout Logger** — Start an empty workout or pick a routine, log weight/reps/set type (`W`/`N`/`D`/`F`), see previous-session hints, and get automatic PR badges.
- **Rest Timer** — Background countdown service with a persistent notification (`+15s` / `Skip`) and optional vibration.
- **Routines & Exercise Library** — 60+ pre-seeded gym exercises, starter Push/Pull/Legs templates, and custom exercise/routine builders.
- **Fitbit Air via Health Connect (Read-Only)** — Displays daily steps, 7-day step trend, active calories, resting & latest heart rate, sleep duration, latest weight, and recent exercise sessions synced from Google Health.
- **Progress & History** — Workout log with expandable details, Estimated 1RM / Max Weight / Volume / Body Weight charts, and PR leaderboard.
- **Material You & Local Backups** — Dynamic colors (Android 12+), System/Light/Dark mode, `kg`/`lb` toggle, and JSON/CSV export & JSON restore.

## Tech Stack
- Kotlin, Jetpack Compose, Material 3 (Material You)
- Room (SQLite) & DataStore Preferences
- Android Health Connect (`androidx.health.connect:connect-client`, read-only)
- `minSdk 26` · `compileSdk 35` · `targetSdk 35`

## Build & Install
Requires **JDK 17** and the Android SDK. Set `sdk.dir` in `local.properties` if needed.

```powershell
$env:JAVA_HOME = "D:\Java\jdk-17"
gradle testDebugUnitTest assembleDebug
adb install app\build\outputs\apk\debug\app-debug.apk
```

After installing, open **IronPulse** and tap **Connect Health Connect** on the **Fitbit Air Today** card to grant read-only permissions.
