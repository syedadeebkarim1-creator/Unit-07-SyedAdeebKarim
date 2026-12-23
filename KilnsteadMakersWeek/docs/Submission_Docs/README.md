# Kilnstead Makers Week — Assignment 07 (Mobile Apps Development)

- **Learner ID:** `UE-Edu-0001`
- **Technology Stack:** Java 11, XML Layouts, Kotlin DSL, Gradle `9.6.0`, Android Gradle Plugin `9.5.3`
- **SDK Configuration:** `minSdk 23`, `compileSdk 37`, `targetSdk 37`
- **Primary Emulators Verified:**
  - `Medium_Phone_API_37.0` (`emulator-5554`, `1080×2400`, `420` dpi — Portrait & Landscape)
  - `Pixel_Tablet_API_37.0` (`emulator-5556`, `2560×1600`, `320` dpi — Landscape & Portrait)

---

## Repository / Portfolio Projects

| Project | Package / `applicationId` | Purpose |
|---|---|---|
| **`KilnsteadMakersWeek`** *(Main App)* | `com.kilnstead.makersweek` | Offline-first festival companion: 3-table SQLite database (`venues`, `sessions`, `passport_entries`), `RecyclerView` programme/venues, search & filters, bookmarks, personal notes, hashed studio-code Maker Passport verification with cooldown, `.txt` export via SAF (`ACTION_CREATE_DOCUMENT`), secure `FileProvider` sharing, `SharedPreferences`, HTTPS sync skeleton (`REMOTE_PROGRAMME_URL` empty), and local HTML guides via `WebViewAssetLoader`. |
| **`KilnsteadLayoutLab`** *(P1)* | `com.kilnstead.layoutlab` | Demonstrates the same screen built with five genuine root XML layouts: `LinearLayout`, `RelativeLayout`, `TableLayout`, `FrameLayout`, and `ConstraintLayout`. |
| **`KilnsteadLifecycleLogger`** *(P2)* | `com.kilnstead.lifecyclelogger` | Logs all seven Activity lifecycle callbacks (`onCreate`, `onStart`, `onResume`, `onPause`, `onStop`, `onRestart`, `onDestroy`) plus `onSaveInstanceState` to Logcat (`tag:KMW_Lifecycle`) and a scrollable on-screen log while preserving a counter across rotations. |
| **`KilnsteadJsonReader`** *(P3)* | `com.kilnstead.jsonreader` | Parses 24 synthetic sessions across four festival days and venues `V1`–`V4` using built-in `org.json` on a background `ExecutorService`, posting results to the main thread via `Handler` with error/retry handling. |
| **`KilnsteadSplashScreen`** *(P4)* | `com.kilnstead.splashscreen` | Branded 2-second splash screen transitioning cleanly to `MainActivity` without leaving `SplashActivity` in the back stack (lifecycle-safe across rotation). |
| **`KilnsteadTimer`** *(P6)* | `com.kilnstead.timer` | Combines Android `CountDownTimer` (presets, custom min/sec input, validation, one-shot `RingtoneManager.TYPE_NOTIFICATION` completion alert) and `Chronometer` with Start, Pause, Resume, Reset, and rotation-safe state restoration. |

---

## Building & Running Tests

Each project is an independent Android Studio build using Gradle `9.6.0`. From inside any project root:

```powershell
# Build debug APK and run JVM unit tests (offline)
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest --offline

# Run Android Lint (main app; requires Gradle lint artifact cached)
.\gradlew.bat :app:lintDebug

# Run instrumented tests directly on a connected emulator/device
adb -s emulator-5554 install -r app\build\outputs\apk\debug\app-debug.apk
adb -s emulator-5554 install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w <package>.test/androidx.test.runner.AndroidJUnitRunner
```

> **Note:** Do **not** commit `local.properties`, `.gradle/`, `.idea/`, `build/`, API keys, passwords, or cached build artifacts to Git.

---

## Verified Test Summary
- **JVM Unit Tests (verified in XML on disk):** `27 / 27 PASS` (`KilnsteadMakersWeek`: `19`, P1: `1`, P2: `2`, P4: `1`, P6: `4`).
- **Instrumented Tests (`48` `@Test` methods on disk):** Passed via `adb shell am instrument` (including `KilnsteadJsonReader` `3/3` in `7.831s` and `KilnsteadTimer` `4/4` in `24.572s` with `UE-Edu-0001`).
- **Android Lint (`KilnsteadMakersWeek`):** `0` errors, `43` non-blocking warnings, `0` notes.
- **Visual Compatibility:** `32` genuine PNG captures (`10` Phone Portrait, `11` Phone Landscape, `11` Pixel Tablet) in `KilnsteadMakersWeek/docs/Task3_Evidence/`.
- **Lifecycle Logcat Evidence:** `KilnsteadMakersWeek/docs/Task3_Evidence/P2_Lifecycle_Logcat.txt` (`29` lines, `2,505` bytes).

---

## Known Limitations
- `REMOTE_PROGRAMME_URL` is intentionally empty (offline mode active; no fake server endpoint).
- Offline salted SHA-256 studio-code checking is for coursework/demo use only, not tamper-proof server authentication.
- Local HTML Venue & Accessibility guides contain clearly marked sample/test content.
- Lower-API (`minSdk 23`) and physical-device testing remain pending.

