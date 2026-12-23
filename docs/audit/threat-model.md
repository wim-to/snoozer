# Threat model: Snoozer, 2026-12-23

**Worth attacking:** the user's attention (hidden notifications are missed messages and alarms) and the release signing key. The app holds no account, money or message text.

**Who:** another app on the phone; someone holding the unlocked or locked phone; a contributor or dependency in the build.

| Boundary | What crosses it | Result |
| --- | --- | --- |
| Tasker action (any app can send it) | Snooze / Unsnooze / Toggle | Accepted earlier (S-1): the worst case is snoozing switched on, visible with the persistent notification |
| Launch intent of MainActivity | one string extra | S-21: badly packed extras crashed the launch; fixed |
| Notification keys from other apps | stored as text only | Sound: never parsed or shown; an app can only bloat its own keys |
| Android's snooze service | what it holds after a restart | S-16, S-17: the app's assumptions were wrong; see findings |
| `dumpsys` output | parsed as protobuf | Sound: bounded, timeout, unknown layout reads as "Unreadable" |
| Backup restore | settings file | Sound for missing values; wrong-typed values are not handled (Low, open) |
| Lock screen | the tile | Accepted earlier (S-6) |
| Pull requests and releases | workflow code, signing secrets | S-24 fixed; S-25 open |
