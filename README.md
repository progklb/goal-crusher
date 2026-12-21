# Goal Crusher

<img src="docs/icon.png" width="96" alt="Goal Crusher icon: a silver mountain with a rose-gold star above it">

A bullet-journal style planner and journal for Android, inspired by JashiiCorrin's journalling systems.
Native Kotlin + Jetpack Compose app, which began as a port of the *My Journal* web prototype (hence the repo name). Everything is stored on the
device (Room database); no account, no internet permission. The only permission it asks for is notifications, when you seal a letter, and it works without it.

| Tab | What it does |
| --- | --- |
| **Today** | Rapid log (• task, ○ event, – note). Tap a task's dot to tick it (×), "→ tomorrow" moves it on (>). Banner to bring earlier unfinished tasks to today. Journal pane with mood, one thing you're grateful for, a daily prompt and free writing (saves as you type). |
| **Week** | Seven day cards (Monday or Sunday start) (tasks done, events, journaled); tap one to open that day. Weekly reset checklist (editable, ticks clear each week) and this week's focus. |
| **Planning** | Cyclic planning in the style of JashiiCorrin: each quarter is three 4-week cycles plus a reset week (13 weeks, 52 a year). Six pages: **Year map** (all cycles with dates, "you are here", week-start and first-cycle settings), **Goals** (every goal, each to finish by a chosen quarter or cycle, grouped by when it's due, with a tick to complete it), **Quarter** (a word for the quarter and its focuses first, each with a why, steps and an outcome per cycle; then a 1–10 life-area check-in, key dates and a seasonal look back), **Cycle** (4-week progress, weekly checkpoints per focus, priorities, end-of-cycle review, copy unfinished to the next cycle), **Reset week** (editable checklist and notes) and **Repeating tasks** (weekly on chosen days, monthly on a date or e.g. the last Friday, or yearly; each shows in the daily log, marked ↻, on the days it's due) |
| **Habits** | Monthly grid; tap a day to tick it. Count per habit for the month. |
| **Lists** | **Side Quests** (opens first): 52 small things to do this year, about one a week, as in JashiiCorrin's "52 Side Quests". Tick them off (the date is noted), sort into categories (seven of seven plus three bonus, as a guide), reorder, tap ideas to add, and at the year's end carry unfinished ones into next year or let them go. The 2027 list starts with Jess's 52, added once, to tweak. **My lists**: named checklists with quick-start ideas. |
| **Year** | **Year at a glance**: twelve mini calendars (rose gold = journaled, soft pink = logged something; tap a day to open it). **Then & Again**: the same prompts answered on 1 January and again on 31 December, side by side; prompts can be edited per year and carry over to the next, with a reminder banner at the turn of the year. **Letter to future me**: write, then seal it; it shows only as an envelope with a countdown until its opening day (31 December next year by default), when a notification says it's ready. |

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

Debug builds can pretend it's another day, to test sealed letters and year ends (until the app restarts):

```bash
adb -s emulator-5560 shell am start -S -n app.myjournal2/.MainActivity --es today 2027-12-31
```

The app id is still `app.myjournal2` (from before it was called Goal Crusher): keeping it means the renamed app
updates in place with all its data. It also installs beside the first My Journal app (`app.myjournal`) without
touching that one's data.

## Code map

- `data/` – Room entities, DAO, database (versions 2 to 4 add planning, Then & Again, letters, side quests, goal dates and repeating tasks with automatic migrations, so existing data is kept), date helpers, the cycle calendar (`Cycles.kt`), fixed text, repeating-task rules (`Repeats.kt`, tested in `app/src/test`; run `./gradlew testDebugUnitTest`).
- `LetterReminder.kt` – the opening-day notification (WorkManager, so it survives reboots).
- `JournalViewModel.kt` – one snapshot of all data plus the current day/month/year and which Planning page and cycle is open.
- Icon: "Summit star", adaptive vector layers in `res/drawable/ic_launcher_*.xml` (with a monochrome layer for themed icons).
- `ui/` – theme (dot-grid paper, Lunar Silver palette of moonstone grey, silver and rose gold, Caveat and Nunito), celestial touches in `Celestial.kt`, shared components and one file per tab.

Fonts: Caveat and Nunito, SIL Open Font License (see `licenses/`), bundled as static weights.

## Releases

Every push to `main` runs [`.github/workflows/release.yml`](.github/workflows/release.yml) on GitHub:
it builds the debug APK and publishes a pre-release named like `v1.1.1-build.12` (the version from
`app/build.gradle.kts` plus the run number). The APK is attached as `GoalCrusher-<version>-debug.apk`, and the notes
come from [`scripts/release-notes.sh`](scripts/release-notes.sh): the commits since the last release, the screenshots
from `docs/screenshots`, and how to install. [`RELEASE_NOTES.md`](RELEASE_NOTES.md) is the same script's output for
the latest local version, so you can see what the notes look like.

To release a new version: set `versionCode` and `versionName` in `app/build.gradle.kts`, add a section to
[`CHANGELOG.md`](CHANGELOG.md), commit, then tag that commit and push both together. The release then uses the tag's
name and the changelog's words, instead of a `-build` pre-release:

```bash
git tag -a v1.1.1 -m "Goal Crusher 1.1.1"
git push origin main --follow-tags
```

To make a local debug APK:

```bash
./gradlew assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk dist/GoalCrusher-1.1.1-debug.apk
```

### Let release builds update the app on your devices (optional, once)

Android only installs an update over an app signed with the same key. The GitHub builder makes a new key every time,
so out of the box each release APK would have to be installed fresh (losing the app's data). To sign release builds
with the same debug key as the builds made on this Mac:

1. On the Mac, copy the key to the clipboard: `base64 -i ~/.android/debug.keystore | pbcopy`
2. On GitHub, open the repository's **Settings → Secrets and variables → Actions → New repository secret**.
3. Name it `DEBUG_KEYSTORE_BASE64`, paste, and save.

It's Android's standard debug key, not a release key. Keep the repository's secrets private all the same.
