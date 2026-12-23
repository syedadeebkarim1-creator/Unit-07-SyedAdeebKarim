# Task 1 — Screenshot Evidence Checklist (P1 & P2)

- **Learner ID:** `UE-Edu-0001`
- **Emulator Used:** `Medium_Phone_API_37.0` (`emulator-5554`, `1080×2400`, `420` dpi)
- **Evidence Folder:** `docs/Task1_Evidence/Screenshots/`
- **Date Captured:** `2026-12-23`

> **Important Note Found During Visual Inspection:**
> All **4 P2 screenshots** (`T1_07`–`T1_10`) already display **`Learner ID: UE-Edu-0001`**.
> The **6 P1 screenshots** (`T1_01`–`T1_06`) were captured from the previously installed P1 APK, which still displays **`Learner ID: [PENDING]`** (even though `KilnsteadLayoutLab/app/src/main/res/values/strings.xml` already has `UE-Edu-0001`). Rebuild and reinstall `KilnsteadLayoutLab` (`:app:assembleDebug --offline` + `adb install -r`) and recapture `T1_01`–`T1_06` so they show **`UE-Edu-0001`**.

---

## Captured Task 1 Screenshots (10 / 10 Genuine Emulator Captures)

| # | App | Filename | Size | Status | What to Annotate (Callouts / Arrows) |
|---|---|---|---|---|---|
| 1 | **P1 – Layout Lab** | `T1_01_P1_Selector.png` | `94,014` B | Captured *(re-capture after P1 reinstall for `UE-Edu-0001`)* | Label 5 layout buttons + explicit Intent navigation + Learner ID footer. |
| 2 | **P1 – Layout Lab** | `T1_02_P1_LinearLayout.png` | `89,550` B | Captured *(re-capture after P1 reinstall)* | Highlight vertical stacking & weighted Time/Room row (`LinearLayout`). |
| 3 | **P1 – Layout Lab** | `T1_03_P1_RelativeLayout.png` | `87,883` B | Captured *(re-capture after P1 reinstall)* | Highlight sibling/parent relative anchors (`RelativeLayout`). |
| 4 | **P1 – Layout Lab** | `T1_04_P1_TableLayout.png` | `89,384` B | Captured *(re-capture after P1 reinstall)* | Highlight `TableRow` aligned grid & `stretchColumns` (`TableLayout`). |
| 5 | **P1 – Layout Lab** | `T1_05_P1_FrameLayout.png` | `91,196` B | Captured *(re-capture after P1 reinstall)* | Highlight `layout_gravity` centered card & bottom actions (`FrameLayout`). |
| 6 | **P1 – Layout Lab** | `T1_06_P1_ConstraintLayout.png` | `86,912` B | Captured *(re-capture after P1 reinstall)* | Highlight flat constraint chain alignment (`ConstraintLayout`). |
| 7 | **P2 – Lifecycle Logger** | `T1_07_P2_Initial.png` | `123,469` B | **`VERIFIED` (`UE-Edu-0001`)** | Box `counter=0`, `#1 onCreate (savedState=false)` → `#2 onStart` → `#3 onResume`, and `UE-Edu-0001` footer. |
| 8 | **P2 – Lifecycle Logger** | `T1_08_P2_Counter_Incremented.png` | `139,300` B | **`VERIFIED` (`UE-Edu-0001`)** | Highlight `counter=2`, `#4 counter++ (1)`, `#5 counter++ (2)`. |
| 9 | **P2 – Lifecycle Logger** | `T1_09_P2_After_Rotation.png` | `81,518` B | **`VERIFIED` (`UE-Edu-0001`)** | Highlight landscape orientation with `counter=2` preserved & `UE-Edu-0001`. *(Minor note: `Clear Log` clips slightly at bottom in landscape.)* |
| 10 | **P2 – Lifecycle Logger** | `T1_10_P2_Home_Return.png` | `289,314` B | **`VERIFIED` (`UE-Edu-0001`)** | Box `#18 onPause` → `#19 onStop` → `#20 onSaveInstanceState` (no `onDestroy`), then `#21 onRestart` → `#22 onStart` → `#23 onResume`. |

---

## Manual Re-Capture Steps for P1 (If Updating Footer to `UE-Edu-0001`)
1. Emulator to open: **`Medium_Phone_API_37.0`** (`emulator-5554`).
2. Rebuild & install `KilnsteadLayoutLab` (`app/build/outputs/apk/debug/app-debug.apk`).
3. Launch **P1 – Layout Lab**, capture selector (`T1_01`), then tap each of the 5 layout buttons and save `T1_02`–`T1_06` into `docs/Task1_Evidence/Screenshots/`.
4. Annotate each image using PowerPoint, Snipping Tool, or Paint (simple red box + short numbered callout — keep original unedited PNGs backed up if desired).

