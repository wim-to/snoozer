# Inventory: Snoozer, 2026-12-23

- Screens: Home, Settings (Appearance, While snoozing, Follow Bedtime, Shortcuts), the notification access guide, the shortcuts guide, the Tasker edit screen.
- Exported: MainActivity (reads one string extra), TaskerEditActivity, TaskerFireReceiver (FIRE_SETTING, no permission), SnoozeListenerService and SnoozeTileService (both behind Android's own permissions).
- Not exported: ShortcutActivity, UnsnoozeReceiver; both PendingIntents immutable.
- Permissions: notification access, POST_NOTIFICATIONS, ACCESS_NOTIFICATION_POLICY (the optional mode), DUMP and PACKAGE_USAGE_STATS (Follow Bedtime, adb only). A `<queries>` entry for Tasker.
- Storage: DataStore `backed_up_settings` (backed up); the switch, Follow Bedtime and the snoozed keys in a device-only file.
- Outbound requests: none. Environment variables: none in the app; the workflows read the signing secrets.
- Untrusted input: the Tasker bundle, the launch extra, notification keys from other apps, the `dumpsys notification --proto` output, a restored backup.
- CI: `ci.yml`, `release.yml`, Dependabot.
