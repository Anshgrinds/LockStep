# LockStep

[![Android CI](https://github.com/Anshgrinds/LockStep/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Anshgrinds/LockStep/actions/workflows/android-ci.yml)
[![Platform: Android](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9335)-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0%20%2B%20Compose%20M3-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**LockStep** is a strict no-snooze Android alarm, sequential routine setter, and escalating reminder application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, and **ML Kit**.

![LockStep Strict No-Snooze Alarm and Routine Architecture](docs/architecture.svg)

---

## Core Features

### 1. Strict No-Snooze Alarm Engine
- **Exact Scheduling:** Uses `AlarmManager.setAlarmClock` / `setExactAndAllowWhileIdle` with `BOOT_COMPLETED` and permission-state rescheduling.
- **Continuous Playback:** Dedicated foreground `AlarmService` (`mediaPlayback`) loops `USAGE_ALARM` audio and continuous vibration until a verified task completion signal is received—**no snooze button**.
- **Mandatory Dismissal Tasks:**
  - **Full-Body Push-Up Tracker:** Uses **CameraX (Front Camera) + ML Kit Pose Detection** to verify full-body horizontal plank alignment (`shoulder → hip → knee/ankle >= 145°`) and elbow bend cycles (`< 100°` down → `> 150°` up).
  - **Math Solver:** Configurable difficulty (`Easy`, `Medium`, `Hard`).
  - **Phrase Typing:** Case-sensitive exact phrase verification.
  - **Shake Counter:** Accelerometer g-force threshold tracking.
  - **QR / Photo Gate:** CameraX + ML Kit Barcode Scanning with a toggleable mock verifier in Settings for emulator testing.
- **Wake Check Follow-Up:** Optional post-dismissal check a few minutes later that re-triggers the alarm if not confirmed within 90 seconds.

### 2. Sequential Routine Runner
- Create, edit, toggle, and reorder multi-step routines (*Morning Activation*, *Deep Study Block*, etc.).
- Live **Active Routine** runner with a 3D orbital progress dial, elapsed/remaining countdown, next-step preview, and optional per-step task gates.

### 3. Escalating Reminders
- Stored locally in **Room** (`Once`, `Daily`, `Weekly`).
- **Standard** vs. **Persistent Nudge** priority that escalates with repeated notifications until confirmed.

### 4. Dark-Mode-First 3D Material 3 UI & Permissions Health
- Deep obsidian/slate surfaces with 3D press-tilt cards, extruded haptic buttons, and a 3D orbital progress ring.
- Dedicated **Settings & Permissions Health** screen checking Exact Alarms, Notifications, Full-Screen Intents, Camera, and Unrestricted Battery Optimization with direct system settings links.

---

## Tech Stack
- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Persistence:** Room (KSP), DataStore Preferences
- **Concurrency:** Kotlin Coroutines & `StateFlow`
- **Vision / Sensors:** CameraX (`1.4.0`), ML Kit Pose Detection (`18.0.0-beta5`), ML Kit Barcode Scanning (`17.3.0`), Android `SensorManager`
- **Min SDK:** 26 (Android 8.0) | **Target / Compile SDK:** 35

---

## Project Structure

```text
app/src/main/java/com/lockstep/app/
├── data/
│   ├── local/          # Room database, type converters, DAOs, entities
│   ├── model/          # Domain enums & task configuration models
│   └── repository/     # Alarm, Routine, Reminder, and Settings repositories
├── engine/
│   ├── alarm/          # ExactAlarmScheduler, AlarmService, AlarmReceiver, NotificationHelper
│   ├── routine/        # RoutineRunnerManager (sequential timer & gate state machine)
│   └── task/           # TaskChallengeEngine (Math, Phrase, Shake, Verifiers)
└── ui/
    ├── components/     # 3D cards, Orbital3DProgressRing, TaskChallengeCard, PushupCameraTracker
    ├── navigation/     # Bottom navigation & route host
    ├── screens/        # Today, Alarms (+ AlarmRingActivity), Routines, Reminders, Settings
    └── theme/          # Obsidian/Amber/Cyan Material 3 theme & typography
```

---

## Build & Run

1. **Open in Android Studio** (Ladybug / AGP `8.7.2`+) or build via CLI with JDK 17 + Android SDK 35:
   ```bash
   ./gradlew assembleDebug
   ```
2. **Install via USB (`adb`):**
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. **First Launch Setup:** Open the **Settings** tab in LockStep and grant **Exact Alarms**, **Notifications**, **Full-Screen Intents**, **Camera**, and **Unrestricted Battery** under **Permissions Health**.
