# Findings: snoozer

| id | area | title | severity | status | file:line |
| --- | --- | --- | --- | --- | --- |
| S-1 | tasker | Any app can turn snoozing on (hides clearable notifications up to 7 days) | Medium | CONFIRMED | tasker/TaskerFireReceiver.kt:13-38; AndroidManifest.xml receiver (~81) |
| S-2 | tasker | Tasker path skips NotificationAccess.isGranted check | Low | CONFIRMED | tasker/TaskerFireReceiver.kt:28-34 |
| S-3 | modes | Deleted Mode is recreated on every resume while on | Low | SUSPECTED | service/SnoozeMode.kt:61-66; SnoozerApp.kt:80-91 |
| S-4 | storage | addSnoozedKey silently drops keys past 1000 | Low | SUSPECTED | SnoozeRepository.kt (~178-184) |
| S-5 | bedtime | dumpsys stderr not drained | Low | SUSPECTED | bedtime/BedtimeMonitor.kt:70-74 |
| S-6 | tile | Tile and shortcut lack isLocked guard | Low | SUSPECTED | SnoozeTileService.kt:58 |

## S-1 Any app can enable snoozing (Medium, CONFIRMED by code path)
What happens: TaskerFireReceiver is exported with the Locale FIRE_SETTING action, no permission and no sender check. A broadcast from any installed app turns snoozing on; all clearable notifications are hidden until turned off or 7 days pass. The indicator defaults to off (SnoozeRepository indicatorEnabled default false, ~line 69), so the user may not notice and misses messages silently. docs/api.md:55 calls this "fully reversible", which understates silent loss.
Reached: `am broadcast`/any app sends the action with a valid bundle.
Fix: opt-in setting "Allow Tasker", or per-install token in the Locale bundle written by TaskerEditActivity and checked in the receiver.

## S-2
Tasker can set state "on" without notification access (ShortcutActivity.kt:23 and the tile check it). Granting access later snoozes at once. Fix: same isGranted check.

## S-3
applyApi35 adds the AutomaticZenRule whenever none exists; refreshSnoozeCues runs on resume, so a Mode the user deleted returns while snoozing is on. Fix: remember user deletion or only create on explicit enable.

## S-4
Only matters after process death with more than 1000 snoozed notifications. Fix: raise cap or evict oldest.

## S-5
Unread stderr can block the child if it fills the pipe. Fix: redirectErrorStream(true).

## S-6
Benign; mention only.

## Verified sound
- Tasker bundle parsing catches RuntimeException.
- ProtoReader bounds checks.
- Backup rules include only backed_up_settings.
- String parity complete.
- takeSnoozedKeys is atomic; listener restore logic correct.
- Bedtime debounce.
- No alarms or DST logic exists.
- PendingIntents immutable; no secrets in history; workflows fine.
