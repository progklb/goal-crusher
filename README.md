# My Journal 2

A bullet-journal style planner and journal for Android, inspired by JashiiCorrin's journalling systems.
Native Kotlin + Jetpack Compose port of the *My Journal* web prototype. Everything is stored on the
device (Room database); no account, no internet permission.

| Tab | What it does |
| --- | --- |
| **Today** | Rapid log (• task, ○ event, – note). Tap a task's dot to tick it (×), "→ tomorrow" moves it on (>). Banner to bring earlier unfinished tasks to today. Journal pane with mood, one thing you're grateful for, a daily prompt and free writing (saves as you type). |
| **Week** | Mon–Sun cards (tasks done, events, journaled); tap one to open that day. Weekly reset checklist (editable, ticks clear each week) and this week's focus. |
| **Goals** | Goals per quarter with a reason, action steps and a progress bar. |
| **Habits** | Monthly grid; tap a day to tick it. Count per habit for the month. |
| **Lists** | Named checklists, with quick-start ideas (Books to read, Gift ideas…). |
| **Year** | Twelve mini calendars: rose gold = journaled, soft pink = logged something. Tap a day to open it. |

Tablets get the tabs across a starry top bar and two-pane layouts; phones get a bottom bar. Light and dark themes follow
the system setting.

![Today on a tablet](docs/screenshots/tablet-today.png)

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

- `data/` – Room entities, DAO, database, date helpers, fixed text (prompts, moods, reset steps).
- `JournalViewModel.kt` – one snapshot of all data plus the current day/quarter/month/year.
- `ui/` – theme (dot-grid paper, Lunar Silver palette of moonstone grey, silver and rose gold, Caveat and Nunito), celestial touches in `Celestial.kt`, shared components and one file per tab.

Fonts: Caveat and Nunito, SIL Open Font License (see `licenses/`), bundled as static weights.
