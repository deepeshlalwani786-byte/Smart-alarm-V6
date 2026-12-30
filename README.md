# SmartAlarm Android App (v6.0 — Built on Authentic v5.0 Galarm Blue)

Complete offline Android alarm, calendar, events, hydration reminder, countdown timer/stopwatch, and tasks app built with **Kotlin, Jetpack Compose (Material 3), Room (v3 schema preserved for seamless upgrade over v5.0), and AlarmManager**.

## What's Preserved from v5.0
- Exact **Galarm Blue** default palette (`#0084E8` primary, `#EEF3F8` canvas, `#FFFFFF` cards) and original **adaptive launcher icon** (`@mipmap/ic_launcher` & `@mipmap/ic_launcher_round`).
- All **12 RecurrenceType presets** including **All Days (Excl. 2nd/4th Sat & Sun)** (`BANKING_DAYS`), Alternate Day, Weekly, Every Sunday, Every Weekend, Monthly, Bi-Monthly, Quarterly, Yearly, and Multiple Specific Dates.
- Voice Alarm Parser (mic input), Inbuilt & custom ringtones, TTS title announcement, Quick & custom snooze presets (`5m` to `1 week`), Water Reminders, Timer/Stopwatch, Checklist, Missed Alarms Log, and Next 5 Alarms Carousel.

## What's New in v6.0
- **Split Half-Page Ringing Screen + Lock-Screen Operation:** Top half displays the pulsing bell ringing animation, tabular clock, category, and multi-line title; bottom half displays the uploaded alarm photo (if attached) with the frosted Snooze/Dismiss control dock operating directly over the lock screen.
- **Auto-Select Category:** Creating an alarm from inside a category view or Events category card automatically selects that category instead of defaulting to Personal.
- **Compact Multi-Line Alarm Cards:** Tighter spacing with full 2–3 line wrapping alarm titles (e.g. "Dr appointment for Mom").
- **Events View Tab:** Separate page grouping alarms into individual category cards (Personal, Work, Family, Anniversary, and custom categories) with visibility toggles and `+ Add` buttons.
- **Calendar Week View:** `Month | Week` segmented toggle showing the 7-day strip and day-grouped schedule for the entire week.
- **Settings Screen:**
  - Auto-enable toggle for newly created non-repeating (`ONCE`) alarms
  - Dark Mode (`Light | Dark | System`) — defaults to Light Galarm Blue
  - 6 Theme Palettes (`Galarm Blue`, `Ocean Indigo`, `Emerald Teal`, `Royal Violet`, `Sunset Amber`, `Rose Coral`)
  - Global Haptics feedback toggle wired across UI controls
  - Per-category default Volume sliders (also editable per alarm in Create/Edit Alarm)
  - JSON **Export & Import** backup (Merge or Replace) covering alarms, categories, volumes, tasks, water logs, missed alarms, and settings

## Build the APK via GitHub Actions
1. Extract `SmartAlarm-v6.0-Android-Project.zip` and upload all files inside (at repo root, including `.github/workflows/build-apk.yml`) to your GitHub repository (`main` branch).
2. If GitHub's web uploader skips the hidden `.github` folder, click **Add file → Create new file**, name it `.github/workflows/build-apk.yml`, paste the workflow YAML, and commit.
3. Open the **Actions** tab and run **Build SmartAlarm APK** (~3–5 minutes).
4. Download **SmartAlarm-debug-apk** under **Artifacts**, unzip it, and install `app-debug.apk`.
