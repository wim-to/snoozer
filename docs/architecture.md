# Architecture

## General design

Snoozer is a single-module Android app (`:app`) with no network, no database and no background service of its own. It is built around one idea: **every control writes a single boolean, and one component reacts to it.**

```
 App button ─┐
 QS tile ────┤
 Shortcut ───┤                 ┌─────────────────────┐       ┌──────────────────────────┐
 Tasker ─────┼──► write ──────►│  SnoozeRepository   │──────►│  SnoozeListenerService   │
 Unsnooze ───┤  snooze_enabled │  (DataStore prefs)  │ Flow  │  snooze / restore        │
 Bedtime ────┘                 └─────────┬───────────┘       └──────────────────────────┘
                                         │ Flow
                                         ▼
                               ┌─────────────────────┐
                               │     SnoozerApp      │──► tile refresh, listener rebind,
                               │  (app-wide scope)   │    persistent notification, mode
                               └─────────────────────┘
```

No component calls another to "snooze now". They change state, and the listener converges on it. That makes the order of events irrelevant and lets the tile, shortcut and Tasker work while the UI is not running.

## Components

| Component | File | Responsibility |
|---|---|---|
| `SnoozerApp` | `SnoozerApp.kt` | Owns the process-wide `appScope` and the lazily created repository. Observes the switch and settings to refresh the tile, rebind the listener, and show/hide the persistent notification and the mode. |
| `SnoozeRepository` | `data/SnoozeRepository.kt` | Single source of truth in a Preferences DataStore named `snoozer`. Exposes each setting as an eagerly started `StateFlow` and performs atomic edits (toggle, Bedtime transitions, snoozed-key bookkeeping). |
| `SnoozeListenerService` | `service/SnoozeListenerService.kt` | The `NotificationListenerService`. Snoozes active and incoming notifications while the switch is on, restores them when it turns off, reposts the indicator if swiped away, and runs the Follow Bedtime watch. |
| `SnoozeIndicator` / `UnsnoozeReceiver` | `service/SnoozeIndicator.kt` | Optional silent, ongoing "Snoozing notifications" notification with an **Unsnooze** action (a plain notification, not a foreground service). |
| `SnoozeMode` | `service/SnoozeMode.kt` | Optional Android 15+ `AutomaticZenRule` that is activated while snoozing, so users can attach system mode effects (dim wallpaper, dark theme). |
| `SnoozeToaster` | `service/SnoozeToaster.kt` | Optional "Notification from *app* snoozed" toasts, collected for half a second into one toast. |
| `NotificationAccess` | `service/NotificationAccess.kt` | Checks the notification-listener grant and deep-links to the most specific settings screen available. |
| `BedtimeMonitor` / `BedtimeParser` / `ProtoReader` | `bedtime/` | Experimental: runs `dumpsys notification --proto` and checks whether Pixel's Bedtime ("winddown") rule is among the active zen rules. |
| `SnoozeTileService` | `tile/` | Toggleable Quick Settings tile; opens the access guide when access is missing. |
| `ShortcutActivity` | `shortcut/` | Invisible trampoline behind the launcher shortcut: toggles and shows a toast. |
| `TaskerEditActivity` / `TaskerFireReceiver` / `TaskerContract` | `tasker/` | Locale plug-in: configure and execute Snooze, Unsnooze or Toggle. |
| `MainActivity` + `SnoozerNavigation` | `ui/` | Compose UI with a small back stack of `Screen`s: a `Destination` (`Home`, `AccessGuide`, `Settings`) or one `SettingsPage` of Settings. The stack is saved as text, so it survives rotation and process death. |

## System flow

### Snoozing

1. A control writes `snooze_enabled = true` through `SnoozeRepository` (`setSnoozeEnabled` or `toggleSnooze`, which also clears the Bedtime ownership flag).
2. `SnoozerApp` sees the change, asks the system to refresh the tile (`TileService.requestListeningState`) and calls `NotificationListenerService.requestRebind` in case the listener was dropped.
3. `SnoozeListenerService` collects the new value and snoozes every entry in `activeNotifications`.
4. Each later `onNotificationPosted` is snoozed too. `SnoozeFilter` decides which are skipped: Snoozer's own, ones that are not clearable, calls, alarms, navigation and media players (also while they can be swiped away, such as a paused player), and the group summaries Android makes itself. An app's own group summary is skipped while its group holds one of those, because snoozing a summary hides the whole group. `SnoozeRoom` stops snoozing at 400 held notifications: at 500 Android refuses every snooze without saying so, also the 1-second one that brings a notification back. After a phone restart newer Android versions also count the snoozes they remember from before, which no app can see; Snoozer counts the keys of the current snooze for them while snoozing has been on for less than a snooze lasts (7 days). Android also hides more than it is asked to, so `SnoozeGroups` guards what must stay visible: of a group whose summary is a call or player, the last visible notification is left alone, because Android would hide the summary with it (it doesn't count the ones it already hides). Up to Android 13 a call that joins a group with a snoozed summary is hidden along; no listener hears of it. Snoozer looks for such calls 2 seconds after it snoozed something of a group and when the screen turns on, and brings them back together with that summary, at most once a minute per group.
5. Each snooze lasts 7 days. If the notification resurfaces while snoozing is still on, it is simply snoozed again.
6. The notification's key is persisted (`snoozed_keys`, above 1000 the ones Android no longer holds are dropped, see `SnoozedKeys`) on `appScope`, in order, so the write finishes even if the listener disconnects. Keys whose write failed (full storage) go along with the next write.

### Restoring

Android has no public "unsnooze" call. When the switch turns off, the listener:

1. Reads all persisted keys (plus its in-memory set).
2. Drops keys whose notification is visible again (re-snoozing those would hide and re-alert them). The exception is a key snoozed in the last 3 seconds: Android carries a snooze out from a queue, so that one can still look visible and disappear a moment later.
3. Re-snoozes the ones Android holds for 1 second, so the system reposts them almost immediately. Android hides the other notifications of a group along with a summary (and a summary along with its only child), sometimes before any listener heard of them, so everything held in the same group as a remembered key is released too. While snoozing, the listener also looks 2 seconds after it snoozed something of a group and remembers what went along.
4. Looks again 3 seconds later (at most 3 times in a row). What Android still holds is released again; what it let go is forgotten. If notification access is taken away halfway, the rest stays on the list and is restored when the listener reconnects.
5. Removes group headers (summaries) that came back with nothing under them, because their app took the notifications away meanwhile (`EmptyHeaders`). Android does that itself for visible groups, not for snoozed ones. Only a header Snoozer itself brought back, that at two looks (4 and 8 seconds later) is alone in its group with nothing of it still held, and holds nothing but the name of its app or channel. Anything else in it, also something Snoozer doesn't know, means it stays. The same goes for the summary Android itself makes for an app's loose notifications: up to Android 13 it is snoozed along, and Android no longer removes it once it is back.

Which keys are released, kept or forgotten is decided in `RestoreRun.plan` (plain Kotlin, unit-tested).

Persisting the keys is what lets a restore work after the process was killed while snoozing.

**After a phone restart** Android has no snoozed notifications left to bring back, but it still remembers until when each key was snoozed (`SnoozeHelper`'s persisted list) and silently snoozes the next notification that arrives with such a key, without telling any listener. A 1-second re-snooze does nothing for a key Android holds no notification for. So keys that are neither visible nor held by Android stay on the list ("waiting") for at most 7 days, the longest a snooze can still run. Snoozing again in the meantime starts those days over at the next unsnooze. While snoozing is off and keys wait, any notification arriving or leaving, or the screen turning on, makes the listener ask Android (at most once per 10 seconds) which notifications it holds; a waiting key that turns up is released.

**Minimum Android 11.** On Android 8 to 10 the 1-second re-snooze does not reach an already snoozed notification (`snoozeNotification` only looks at visible ones), so unsnoozing could not bring notifications back early. That is why `minSdk` is 30.

### Persistent notification and mode

`SnoozerApp.refreshSnoozeCues()` is the single place that reconciles the optional cues with current state. It runs when the switch or the relevant settings change, and on every `MainActivity` resume because permissions may have changed in system Settings meanwhile. `SnoozeMode` remembers the last rule id and state and asks Android whether that still holds, so it writes to the zen configuration only when something changed (Android forgets the state when the user edits the mode).

### Follow Bedtime

There is no polling. While Follow Bedtime is on, the listener registers a non-exported receiver for interruption-filter and notification-policy changes plus `SCREEN_ON`, and checks once on start. A check waits 1.5 s, reads, waits again, reads again, and applies the result only when both readings agree, because modes change in several quick steps.

`SnoozeRepository.onBedtimeReading` acts only on transitions:

- Bedtime starts and Snoozer is not snoozing: snooze, and mark the snooze as owned by Bedtime.
- Bedtime ends: unsnooze only if Bedtime owns the snooze.
- Any manual change in between clears ownership, so a manual unsnooze during Bedtime is respected.

## Patterns used

- **Single source of truth / unidirectional data flow:** DataStore → `StateFlow` → observers. UI and surfaces never hold their own copy of the switch.
- **Repository:** `SnoozeRepository` hides DataStore keys and provides intent-level operations (`toggleSnooze`, `onBedtimeReading`, `addSnoozedKeys`) as single transactions.
- **Manual dependency access:** `Context.snoozerApp` gives access to the repository and scope. No DI framework for a dozen classes.
- **Graceful degradation:** every settings deep link tries the most specific intent first and falls back to more general screens. OEM `RuntimeException`s from zen and listener APIs are caught and logged.

## Data storage

There is no database. Two Preferences DataStore files (names in `data/DataFiles.kt`):

| File | Key | Type | Purpose |
|---|---|---|---|
| `backed_up_settings` | `theme_mode`, `dynamic_color` | String, Boolean | Appearance |
| `backed_up_settings` | `toast_enabled`, `indicator_enabled` | Boolean | Optional cues |
| `backed_up_settings` | `dim_enabled` | Boolean | Mode on/off (historical name kept for compatibility) |
| `backed_up_settings` | `mode_name` | String | Custom mode name |
| `snoozer` | `snooze_enabled` | Boolean | The switch |
| `snoozer` | `follow_bedtime`, `bedtime_last_active`, `bedtime_snoozed` | Boolean | Bedtime sync state and ownership |
| `snoozer` | `snoozed_keys` | Set<String> | Keys to restore |
| `snoozer` | `snoozing_since` | Long | When the switch was turned on |
| `snoozer` | `leftover_keys` | Set<String> | Keys already on the list at that moment |
| `snoozer` | `snoozed_keys_wait_until` | Long | Until when keys without a notification are kept |

**Backup.** Android's own backup (to the Google account) and phone-to-phone transfer copy only
`backed_up_settings` (`res/xml/data_extraction_rules.xml` for Android 12+, `res/xml/backup_rules.xml`
for Android 11, guarded by `BackupRulesTest`). The `snoozer` file stays on the phone: notification
keys are meaningless on another device, a restored "snoozing on" state would be surprising, and
Follow Bedtime needs adb-granted permissions that a new phone doesn't have. Settings that need a
permission on the new phone (the persistent notification, the mode) come back switched on but show
as blocked until the permission is granted, as they already do when it is revoked.

Up to version 1.3.0 the settings lived in the `snoozer` file. `MoveKeysMigration` moves them to
`backed_up_settings` the first time the settings are read after the update.
