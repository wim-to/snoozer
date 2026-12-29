# Usage guide

## First launch

1. Open Snoozer and tap **Allow access** under the toggle.
2. In the system screen, switch Snoozer on and confirm.
3. If the switch is grayed out (Android 13+, apps installed outside a store), tap it once and close the message: only then does Android offer the way around it. Then tap **Open App info** in the guide, choose **⋮ › Allow restricted settings** and try again.
4. Back in Snoozer, the guide shows **You're all set**.

Without access, the tile and shortcut open this guide instead of toggling.

## Snooze and unsnooze

Tap the large **Snooze** button. All clearable notifications leave the shade, and new ones are snoozed as soon as they arrive. Tap **Unsnooze** to bring everything back within about a second.

What is never snoozed:
- calls, alarms, media players (also paused ones), navigation, and other notifications you can't swipe away;
- Snoozer's own notifications.

Snoozing survives app restarts and phone reboots. A phone restart puts every notification back on screen; Snoozer snoozes them again when it starts. If you unsnooze after the phone restarted in between, Android (11 and newer) may still hold back the next notification of a conversation that was snoozed before. Snoozer brings it back by itself, usually within seconds of the next notification that arrives, or when you turn the screen on.

A few things to know:
- **Clear all** in Android's notification shade also throws away everything that is snoozed. Android does that itself; Snoozer can't bring those back.
- Unsnooze before you uninstall Snoozer, clear its storage or take away its notification access. Otherwise what is snoozed stays hidden for up to 7 days. Only when you took away access can you still get it back sooner: allow access again and unsnooze.
- If one app has more than 45 notifications (20 on Android 11), the newest come back first. The rest follow as you dismiss some of them, because Android throws away what an app has too many of. Dismiss them one by one: **Clear all** would throw away the rest too.
- From Android 15 on, Android may throw away a notification that is more than 14 days old when it comes back. So don't leave snoozing on for more than two weeks if you want everything back.

Android can hold 500 snoozed notifications. Snoozer stops at 400, because at 500 nothing can be brought back early; from then on new notifications stay visible.

## Other ways to toggle

| Surface | How to set it up | Behaviour |
|---|---|---|
| **Quick Settings tile** | Settings › Shortcuts › Quick Settings tile › **Add tile** (Android 13+), or edit Quick Settings manually | Tap toggles; subtitle shows the state; long-press opens the app |
| **Launcher shortcut** | Long-press the Snoozer icon; drag **Snooze on/off** to the home screen if wanted | Toggles and shows a short toast |
| **Pixel Quick Tap** | Settings › System › Gestures › **Quick Tap to start actions** › **Open app**, then the settings icon next to Snoozer › pick the toggle shortcut | Double-tap the back of the phone to toggle |
| **Persistent notification** | Settings › While snoozing › **Show persistent notification** | **Unsnooze** button while snoozing |
| **Tasker and similar apps** | See [Automation](#automation) | Snooze, Unsnooze or Toggle from any task |

## Settings

Open the cogwheel on the home screen. Settings is a short list; each row opens its own page and shows its state (for example "Off" or "1 of 2 on").

| Page | Setting | Default | Effect |
|---|---|---|---|
| **While snoozing** | **Enable toast notification** | Off | "Notification from *app* snoozed" each time something is snoozed. Bursts are merged ("Notifications from 3 apps snoozed"). Asks for notification permission on Android 13+: without it Android shows no messages from an app you are not looking at. |
| **While snoozing** | **Persistent notification** | Off | Silent ongoing notification with status-bar icon and **Unsnooze** while snoozing. Asks for notification permission on Android 13+. If swiped away, it comes back. |
| **Mode** | **Mode** (Android 15+) | Off | Turns on a system mode named "Snoozer" (or a custom name) while snoozing. Needs Do Not Disturb access, which normally comes with notification access. Until you change the mode, only starred contacts and repeat callers can call you while it is on. Configure its effects under Android **Settings › Modes**. Switching it off deletes the mode. |
| **Follow Bedtime** | **Follow Bedtime** (experimental) | Off | Snoozes when Pixel Bedtime starts and unsnoozes when it ends. Needs the one-time adb setup below. |
| **Shortcuts** | | | Add the tile, and a guide for the launcher shortcut |
| **Tasker plugin** | | | Setup steps and links |
| **Appearance** | **Theme**, **Dynamic color** | System, off | Light or dark, and colors from your wallpaper (Android 12+) |

### Follow Bedtime setup

From a computer with [Platform-Tools](https://developer.android.com/tools/releases/platform-tools) and USB debugging on (the screen has a **Copy commands** button):

```bash
adb shell pm grant to.wim.snoozer android.permission.DUMP
adb shell pm grant to.wim.snoozer android.permission.PACKAGE_USAGE_STATS
```

Then tap **Check now** and switch on **Snooze during Bedtime**. The status line reads one of:
- **Bedtime is on right now.** or **Bedtime is off right now.**: working.
- **Setup needed**: the permissions are missing (for example after a reinstall).
- **Can't read the Bedtime status on this phone.**: the system dump has an unexpected layout; the feature can't work on this device.

Edge cases:
- If you unsnooze manually during Bedtime, Snoozer won't re-snooze until the next Bedtime start.
- If you were already snoozing when Bedtime started, Bedtime ending won't unsnooze you.

## Automation

Snoozer is a Locale/Tasker plugin (also MacroDroid, Automate and others). In Tasker:

1. On the **Tasks** tab, tap **+** to create a task, then **+** › **Plugin** › **Snoozer**.
2. Tap the edit button next to **Configuration**, pick **Snooze**, **Unsnooze** or **Toggle**, tap **Save**, then go back.
3. Use the task from any profile: a time range, calendar event, Wi-Fi network, driving, and so on.

Example: a profile *Time 22:30–07:00* with entry task **Snooze** and exit task **Unsnooze**.

Contract details: [api.md](api.md).

## Common problems

| Problem | Fix |
|---|---|
| Notification access switch grayed out | Tap the switch once and close the message, then **App info › ⋮ › Allow restricted settings**, then retry |
| Some notifications stay | They are non-clearable (calls, media, navigation) and are left alone by design. A notification that shares a group with a call or player can stay too |
| Tile says "Setup needed" or opens the guide | Notification access was revoked; grant it again |
| Toast or persistent notification doesn't appear | Allow notifications for Snoozer (Android 13+); the setting opens the right screen if they are blocked |
| Mode setting has no effect | Grant Do Not Disturb access when asked; requires Android 15+ |
| Follow Bedtime says "Setup needed" after reinstall | Re-run the two adb commands |
