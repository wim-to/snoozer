# Findings: Snoozer, 2026-12-23 (third full audit)

Four reviewers read the code without the earlier findings; every claim about Android was then
checked in Android's source (releases 8, 9, 10, 11, 14 and 16).

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-16 | data | Unsnoozing after a phone restart forgot the notifications; Android then hid the next notification of the same conversation for up to 7 days while Snoozer was off | High | CONFIRMED in Android's source (`SnoozeHelper`), tests for the plan | FIXED, to be tried on a phone | `RestoreRun.plan`, `SnoozeListenerService`, `SnoozeRepository` |
| S-17 | bug | On Android 8, 9 and 10 unsnoozing brings nothing back: Android cannot re-snooze a snoozed notification there | High | CONFIRMED in Android's source (`NotificationManagerService` 8 to 10) | OPEN: proposal in `report.md` | `SnoozeListenerService` |
| S-18 | bug | An unexpected error from Android while snoozing or restoring stopped the switch from working until the listener reconnected | Medium | SUSPECTED, code path | FIXED | `SnoozeListenerService` |
| S-22 | visual | The adb commands wrapped in the middle of words | Medium | CONFIRMED, screenshot | FIXED, redrawn | `SettingsScreen` |
| S-23 | docs | The user guide and architecture promised a restore after a reboot; the Tasker error table was wrong; the privacy policy left out what a key and the Bedtime report hold | Medium | CONFIRMED | FIXED | `docs/`, `PRIVACY.md` |
| S-24 | CI | A pull request from a fork skipped tests and lint when its branch was named `claude/…` | Medium | CONFIRMED | FIXED | `ci.yml` |
| S-19 | bug | The warning, the persistent notification and the mode were not refreshed when the listener connected or disconnected | Low | CONFIRMED, code path | FIXED | `SnoozeListenerService` |
| S-20 | bug | A reconnect did not read Bedtime again | Low | CONFIRMED, code path | FIXED | `SnoozeListenerService` |
| S-21 | security | Badly packed launch extras from another app crashed the start | Low | CONFIRMED, code path | FIXED | `MainActivity` |
| S-25 | CI | Actions pinned by tag, not by commit; no waiting period for Dependabot; signing secrets not in a GitHub Environment; a release run with `none` builds a signed APK from any branch | Low | CONFIRMED (zizmor) | OPEN | workflows |
| S-26 | data | Android's nightly backup probably never runs while the listener is connected | Low | SUSPECTED | OPEN | manifest |
| S-27 | visual | German at 200% text breaks long words without a hyphen; on a tablet the title does not line up with the content; two filled buttons on the access guide; the shortcut picture is taller than a phone on its side | Low | CONFIRMED, screenshots | OPEN | several |
| S-28 | code | `ChoiceSetting` is never used; some work at start runs on the main thread; a restored setting of the wrong type is not handled | Low | CONFIRMED | OPEN | several |

## Earlier audits (checked again, unchanged)

S-1 to S-6 come from the audit of 2026-12-04 and were checked again.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-7 | data | Restoring emptied the list first; losing access halfway left the rest hidden for up to 7 days | High | CONFIRMED, code path | FIXED | `SnoozeListenerService.restoreSnoozed`, `RestoreRun` |
| S-8 | data | A damaged settings file made every later change fail | Medium | CONFIRMED, test | FIXED | `SnoozeRepository` |
| S-9 | data | Any "off" reading deleted the user's mode with its set-up | Medium | CONFIRMED, code path | FIXED | `SnoozeMode` |
| S-10 | bug | Two updates at once could create the mode twice | Low | SUSPECTED | FIXED | `SnoozeMode` (synchronized) |
| S-11 | visual | Large text: page titles cut off, "Syst-em" broken, mode name field unreadable, toggle label over the edge | Medium | CONFIRMED, screenshot | FIXED | `TopBars`, `ConnectedChoice`, `SettingsScreen`, `SnoozeToggle` |
| S-12 | visual | Phone on its side: the status text was off the screen | Medium | CONFIRMED, screenshot | FIXED | `HomeScreen` |
| S-15 | visual | Dark mode: the text under the toggle had 3.8:1 contrast on the glow | Medium | CONFIRMED, measured | FIXED | `HomeScreen` |
| S-13 | performance | Snoozing many notifications wrote the file once per notification | Low | CONFIRMED | FIXED | `SnoozeListenerService` |
| S-14 | docs | Links to the old GitHub address, old setting names | Low | CONFIRMED | FIXED | README, PRIVACY, docs |
| S-1 | security | Any app can turn snoozing on through the Tasker action | Medium | CONFIRMED | WON'T FIX: inherent to the plug-in protocol, documented in `docs/api.md` | `TaskerFireReceiver` |
| S-2 | bug | Tasker could store "on" without notification access | Low | CONFIRMED, test | FIXED | `TaskerContract.possible` |
| S-3 | bug | A mode deleted in Android's settings returns while the switch is on | Low | CONFIRMED | WON'T FIX: the switch says on | `SnoozeMode` |
| S-4 | data | The 1001st snoozed notification was not remembered | Low | CONFIRMED, test | FIXED | `SnoozedKeys` |
| S-5 | bug | `dumpsys` could stall on its error output | Low | SUSPECTED | FIXED | `BedtimeMonitor` |
| S-6 | security | The tile works on the lock screen | Low | CONFIRMED | WON'T FIX: harmless, and handy | `SnoozeTileService` |
