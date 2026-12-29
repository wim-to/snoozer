# Fourteenth audit, 2026-12-29

Found again and still open: S-59, S-103 and S-104 (Low).

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-105 | docs | The Mode silences calls from all but starred contacts and repeat callers until the user changes it; the app didn't say so and the docs said otherwise | Medium | CONFIRMED in Android's source (`AutomaticZenRule.Builder`, `ZenModeConfig`) | FIXED: the Mode page says it. Letting all calls through by default would be a change for the owner to choose | `SnoozeMode`, strings |
| S-106 | bug | Android 13 and 14 hide new messages of a snoozed group by themselves; Snoozer doesn't count those, so Android's limit of 500 can be reached and nothing comes back for days | Medium, rare | CONFIRMED in Android's source, simulation | OPEN: proposal in `report.md` | `SnoozeRoom` |
| S-107 | bug | No warning when only the category of the persistent notification is switched off | Medium | CONFIRMED, test | FIXED | `SnoozeIndicator.canShow` |
| S-108 | accessibility | A switch that got a warning lost the keyboard focus to Back | Medium | CONFIRMED, test | FIXED: the row stays the same | `SettingsKit.SwitchSetting` |
| S-109 | bug | On a split screen the warning went away, but the notification and mode came only later | Low | CONFIRMED | FIXED | `SnoozerNavigation` |
| S-110 | bug | Opening Snoozer while Android's settings were on top of it made a second copy | Low | CONFIRMED in Android's source | FIXED | `MainActivity.intent` |
| S-111 | bug | The button still flickered when animations were switched off next to it, until Snoozer got the focus | Low | CONFIRMED | FIXED | `SnoozeToggle` |
| S-112 | visual | Theme names cut off at 200% text on a very narrow screen; buttons with two lines were not centered | Low | CONFIRMED, drawn | FIXED | `ConnectedChoice`, `AccessGuideScreen` |
| S-113 | accessibility | Screen readers read a step's number apart from the step | Low | CONFIRMED | FIXED | `GuideComponents` |
| S-114 | docs | The privacy policy said the Mode asks for Do Not Disturb access; it normally comes with notification access | Low | CONFIRMED | FIXED | `PRIVACY.md` |
| S-115 | visual | A settings row keeps the old theme's color for a tenth of a second after changing the theme | Low | CONFIRMED, drawn | OPEN | `Tiles` |
| S-116 | accessibility | Keyboard focus on rows and buttons is Material's faint tint | Low | CONFIRMED, measured | OPEN | `Tiles` |
| S-117 | CI | Test APKs from two CI runs may have different signatures, so the old one must be uninstalled first | Low | SUSPECTED | OPEN: a fixed test key needs the owner's yes | `ci.yml` |
| S-118 | CI | Starting CI by hand on `main` while it runs makes the release refuse that commit until CI runs again | Low | CONFIRMED | OPEN | `release.yml` |

# Thirteenth audit, 2026-12-29

Found again and still open: S-67 (Medium), S-59, S-77 and S-83 (Low). S-78 stays, but the privacy policy now says what happens.
Fixed by the Material 3 check before this round: S-27, the glow's contrast, the scroll position of Settings, the hyphens in
German, the Mode title, the 48dp warning line, the Tasker screen and the French shortcut name.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-93 | visual | At 200% text the turning clover cut off the ends of "Aufwecken" and "Stop snoozen" | Medium | CONFIRMED, drawn | FIXED, redrawn | `SnoozeToggle` |
| S-94 | bug | A double tap on a settings row also tapped a switch on the page that came in | Low | CONFIRMED, test | FIXED, tested | `SnoozerNavigation` |
| S-95 | visual | Rows that fold open showed their last lines first | Low | CONFIRMED, drawn | FIXED | `SettingsKit` |
| S-96 | bug | "Check now" did nothing visible when the answer stayed the same | Low | CONFIRMED | FIXED: a short message | `SnoozerNavigation` |
| S-97 | accessibility | Without access a screen reader said "Not snoozing" while notifications were still snoozed | Low | CONFIRMED | FIXED | `SnoozeToggle` |
| S-98 | visual | The drawing on the Shortcuts page filled the screen of a phone on its side | Low | CONFIRMED, drawn | FIXED, redrawn | `QuickSettingsIllustration` |
| S-99 | visual | The access guide kept showing its steps after access was given | Low | CONFIRMED, drawn | FIXED | `AccessGuideScreen` |
| S-100 | accessibility | Keyboard focus on the big button was hard to see | Low | CONFIRMED, measured | FIXED: an outline | `SnoozeToggle` |
| S-101 | bug | Switching animations off next to Snoozer on a split screen made the button flicker | Low | CONFIRMED, test | FIXED | `Motion` |
| S-102 | bug | Two quick taps on the switches opened Android's settings over the permission dialog | Low | CONFIRMED in Android's source | FIXED | `SnoozerNavigation` |
| S-103 | bug | Closing the first permission dialog with Back opens Android's settings | Low | CONFIRMED, code path | OPEN: Android doesn't tell this apart from a lasting refusal | `SnoozerNavigation` |
| S-104 | visual | The access guide slides the wrong way when the tile opens it over Settings | Low | CONFIRMED, test | OPEN | `Destination` |

# Findings: Snoozer, 2026-12-29 (twelfth full audit)

Four other new reviewers, on the version with the eleventh round's fixes. Nothing Critical or High, for the second round in a row.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-84 | bug | Snoozing four or more notifications at once with the toast on showed no toast: Android refuses the fourth within 20 seconds | Medium | CONFIRMED in Android's source, test for the merging | FIXED, to be tried on a phone | `SnoozeToaster`, `ToastBurst` |
| S-85 | bug | Follow Bedtime switched off and on during Bedtime left snoozing on after Bedtime | Medium, rare | CONFIRMED, test | FIXED | `SnoozeRepository.setFollowBedtime` |
| S-86 | visual | A light or dark flash between screens when the app's theme differs from the phone's | Medium | CONFIRMED, code | FIXED; the start window still follows the phone | `SnoozerNavigation` |
| S-82 | visual | The German access title broke inside its word | Medium | Calculated | FIXED: hyphenated, to be seen on a phone | `TopBars` |
| S-67 | bug | The keys left from an earlier snooze aren't counted after a restart, so Android's limit can be reached | Medium, rare | CONFIRMED in Android's source, simulation | OPEN: proposal in the report | `SnoozeRoom.places` |
| S-87 | data | Android 15 and later may throw away a notification older than 14 days when it comes back | Medium | CONFIRMED in Android's source (`checkDisqualifyingFeatures`) | DOCUMENTED in `usage.md`; Android offers no way around it | `SnoozeListenerService` |
| S-88 | security | On Android 13 an app could crash the listener with an unreadable extra while the toast is on | Low | CONFIRMED, code path | FIXED | `SnoozeListenerService.appLabel` |
| S-89 | docs | The Bedtime report is also read when Settings opens; README said every pull request is tested | Low | CONFIRMED | FIXED | `PRIVACY.md`, README |
| S-90 | text | Spanish and Italian used another name for Bedtime than Android | Low | CONFIRMED in Android's strings | FIXED | strings |
| S-91 | bug | Two calls that should wake the tile and the listener do nothing in Android | Low | CONFIRMED in Android's source | OPEN: harmless | `SnoozerApp` |
| S-92 | visual | The red "Tap to allow" line is 36dp high; animations setting read once; Bedtime status not read again on return; access not read again in split screen | Low | CONFIRMED | OPEN | several |

S-73 was only half fixed in the eleventh round; now fixed. S-59 (shortcut message) stays SUSPECTED.

# Findings: Snoozer, 2026-12-29 (eleventh full audit)

Four new reviewers (snoozing core, the rest of the app, security and CI, screens and text) who didn't see the
earlier lists. Nothing Critical or High.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-69 | bug | Android 11 to 13: the summary Android makes for an app's loose notifications could come back empty and stay | Medium | CONFIRMED in Android's source, test | FIXED, to be tried on a phone | `EmptyHeaders`, `SnoozeListenerService` |
| S-70 | bug | Renaming the mode while snoozing switched the mode off until the next snooze | Medium | CONFIRMED in Android's source (`populateZenRule`) | FIXED, to be tried on a phone | `SnoozeMode.rename` |
| S-71 | text | "Switch grayed out?" left out that the switch must be tapped first; without that Android doesn't offer "Allow restricted settings" | Medium | CONFIRMED in the source of Android's settings | FIXED | strings, docs |
| S-25 | CI | Actions in the release job were pinned by tag | Medium | CONFIRMED (zizmor) | FIXED: pinned by commit, Dependabot waits 7 days | workflows |
| S-72 | bug | Refusing the notification permission once opened Android's settings at once | Low | CONFIRMED | FIXED | `SnoozerNavigation` |
| S-73 | bug | The persistent notification could disappear for a moment when the app starts | Low | CONFIRMED, code path | FIXED | `SnoozerApp` |
| S-74 | visual | Done on the keyboard didn't close it; "Get Tasker" stayed after installing Tasker | Low | CONFIRMED | FIXED | `SettingsScreen` |
| S-75 | text | Guide spoke of a list that isn't shown; wrong German switch label; Spanish and Italian terms | Low | CONFIRMED | FIXED | strings |
| S-76 | docs | Privacy policy and docs left out some stored values and named old versions | Low | CONFIRMED | FIXED | `PRIVACY.md`, docs |
| S-77 | bug | A key tidied away above 1000 isn't stored again while the app keeps running | Low | CONFIRMED, rare | OPEN | `SnoozedKeys` |
| S-78 | bug | Who snoozes every day never reaches the end of the 7 days waiting, so leftover keys stay until there are 1000 | Low | CONFIRMED | OPEN: harmless | `SnoozeRepository.setSnooze` |
| S-79 | bug | A mode edited, or switched off and on again, in Android's settings while snoozing stays off until the next snooze | Medium | CONFIRMED in Android's source | FIXED in the twelfth round | `SnoozeMode` |
| S-80 | bug | After a language change some texts stay in the old language until the app restarts | Low | CONFIRMED | OPEN | `SnoozerApp` |
| S-81 | visual | Dark mode on its side: the text over the glow drops to 3.5:1 for part of the animation | Low | Calculated | OPEN | `SnoozeGlow` |
| S-82 | visual | German access title breaks on narrow phones; no feedback after copying on Android 11 and 12; Settings forgets its scroll position | Low | CONFIRMED | OPEN | several |
| S-83 | CI | The release prints the certificate's fingerprint but doesn't compare it | Low | CONFIRMED | OPEN | `release.yml` |

Known and unchanged: S-1, S-59, S-60.

# Findings: Snoozer, 2026-12-27 (seventh full audit)

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-66 | bug | Keys left from restarts in earlier snoozes counted as full places for good; after months Snoozer could stop snoozing (made by S-64, never released) | Medium | CONFIRMED, test | FIXED: only keys of this snooze count | `SnoozeRoom.places` |
| S-67 | bug | After 7 days of snoozing without a break, or for keys of an earlier snooze, a restart is still counted too low; it takes some 500 notifications | Low | CONFIRMED, Android's source | OPEN: would need the time of every key | `SnoozeRoom.places` |
| S-68 | bug | Android 11 to 14 may not count the snoozes from before a restart, so there Snoozer can stop earlier than needed | Low | CONFIRMED, Android's source | WON'T FIX: later security updates may count them | `SnoozeRoom.places` |
| S-64 | bug | After a phone restart Snoozer counted only what Android holds, not the snoozes Android remembers from before, so with some 400 in one snooze Android's limit was reached and nothing could be brought back for days | Medium | CONFIRMED, test and Android's source | FIXED | `SnoozeRoom.places` |
| S-65 | bug | Android 11 to 14: with too little room for one app, a new notification of a group that waited completely was hidden while Snoozer was off | Low | CONFIRMED, Android's source | FIXED, unless an app has more groups than fit | `RestoreRun.leftOut` |
| S-62 | data | Of a group too large to come back at once, a header older than the ones that fit stayed behind; up to Android 14 Android then snoozed the whole group again, so nothing of it came back. (Round 7 described this wrongly, and its fix made it happen with every such group; it was never released) | High | CONFIRMED in Android's code for 11 to 14, `RestoreGroupTest` | FIXED: the header comes back with the first of its group | `RestoreRun.withRoom` |
| S-63 | docs | The release workflow still said the old secret names work | Low | CONFIRMED | FIXED | `release.yml` |

# Findings: Snoozer, 2026-12-23 (sixth full audit)

Three fresh reviewers for this app and two shared with Quick Settings (security, screens) read
the code without the earlier list. Nothing Critical or High, for the second round in a row.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-51 | data | Of an app with more than 50 notifications (25 on Android 11), the rest was lost when unsnoozing: Android refuses them | Medium | CONFIRMED in Android's source (`MAX_PACKAGE_NOTIFICATIONS`), tests | FIXED, to be tried on a phone | `RestoreRun.withRoom` |
| S-52 | bug | "Clear all" in the shade, uninstalling, or taking away access while snoozing loses or keeps hiding what is snoozed, and nothing said so | Medium | CONFIRMED in Android's source (`cancelAllLocked`) | FIXED: the home screen and the guide say so. Android's behaviour can't be changed | `HomeScreen`, `usage.md` |
| S-53 | bug | A message without a group that its app turned into a call stayed hidden | Low | CONFIRMED in Android's source, test | FIXED: comes back when Snoozer next looks | `bringBackLive` |
| S-54 | bug | A group summary brought back for a call that had just ended stayed visible | Low | CONFIRMED, code path | FIXED | `bringBackLive` |
| S-55 | bug | After taking access away the persistent notification could stay | Low | CONFIRMED in Android's source (250 ms delay) | FIXED | `NotificationAccess` |
| S-56 | privacy | The privacy policy left out Do Not Disturb access and that a notification's kind is read | Low | CONFIRMED | FIXED | `PRIVACY.md` |
| S-57 | text | "plug-in" and "plugin" mixed; "up to Android 13" had to be early Android 14 | Low | CONFIRMED | FIXED | strings, docs |
| S-58 | bug | With full storage, unsnoozing does nothing and doesn't say so | Low | Read | OPEN | `SnoozeRepository` |
| S-59 | bug | The shortcut's short message may not show on Android 13 and later without notification permission | Low | SUSPECTED | OPEN | shortcut |
| S-60 | bug | On a sleeping phone the Bedtime check can come late; notifications over 14 days old may be refused by Android when they return | Low | SUSPECTED | OPEN | `SnoozeListenerService` |
| S-61 | visual | The Mode title isn't dimmed where modes aren't supported; Tasker's close button has no long-press name | Low | CONFIRMED | OPEN | `SettingsScreen` |

Still open and unchanged: S-1, S-44, S-25 (rated Medium by this round's security reviewer: the actions in
the signing job are pinned by tag), S-26, S-27 and the rest of S-42.

# Findings: Snoozer, 2026-12-23 (fifth full audit)

Three fresh reviewers for this app and two shared with Quick Settings (security, screens) read
the code without the earlier list. Nothing Critical or High. The claims about Android were checked
in Android's source (releases 11, 12 and 16).

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-46 | bug | A call, player or navigation could be hidden together with its group: as the summary of a group, and up to early Android 14 also when it joined a snoozed group | Medium | CONFIRMED in Android's source (`snoozeLocked`), tests for the choice | FIXED, to be tried on a phone | `SnoozeGroups`, `SnoozeListenerService` |
| S-47 | bug | "Enable toast notification" showed nothing on Android 13 and later until notifications were allowed; the app neither asked nor warned | Medium | CONFIRMED in Android's source, code path | FIXED, redrawn | `SnoozerNavigation`, `SettingsScreen` |
| S-48 | bug | A Bedtime reading under way while Follow Bedtime was switched off could still switch snoozing on | Low | CONFIRMED, test | FIXED | `SnoozeRepository.onBedtimeReading` |
| S-49 | data | Keys whose write failed (full storage) were not written again | Low | Read | FIXED | `SnoozeListenerService.remember` |
| S-50 | visual | British "greyed"; the layout for large text started just above 130% instead of at 130% | Low | CONFIRMED | FIXED | `strings.xml`, `SettingsScreen` |

Changed since the fourth audit: S-43 is FIXED (the persistent notification also returns after a
time-out). Of S-42, Tasker's Save button is FIXED. S-44 only applies from patched Android 14 on. S-26 is
CONFIRMED in Android's source, OPEN: Android skips the nightly backup of an app it keeps running.
`android:backupInForeground` would change that, but then Android stops Snoozer every night, so it
is left for the owner. Transfer to a new phone is not affected.

# Findings: Snoozer, 2026-12-23 (fourth full audit)

Six fresh reviewers (bugs, Android behavior, security, screens, code, and the fix of the third
audit) read the code; the claims about Android under High and Medium were then checked in
Android's source (releases 11 and 16). "Read" means found by reading, not seen happening.

| Id | Area | Title | Severity | Evidence | Status | Where |
| --- | --- | --- | --- | --- | --- | --- |
| S-29 | data | Notifications Android hides along with their group were not remembered, so they stayed hidden for up to 7 days after unsnoozing | High | CONFIRMED in Android's source (`snoozeLocked`, 11 and 16), test for the plan | FIXED, to be tried on a phone | `RestoreRun.plan` |
| S-30 | data | At 500 snoozed notifications Android also refuses the 1-second snooze that brings one back; Snoozer then forgot them. Rare | High | CONFIRMED in Android's source (`canSnooze`), tests | FIXED while the phone stays on; after a restart see S-44 | `SnoozeRoom`, `RestoreRun.plan` |
| S-31 | bug | A paused player, or another call, alarm or navigation notification that can be swiped away, was snoozed and stayed hidden when it became active again | Medium | CONFIRMED in Android's source, tests | FIXED for notifications that say what they are; see the report | `SnoozeFilter` |
| S-32 | data | Snoozing and unsnoozing right after each other left notifications hidden: Android carries a snooze out a moment later | Medium | CONFIRMED in Android's source (`mHandler.post`), test | FIXED | `RestoreRun.plan` |
| S-33 | bug | On a quiet phone nothing looked for notifications waiting after a restart | Medium | CONFIRMED, code path | FIXED: also when the screen turns on | `SnoozeListenerService` |
| S-34 | bug | When Android could not say what it holds, everything was tried once and forgotten | Low | CONFIRMED, test | FIXED | `RestoreRun.plan` |
| S-35 | bug | Switching on during a restore could leave notifications visible; waiting keys kept an old end date | Low | CONFIRMED, code path, test for the date | FIXED | `SnoozeListenerService`, `SnoozeRepository` |
| S-36 | bug | One failed read of the settings file counted as "off" and stopped following changes | Low | CONFIRMED, test | FIXED | `SnoozeRepository.retryingReads` |
| S-37 | bug | The persistent notification disappeared for a moment at start; two updates at once could leave the mode in the old state; a quick double tap could leave the tile wrong | Low | Read | FIXED | `SnoozerApp`, `SnoozeTileService` |
| S-38 | visual | The main button's label was cut off on a phone on its side with German at 200% text | Medium | CONFIRMED, screenshot | FIXED, redrawn | `SnoozeToggle` |
| S-39 | visual | The theme choice was announced as separate checkboxes | Medium | CONFIRMED, accessibility tree | FIXED | `ConnectedChoice` |
| S-40 | visual | The glow jumped when the page was scrolled; the Italian guide said "disattivato" for a grey switch | Low | CONFIRMED | FIXED | `HomeScreen`, `values-it` |
| S-41 | docs | The privacy policy promised 7 days also when access was taken away first | Low | CONFIRMED | FIXED | `PRIVACY.md` |
| S-42 | visual | No feedback after "Check now" and "Copy commands"; narrow mode name field; Tasker's Save button full width; guide steps still shown once access is given; scroll position lost on Back | Low | CONFIRMED, screenshots or code | OPEN | several |
| S-44 | data | After a phone restart Android also counts older snoozes no app can see, so with some 500 different notifications in a week the limit can still be reached and nothing comes back early | Medium, rare | CONFIRMED in Android's source (`canSnooze`) | OPEN: proposal in the report | `SnoozeRoom` |
| S-45 | bug | A notification you snooze by hand within 3 seconds after unsnoozing comes back at once | Low | CONFIRMED, code path | OPEN: harmless | `SnoozeListenerService` |
| S-43 | bug | The persistent notification might disappear if Android times it out | Low | SUSPECTED | OPEN | `SnoozeListenerService` |

# Third audit, 2026-12-23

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
