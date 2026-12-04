# Inventory: snoozer
- Exported: MainActivity, TaskerEditActivity, TaskerFireReceiver (FIRE_SETTING, no permission), SnoozeListenerService, SnoozeTileService.
- Not exported: ShortcutActivity, UnsnoozeReceiver; both PendingIntents immutable.
- Storage: DataStore backed_up_settings; snoozed keys device-only.
- No AlarmManager, no timezone logic. Bedtime detection via `dumpsys notification --proto`.
