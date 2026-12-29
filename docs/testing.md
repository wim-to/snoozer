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

Release-script tests (Python standard library only):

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

**Pull requests from a Claude session** (branch `claude/…` in this repository; a pull request from a fork always runs them) skip the tests and lint and only
build, because the session ran them before opening the pull request (`CLAUDE.md`). They run on
every push to `main`, on Dependabot's and on other pull requests. The release workflow doesn't run
them again: it checks that CI passed on the commit it releases.

| Check | Command | Catches |
|---|---|---|
| Release script tests | `python3 -m unittest discover -s scripts/tests` | Version maths, keystore-secret decoding |
| Unit tests | `./gradlew testDebugUnitTest` | Logic bugs in the JVM-testable classes |
| Lint | `./gradlew lintDebug` | API misuse, missing translations, accessibility, hard-coded text |
| Debug build | `./gradlew assembleDebug` | Compile errors; produces `snoozer-<version>-debug.apk` to test on the phone |
| Release build | `./gradlew assembleRelease` | Problems caused by R8 minification and resource shrinking |

Test and lint reports are attached to every run as the `reports` artifact, also when it fails. The release workflow doesn't run them again: it checks that CI passed on that commit of `main`.

## What is covered

| Test | Subject | Why it matters |
|---|---|---|
| `bedtime/BedtimeMonitorTest` | `BedtimeMonitor.adbCommands` | The Settings screen shows these commands; they must name the installed package (`.debug` for test builds) |
| `bedtime/BedtimeParserTest` | `BedtimeParser` + `ProtoReader` on hand-built protobuf dumps | The dump format is internal to Android; these pin the expected layout and the safety rules |
| `data/SnoozeRepositoryTest` | `SnoozeRepository` | A damaged file starts over and can be written again; snoozed keys stay until forgotten; Bedtime only undoes its own snooze and does nothing once Follow Bedtime is off |
| `data/SnoozedKeysTest` | `SnoozedKeys` | A new key is never dropped, however long the list; leftovers go |
| `service/RestoreRunTest` | `RestoreRun` | What could not be restored is kept for later; the rest of a group comes back too; a key is forgotten only once its notification is back or gone |
| `service/ToastBurstTest` | `ToastBurst` | Many notifications at once give one toast; Android refuses a fourth within 20 seconds |
| `service/EmptyHeadersTest` | `EmptyHeaders` | Only a group header that is certainly empty, alone and brought back by Snoozer is removed; an app's only notification stays |
| `service/SnoozeGroupsTest` | `SnoozeGroups` | A call or player is not hidden along with a notification of the same group, and comes back when Android hides it anyway |
| `service/SnoozeFilterTest` | `SnoozeFilter` | Calls, alarms, media and navigation are never snoozed |
| `service/SnoozeRoomTest` | `SnoozeRoom` | Snoozing stops before Android's limit |
| `data/RemoveKeysMigrationTest` | `RemoveKeysMigration` | Data of the removed "Do later" feature (notification texts) is deleted on update, and nothing the app still uses |
| `ui/ScreenTest` | `Screen`, `SettingsPage` | The open screens are saved as text across rotation and process death; a text from an older or newer version must never crash the app |
| `ui/theme/TilePositionTest` | `tilePosition` | Which corners of a tile in a group are rounded |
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
- the listener side of the snooze/restore flow in `SnoozeListenerService` (its restore loop is `RestoreRun`, which is tested);
- the Compose UI. There are no instrumented (`androidTest`) or UI tests.

There is no coverage tool configured.

## Manual checks on the phone

For each pull request (before or after it is merged: merging only waits for green CI), install the debug APK from the CI run and follow the steps in the pull request description. Before a release, also check:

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
