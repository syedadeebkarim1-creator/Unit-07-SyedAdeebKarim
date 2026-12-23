# Asset & Third-Party Library Log

- **Project Suite:** Kilnstead Makers Week (`KilnsteadMakersWeek`, P1, P2, P3, P4, P6)
- **Learner ID:** `UE-Edu-0001`
- **Last Updated:** `2026-12-23`

> Items marked **`[REVIEW]`** should be confirmed personally before final submission.

---

## 1. Third-Party Libraries & Dependencies (`KilnsteadMakersWeek/gradle/libs.versions.toml`)

| Library | Version | Purpose | Licence | Source |
|---|---|---|---|---|
| `androidx.appcompat:appcompat` | `1.6.1` | Backwards-compatible ActionBar/Activity support | Apache License 2.0 | Google Maven / AndroidX |
| `com.google.android.material:material` | `1.10.0` | Material 3 theme, cards, buttons, chips, Snackbar | Apache License 2.0 | Google Maven / Material Components |
| `androidx.activity:activity` | `1.13.0` | `EdgeToEdge`, `ActivityResultLauncher`, back dispatcher | Apache License 2.0 | Google Maven / AndroidX |
| `androidx.constraintlayout:constraintlayout` | `2.1.4` | Flexible XML layout positioning | Apache License 2.0 | Google Maven / AndroidX |
| `androidx.recyclerview:recyclerview` | `1.1.0` | Efficient scrolling programme & venue lists (main app) | Apache License 2.0 | Google Maven / AndroidX |
| `androidx.webkit:webkit` | `1.12.1` | `WebViewAssetLoader` & darkened WebView support (main app) | Apache License 2.0 | Google Maven / AndroidX |
| `junit:junit` | `4.13.2` | JVM unit testing framework | Eclipse Public License 1.0 | Maven Central |
| `androidx.test.ext:junit` | `1.1.5` | AndroidX instrumented JUnit4 runner | Apache License 2.0 | Google Maven / AndroidX |
| `androidx.test.espresso:espresso-core` | `3.5.1` | Android UI testing library | Apache License 2.0 | Google Maven / AndroidX |
| `org.json` | Built into Android SDK | JSON parsing (zero external JSON library added) | Android SDK / JSON | Android Runtime |

---

## 2. Vector Drawables & Icons (`KilnsteadMakersWeek/app/src/main/res/drawable*/`)

| Asset File | Type | Source / Origin | Licence | Status |
|---|---|---|---|---|
| `ic_launcher_background.xml`, `ic_launcher_foreground.xml` | Vector XML | Android Studio project template | Android Studio generated | `[REVIEW]` |
| `bg_badge_rounded.xml` | Shape XML | Custom-authored project drawable | Original coursework | Verified |
| `ic_arrow_back.xml` | Vector XML | Material icon style / project asset | Apache-2.0 (if Material) | `[REVIEW]` |
| `ic_bookmark_filled.xml`, `ic_bookmark_outline.xml` | Vector XML | Material icon style / project asset | Apache-2.0 (if Material) | `[REVIEW]` |
| `ic_calendar.xml`, `ic_info.xml`, `ic_location.xml`, `ic_share.xml`, `ic_sync.xml`, `ic_verified.xml` | Vector XML | Material icon style / project asset | Apache-2.0 (if Material) | `[REVIEW]` |

*(Practice apps P1, P2, P3, P4, P6 use Android Studio template launcher icons and simple XML shape/vector drawables created for the project — `[REVIEW]` any custom P4 emblem origin before submission.)*

---

## 3. Local Data, HTML, CSS & Fonts

| Asset Path | Type | Description | Licence / Origin |
|---|---|---|---|
| `app/src/main/assets/programme_seed.json` | JSON | Clearly labelled sample/test seed programme data (`sample-seed-1.0`) | Original synthetic coursework data |
| `app/src/main/assets/guides/venue_guide.html` | HTML | Local sample venue guide served via `WebViewAssetLoader` | Original synthetic coursework content |
| `app/src/main/assets/guides/accessibility_guide.html` | HTML | Local sample accessibility guide served via `WebViewAssetLoader` | Original synthetic coursework content |
| `app/src/main/assets/guides/guide_styles.css` | CSS | Responsive light/dark stylesheet (`max-width: 72ch`) | Original coursework stylesheet |
| `KilnsteadJsonReader/app/src/main/assets/programme_update.json` | JSON | Synthetic 24-session JSON across 4 days and venues `V1`–`V4` | Original synthetic coursework data |
| Typography / Fonts | System Fonts | Default Android `sans-serif`, `serif`, and `monospace` | Bundled with Android OS (no custom font files included) |
| Task 3 Screenshots (`docs/Task3_Evidence/**/*.png`) | PNG (`32` files) | Genuine emulator captures from `Medium_Phone_API_37.0` and `Pixel_Tablet_API_37.0` | Original testing evidence |
| `docs/Task3_Evidence/P2_Lifecycle_Logcat.txt` | Text Log | Genuine `adb logcat` capture (`tag:KMW_Lifecycle`) | Original testing evidence |

