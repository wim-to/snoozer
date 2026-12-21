# Findings: Snoozer, 2026-12-21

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
