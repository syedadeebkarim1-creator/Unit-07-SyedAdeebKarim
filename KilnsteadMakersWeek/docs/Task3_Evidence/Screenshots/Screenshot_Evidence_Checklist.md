# Task 3 — Screenshot Evidence Checklist

- **Project:** `KilnsteadMakersWeek` (`com.kilnstead.makersweek`)
- **Learner ID:** `UE-Edu-0001`
- **Target Device:** `Medium_Phone_API_37.0` (`emulator-5554`, `sdk_gphone64_x86_64`, Android `17` / API `37.0`, `1080x2400`, `420 dpi`)
- **Evidence Folder:** `docs/Task3_Evidence/Screenshots/`
- **Updated:** `2026-12-21`
- **Verified Clean Captures:** **6 / 10** required screens (`SS-01`, `SS-02`, `SS-04`, `SS-06`, `SS-08`, `SS-10`). Every file marked `CAPTURED` was visually inspected and confirmed clean with **`Learner ID: UE-Edu-0001`**.

> **Note:** Four automated captures (`SS-03`, `SS-05`, `SS-07`, `SS-09`) suffered an Android 17 emulator `screencap` GPU buffer corruption glitch (visually garbled stripes) and were **deleted** rather than kept as bad evidence. They remain `PENDING` for manual capture via Android Studio's **Take Screenshot** button.

---

## Required Main App Screenshots (`KilnsteadMakersWeek`)

| # | Evidence ID | Screen / Activity | Filename | File Size | Visual Inspection | Status |
|---|---|---|---|---|---|---|
| 1 | `SS-01` | Main / Home (`MainActivity`) | `SS-01_Home.png` | `199,961` B | Clean — 6 nav cards, Maker Passport progress, `Learner ID: UE-Edu-0001` footer. | **`CAPTURED`** |
| 2 | `SS-02` | Programme List (`ProgrammeActivity`) | `SS-02_Programme.png` | `225,118` B | Clean — search/filters, day/category spinners, RecyclerView sessions, `UE-Edu-0001`. | **`CAPTURED`** |
| 3 | `SS-03` | Session Details (`SessionDetailActivity`) | `SS-03_Session_Detail.png` | — | Deleted garbled emulator `screencap` output. Recapture via Android Studio **Take Screenshot**. | `PENDING` |
| 4 | `SS-04` | Venue List (`VenuesActivity`) | `SS-04_Venues.png` | `166,131` B | Clean — 4 venue cards, guide buttons, `Learner ID: UE-Edu-0001` footer. | **`CAPTURED`** |
| 5 | `SS-05` | Venue Details (`VenueDetailActivity`) | `SS-05_Venue_Detail.png` | — | Deleted garbled emulator `screencap` output. Recapture via Android Studio **Take Screenshot**. | `PENDING` |
| 6 | `SS-06` | Maker Passport (`PassportActivity`) | `SS-06_Passport.png` | `158,068` B | Clean — progress, `Save .txt`/`Share .txt`, All/Stamped/Bookmarked filters, note, `UE-Edu-0001`. | **`CAPTURED`** |
| 7 | `SS-07` | Passport Export (SAF `Save .txt`) | `SS-07_Passport_Export.png` | — | Deleted garbled emulator `screencap` output. Manual capture recommended (see `DEF-08`). | `PENDING` |
| 8 | `SS-08` | Settings & Sync (`SettingsSyncActivity`) | `SS-08_Settings_Sync.png` | `159,088` B | Clean — visitor profile, stamp goal, theme selector, Wi-Fi toggle, offline status, `UE-Edu-0001`. | **`CAPTURED`** |
| 9 | `SS-09` | Venue / Accessibility WebView Guide (`GuideWebViewActivity`) | `SS-09_WebView_Guide.png` | — | Deleted garbled emulator `screencap` output. Recapture via Android Studio **Take Screenshot**. | `PENDING` |
| 10 | `SS-10` | About Screen (`AboutActivity`) | `SS-10_About.png` | `200,764` B | Clean — prominent **`Learner ID: UE-Edu-0001`** card, data status, verification note. | **`CAPTURED`** |

---

## Optional Supporting Evidence Screenshots

| # | Evidence ID | Screen / Item | Suggested Filename | Status |
|---|---|---|---|---|
| 11 | `SS-11` | Programme Landscape (`res/layout-land/activity_programme.xml`) | `SS-11_Programme_Landscape.png` | `PENDING` |
| 12 | `SS-12` | P1 – Layout Lab (`KilnsteadLayoutLab`) | `SS-12_P1_Layout_Lab.png` | `PENDING` |
| 13 | `SS-13` | P2 – Lifecycle Logger (`KilnsteadLifecycleLogger`) | `SS-13_P2_Lifecycle_Logger.png` | `PENDING` |
| 14 | `SS-14` | P3 – JSON Reader (`KilnsteadJsonReader`) | `SS-14_P3_Json_Reader.png` | `PENDING` |
| 15 | `SS-15` | P4 – Splash Screen (`KilnsteadSplashScreen`) | `SS-15_P4_Splash_Screen.png` | `PENDING` |
| 16 | `SS-16` | P6 – Timer (`KilnsteadTimer`) | `SS-16_P6_Timer.png` | `PENDING` |

---

## Tip for Capturing the Remaining 4 Screens Cleanly
In **Android Studio**, open the **Running Devices** window, navigate to `SS-03`, `SS-05`, `SS-07`, and `SS-09` inside the app, and click the camera icon (**Take Screenshot**) in the emulator toolbar — this avoids the `adb screencap` GPU buffer glitch on API 37.
