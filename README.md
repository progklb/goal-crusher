# My Journal 2

A bullet-journal style planner and journal for Android, inspired by JashiiCorrin's journalling systems.
Native Kotlin + Jetpack Compose port of the *My Journal* web prototype. Everything is stored on the
device (Room database); no account, no internet permission.

| Tab | What it does |
| --- | --- |
| **Today** | Rapid log (• task, ○ event, – note). Tap a task's dot to tick it (×), "→ tomorrow" moves it on (>). Banner to bring earlier unfinished tasks to today. Journal pane with mood, one thing you're grateful for, a daily prompt and free writing (saves as you type). |
| **Week** | Seven day cards (Monday or Sunday start) (tasks done, events, journaled); tap one to open that day. Weekly reset checklist (editable, ticks clear each week) and this week's focus. |
| **Planning** | Cyclic planning in the style of JashiiCorrin: each quarter is three 4-week cycles plus a reset week (13 weeks, 52 a year). Four pages: **Year map** (all cycles with dates, "you are here", week-start and first-cycle settings), **Quarter** (seasonal look back, a word for the quarter, 1–10 life-area check-in, key dates, 2–3 focuses with a why, steps and an outcome per cycle), **Cycle** (4-week progress, weekly checkpoints per focus, priorities, end-of-cycle review, copy unfinished to the next cycle) and **Reset week** (editable checklist and notes). |
| **Habits** | Monthly grid; tap a day to tick it. Count per habit for the month. |
| **Lists** | Named checklists, with quick-start ideas (Books to read, Gift ideas…). |
| **Year** | Twelve mini calendars: rose gold = journaled, soft pink = logged something. Tap a day to open it. |

Today and Week show where you are in the cycle calendar, e.g. "Q4 · Cycle 3 · Week 3".

Tablets get the tabs across a starry top bar and two-pane layouts; phones get a bottom bar. Light and dark themes follow
the system setting.

![Today on a tablet](docs/screenshots/tablet-today.png)

![Planning year map on a tablet](docs/screenshots/tablet-plan-year.png)

More in [docs/screenshots](docs/screenshots) (tablet 2560×1600, phone 1080×2340, dark mode). The entries in
the screenshots were typed in by hand for testing; the app starts empty.

## Build and run

Needs JDK 17 and the Android SDK (platform 35). On this Mac:

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
./gradlew assembleDebug
adb -s emulator-5560 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5560 shell am start -n app.myjournal2/.MainActivity
```

The app id is `app.myjournal2`, so it installs beside the first My Journal app (`app.myjournal`) without
touching its data.

## Code map

- `data/` – Room entities, DAO, database (version 2 adds quarter and cycle plans with an automatic migration, so existing entries and goals are kept), date helpers, the cycle calendar (`Cycles.kt`), fixed text.
- `JournalViewModel.kt` – one snapshot of all data plus the current day/month/year and which Planning page and cycle is open.
- `ui/` – theme (dot-grid paper, Lunar Silver palette of moonstone grey, silver and rose gold, Caveat and Nunito), celestial touches in `Celestial.kt`, shared components and one file per tab.

Fonts: Caveat and Nunito, SIL Open Font License (see `licenses/`), bundled as static weights.
