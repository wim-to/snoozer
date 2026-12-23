# Snoozer privacy policy

_Last updated: 23 December 2026 (what a notification key holds, and what Follow Bedtime reads)_

Snoozer is designed to collect nothing.

## What the app accesses

Snoozer asks for **notification access** (Android's notification listener permission). It uses
this access only to:

- snooze notifications while snoozing is switched on, and bring them back when it is switched off;
- read the name of the app that posted a notification, only to show the optional
  "Notification from {app} snoozed" message.

## What the app stores

On your device only, Snoozer stores:

- whether snoozing is switched on;
- your settings: the toast message, the persistent notification, the optional mode and the
  name you gave it, and Follow Bedtime;
- for Follow Bedtime, whether Bedtime was on at the last check and whether Snoozer started the
  current snooze because of it;
- the system identifiers ("keys") of notifications it snoozed, so they can be restored. These
  keys contain the posting app's package name, a notification ID and the label ("tag") the
  posting app gave the notification, never its text. Some apps put a conversation or account
  id in that label. A key is forgotten when its notification is back, at the latest 7 days after
  you unsnooze. If you take away notification access first, the list stays until you give it back or
  uninstall the app.

Your settings (theme, toast message, persistent notification, mode and its name) are included in
Android's own backup to your Google account, if you turned that on, and in a transfer to a new
phone, so they come back after a reset or on a new phone. Everything else above (whether snoozing
is on, Follow Bedtime and the notification keys) is excluded from backups and transfers. All of it
is deleted from the phone when you uninstall the app.

## What the app shares

Nothing. Snoozer does not request the internet permission, contains no analytics, advertising or
crash-reporting SDKs, and cannot send data anywhere.

## Follow Bedtime (optional)

If you grant the two permissions for **Follow Bedtime** with adb and switch it on, Snoozer asks
Android, on your device, for the state of its notification service. That report holds more than
the modes (among other things, which apps posted notifications). Snoozer only looks at the list
of active modes in it to see whether Bedtime is on; nothing from it is stored or sent anywhere.

## Automation apps

If you use the Tasker plug-in, the automation app you choose stores and runs the action you
configured (Snooze, Unsnooze or Toggle). No other data is exchanged.

## Contact

Questions? Open an issue at https://github.com/wim-to/snoozer/issues.
