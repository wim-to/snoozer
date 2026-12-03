# Testing

## Running the tests

JVM unit tests only, with no device or emulator needed:

```bash
./gradlew testDebugUnitTest
```

```bat
build.bat test        :: Windows
build.bat all         :: debug build + unit tests + lint
```

Reports: `app/build/reports/tests/testDebugUnitTest/index.html`.

Android lint (errors fail the build; no baseline, no disabled checks):

```bash
./gradlew lintDebug   # report: app/build/reports/lint-results-debug.html
```

Script tests (release scripts and the emulator tests' screen reader; Python standard library only):

```bash
python3 -m unittest discover -s scripts/tests
```

Everything CI runs, in one go:

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
python3 -m unittest discover -s scripts/tests
```

## What CI runs

`.github/workflows/ci.yml`, on every pull request and push to `main`:

| Check | Command | Catches |
|---|---|---|
| Script tests | `python3 -m unittest discover -s scripts/tests` | Version maths, keystore-secret decoding, the emulator tests' screen reader |
| Unit tests | `./gradlew testDebugUnitTest` | Logic bugs in the JVM-testable classes |
| Lint | `./gradlew lintDebug` | API misuse, missing translations, accessibility, hard-coded text |
| Debug build | `./gradlew assembleDebug` | Compile errors; produces `snoozer-<version>-debug.apk` to test on the phone |
| Release build | `./gradlew assembleRelease` | Problems caused by R8 minification and resource shrinking |

Test and lint reports are attached to every run as the `reports` artifact, also when it fails. The release workflow runs the unit tests and lint again before it builds a signed APK.

## What is covered

| Test | Subject | Why it matters |
|---|---|---|
| `bedtime/BedtimeMonitorTest` | `BedtimeMonitor.adbCommands` | The Settings screen shows these commands; they must name the installed package (`.debug` for test builds) |
| `bedtime/BedtimeParserTest` | `BedtimeParser` + `ProtoReader` on hand-built protobuf dumps | The dump format is internal to Android; these pin the expected layout and the safety rules |
| `data/RemoveKeysMigrationTest` | `RemoveKeysMigration` | Data of the removed "Do later" feature (notification texts) is deleted on update, and nothing the app still uses |
| `tasker/TaskerContractTest` | `TaskerContract.Command` ids | Ids live inside users' Tasker tasks; renaming one would silently break them |

`BedtimeParserTest` cases:

- Bedtime among active zen rules → `true`
- Only other active rules (e.g. Snoozer's own mode) → `false`
- No active rules, while Wellbeing's notification (a different top-level field) mentions `winddown` → `false`, so no false positive from the notification
- Dump without a zen section → `null` (unreadable)
- Plain text or garbage bytes → `null`

The tests build dumps with a small varint/length-delimited encoder inside the test file, so no protobuf dependency is needed.

`TaskerContractTest` checks that every command round-trips through its id, that the ids are exactly `snooze`, `unsnooze` and `toggle`, and that unknown, empty, null and wrong-case ids are rejected.

## Strategy

Logic that can run on the JVM is kept free of Android types and unit-tested:
- binary parsing;
- the plug-in contract.

Everything that depends on system services is verified manually on a device, because it can't be meaningfully faked: the notification listener, zen rules, tiles, and `dumpsys` permissions. The manual check is in [installation.md](installation.md#verify-it-works).

Not covered by automated tests:
- `SnoozeRepository` (DataStore transactions, including the Bedtime ownership rules in `onBedtimeReading`);
- the snooze/restore flow in `SnoozeListenerService`;
- the Compose UI. There are no instrumented (`androidTest`) or UI tests; the emulator tests below walk through the screens instead.

There is no coverage tool configured.

## Emulator tests

Unit tests run on the JVM; some bugs only show on a real phone or emulator (a screen that loses its
state when the phone turns, a notification that doesn't come back). For those,
`.github/workflows/emulator.yml` ("Emulator tests") starts an Android 14 emulator (Pixel 6). It runs
**only when started**: Actions → Emulator tests → Run workflow on a branch, or a Claude Code session
starts it when a change needs a device (see `CLAUDE.md`). A run takes 10 to 15 minutes. It installs the debug APK and
runs `scripts/emulator-flows.sh`, which taps through the app with `adb` and checks what is on screen with
`uiautomator` (`scripts/emulator_ui.py`, tested in `scripts/tests/`). It checks:

- a fresh install without notification access: the start screen, the access guide, turning the phone;
- Settings: a switch, the Follow Bedtime status and its one-time setup steps folding away, the
  Quick Settings tile and Tasker guides opening, Light, Dark and System theme;
- with notification access (the script grants it with `cmd notification allow_listener`, the
  same setting a person turns on in the system settings): a real notification is posted, Snooze takes it
  out of the notification shade, the optional "Snoozing notifications" notification appears, the state
  survives turning the phone, and Unsnooze brings the notification back;
- dark mode, the largest font size (the toggle and Settings still work) and Dutch as the app's language;
- no crash or freeze in the log, and the app still runs at the end.

Every step keeps a screenshot (and what uiautomator saw), and the Settings and snooze flows a video.
Results: the job summary, the `emulator-results` artifact, and the branch `emulator-results/<branch>`
(README.md with every check, `shots/`, `video/`, `logcat.txt`), which can be read on GitHub without
downloading anything. These branches are overwritten on every run; delete old ones whenever you like.

**Not covered:** the Quick Settings tile and the launcher shortcut (they live in the system's own
screens), the Tasker plug-in (needs Tasker), the Android 15 mode (the emulator runs Android 14, so
Settings shows "Requires Android 15 or newer"), Follow Bedtime itself (needs the adb permissions and
a Pixel's Bedtime) and the system's notification-access screen. Possible later steps if a bug turns
up there; no app code was changed to reach them.

To add a check, put it under "App flows" in `scripts/emulator-flows.sh`. The helpers above it
(`check_tap`, `check_text`, `pref` for a DataStore value, `rotate`, `rec_start`/`rec_stop`) work for
every app; the flows add `check_gone`, `scroll_to`, `check_scroll_tap` and `check_shade` (is a
notification in the shade). Add a flow for every fix a person can see.

To run them yourself, start an emulator (Android Studio → Device Manager), then from the
repository root:

```sh
./gradlew assembleDebug
bash scripts/emulator-flows.sh
```

The emulator on GitHub's runners is slow and sometimes stalls. When a check fails, look at its
screenshot first: a screen that was still loading is a timing problem in the script (give
`check_text` more seconds), not a bug in the app.

## Manual checks on the phone

For each pull request (before or after it is merged: merging only waits for green CI), install the debug APK from the CI run and follow the steps in the pull request description. Before a release, also check (the emulator tests' screenshots already show dark mode, Dutch and the largest text on an emulator; these checks are about how it looks on your own phone):

- [ ] Snooze and Unsnooze from the app, the Quick Settings tile and the launcher shortcut.
- [ ] Dark mode on and off: text stays readable.
- [ ] Language: Settings › System › Languages › App languages › Snoozer › Nederlands. All text is translated.
- [ ] Largest font size: nothing is cut off.
- [ ] After a release: install the release APK over the previous one. It updates and keeps the settings and notification access.

## Reading a crash from a release build

Release builds are minified, so stack traces show short names. Download `snoozer-<version>-mapping.txt` from the matching GitHub Release and decode the trace with R8's `retrace` (Android SDK `cmdline-tools/latest/bin/retrace`):

```bash
retrace snoozer-<version>-mapping.txt stacktrace.txt
```
