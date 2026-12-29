# Technical decisions

## 2026-12-29: Material 3 check of components, animations and shadows

- **The snooze button lost its shadow** and is light blue instead of grey when off. Every other change is in
  `docs/design.md`.
- **No preview of the previous screen during the back gesture.** Tried: with the shared axis the two screens
  showed through each other while the finger rested. Back itself works as before.

## 2026-12-29: Fixes from the eleventh and twelfth full audits

- **An empty summary made by Android itself is removed too** (Android 11 to 13). It only ever holds the app's
  icon, so once nothing is in its group it is certainly empty.
- **One toast per burst, after half a second.** Android refuses an app's fourth toast within 20 seconds, so
  replacing the toast for each notification left nothing on the screen.
- **A snooze Bedtime started stays Bedtime's** when Follow Bedtime is switched off and on again meanwhile.
- **GitHub Actions are pinned to a commit** instead of a version tag, which its owner can move. Dependabot
  still updates them, a week after a new version appears.

## 2026-12-25: A header's group is the one its app gave it

- **The check for empty headers no longer uses Android's own grouping.** Android 16 and later can move a
  notification to a group of Android's own. Its header would then look empty, and removing it can take the
  moved notification along.

## 2026-12-24: Empty group headers don't come back

- **A group header that comes back with nothing under it is removed.** An app can take a notification
  away while Snoozer holds it; Android then keeps the group's header, which came back alone and empty.
  This is the first time Snoozer removes another app's notification, so the owner allowed it only when
  it is certain the header is empty.
- **Any doubt means it stays:** some apps post their only notification as a header. So a title that
  says more than the app's or channel's name, any text, picture or button, and anything Snoozer
  doesn't recognize all count as content.
- **Snoozer now looks inside a notification for the first time,** only these headers and only then. Nothing
  is stored. The privacy policy and the access screen no longer say it never reads any content.

## 2026-12-23: Nothing is lost when an app has many notifications (sixth full audit)

- **At most 45 notifications per app come back at once** (20 on Android 11), the newest first. Android
  refuses an app's 51st (26th) visible notification, also a returning one, and then it is gone. The
  rest stays snoozed and follows as others are dismissed.
  Since 2026-12-28 a group's header always comes back with the first of its group, however old it is. Up to
  Android 14 a header left behind is snoozed again by Android, with all of its group that is visible.
- **Access is asked from Android itself,** not read from its settings, which run a moment behind. After
  taking access away the persistent notification sometimes stayed.

## 2026-12-23: A call stays visible, also when its group is snoozed (fifth full audit)

- **The last visible child of a live group summary is not snoozed.** Android hides a summary with
  it, and then the call or player would be gone too. One notification that stays is better.
- **What Android hides by itself is brought back.** Up to early Android 14 a call that joins a snoozed
  group is hidden before Snoozer hears of it. It comes back together with the group's summary
  as soon as Snoozer sees it, at most once a minute, so Snoozer and Android can't keep undoing each other.
- **The toast asks for the notification permission,** like the persistent notification: Android 13
  and later show no toast from an app in the background without it.

## 2026-12-23: Only main can be signed with the real key

- **The signing key moves to a GitHub environment, `release`, that only `main` can use.** As a
  repository secret, any branch could be signed with it, by starting the release with `none` or by
  changing the workflow on that branch. The passwords and alias stay repository secrets: without
  the key file they are useless.
- **No approval per release,** so a release can still be made without the owner.
- **A pushed tag no longer starts a release.** A tag is not `main`, so the environment refuses it.
  Every release was already started with Run workflow.
- **Rules on GitHub:** `main` changes only through a pull request (no approval needed) and can't be
  force-pushed or deleted; `v*` tags can't be moved or deleted.
- `none` now also works on `main` only. To try a branch, use the debug APK of its pull request.

## 2026-12-23: Nothing stays behind after unsnoozing (fourth full audit)

- **A whole group comes back, not only the remembered notifications.** Android hides a group's
  other notifications along with its summary, some before Snoozer hears of them. At unsnoozing
  everything Android holds in the same group is released. This also ends a snooze someone set
  by hand on a notification of that group, which is better than one that stays hidden for days.
- **A released notification is forgotten only once Android let go of it,** checked 3 seconds
  later. Android runs snoozes from a queue and can refuse one without saying so.
- **At most about 400 snoozed at a time.** At 500 Android refuses every snooze, also the one that brings
  a notification back. New ones stay visible above that. After a phone restart the ones of the same
  snooze from before it count too (2026-12-28): Android still counts them, and otherwise nothing could be brought back.
- **With too little room, every group first gets one notification back (2026-12-28).** Up to Android 14 a new
  notification of a group that still waits completely is hidden along with its header, also with snoozing off.
- **Calls, alarms, navigation and media players are left alone, also when they can be swiped
  away.** An update to a snoozed notification stays hidden, so a paused player that was snoozed
  would stay hidden while playing again.
- **The screen turning on is a moment to look for waiting notifications,** so a phone that gets
  no other notifications finds them too. Only while keys wait; no timer.

## 2026-12-23: Android 11 is the minimum

- **`minSdk` goes from 26 (Android 8.0) to 30 (Android 11),** the owner's choice. On Android 8 to
  10 Android cannot re-snooze a snoozed notification, so switching Snoozer off brought nothing
  back before the 7 days ended, and no public call does better there. Phones on Android 8 to 10
  keep the version they have and get no more updates. This replaces the 2026 note further down
  that kept `minSdk` 26.
- The version checks for Android 10 and 11 are gone with it (tile subtitle, the direct link to
  the notification access page, and `RestoreRun.plan`'s "remembers a restart" switch with its
  test for older Android). `backup_rules.xml` stays: Android 11 still reads it.

## 2026-12-23: Unsnoozing after a phone restart (third full audit)

- **Keys wait when Android has nothing to give back yet.** After a restart Android (11+) keeps
  the snooze time of every key and silently snoozes the next notification with that key, for up
  to 7 days, even while Snoozer is off. Snoozer used to "restore" such a key (which does nothing)
  and forget it, so that next notification stayed hidden. Now the key stays on the list and is
  released once Android holds its notification. Android sends no signal for that, so Snoozer
  looks when another notification arrives or leaves, at most once per 10 seconds, and only while
  keys wait. Waiting ends 7 days after unsnoozing. Rejected: polling on a timer (battery) and
  snoozing-then-releasing every key at start (would re-alert everything).
- **Android 8 to 10:** decided later the same day, see the entry above.
- **A pull request from a fork always runs tests and lint,** also when its branch is called
  `claude/…`. Only this repository's own `claude/` branches skip them.
- **The adb commands in Settings scroll sideways** instead of wrapping in the middle of a word.

## 2026-12-21: Nothing snoozed or set up gets lost (full audit)

- **Restoring forgets a notification only after it is back.** The list used to be emptied first, so
  losing notification access (or the app being stopped) halfway left the rest hidden for up to 7 days.
- **Only the user's own switch deletes Snoozer's mode.** Any "off" used to delete it, so a damaged or
  reset settings file would have thrown away everything set up in the mode. Now such an "off" only
  deactivates it.
- **A damaged settings file starts over empty** instead of refusing every later change.
- **Tasker can't switch snoozing on without notification access**, like the tile and the shortcut.
- **Any app can still fire the Tasker action.** Accepted: the Locale plug-in protocol has no sender
  check, and a secret in the bundle would break the Tasker tasks people already have.
- **Very large text:** page titles take two lines, words in choice buttons and in the toggle shrink to fit, and on a phone on its side the toggle is smaller so the status stays visible.

## 2026-12-21: A release checks CI once, and CI on main tests only the newest commit

Three changes merged one after another made a release give up: CI ran on `main` for each of them,
and the release waited (up to 20 minutes) on a runner for the run on its own commit. That waiting
cost Actions minutes, and so did testing commits that were replaced minutes later. Now:
- CI on `main` cancels an older run as soon as a newer commit arrives, as on pull requests, so a
  burst of merges only tests the newest commit.
- The release checks CI on its commit once. Green: it builds. Still running, or stopped because
  newer changes arrived: it stops within a minute and asks to run the release again once CI on the
  newest commit of `main` is green. Failed: it refuses, as before.

Wim's goal: no test runs twice and no runner sits waiting. Rejected: a longer wait (still billed
while waiting) and starting the release from CI's completion (a release needs its patch/minor/major
choice, which a CI run can't pass on).

## 2026-12-21: Tests and lint run once on GitHub, not at every step

A Claude session runs the tests and lint before it opens a pull request, and CI used to run them
again on that pull request, again on `main` after the merge and once more in the release workflow.
Now:
- A pull request from a Claude session (branch `claude/…`) only builds: the debug APK to try on the phone and the release build that catches R8 problems.
- Tests and lint still run on every push to `main` (the check after a merge, which also catches two
  pull requests that only break together), on Dependabot's pull requests and on anyone else's.
- The release workflow no longer runs them. It refuses to publish unless CI passed on that commit
  of `main`, and waits up to 20 minutes while that run is still busy.

Wim's choice, to save Actions minutes and waiting time. Rejected: dropping the check on `main` too
(nothing would then test Dependabot updates, or pull requests that only break together).

## 2026-12-15: Material's own parts instead of hand-built ones

The owner asked to use the Material 3 (1.5.0) parts the app still built by hand, and to check
every screen visually. The toggle's cookie and flower are now `MaterialShapes` (the clover, since
`Flower` looked too spiky), the settings rows are `SegmentedListItem` with the tile shape and
colour, buttons and icon buttons have the press shape morph, and the Back button and the cogwheel
have a tooltip. No new dependency; `MaterialShapes` is still experimental (accepted on 2026-12-05).

## 2026-12-05: Material 3 Expressive, experimental APIs included

- The owner's choice, for all of the owner's Android apps: use the newest Material 3 Expressive components,
  experimental ones included. This replaces the kit's earlier rule of stable Compose Material 3 APIs
  only.
- Compose BOM 2026.09.00 → 2026.12.00 (Material3 1.4.0 → 1.5.0, the first stable release with the
  Expressive components, behind `@ExperimentalMaterial3ExpressiveApi`), and compileSdk 37 → 37.2,
  which the new Compose needs (targetSdk and minSdk stay).
- The theme is `MaterialExpressiveTheme` with `MotionScheme.expressive()`.
- Every one-of-a-few choice is the connected button group (`ui/theme/ConnectedChoice.kt`,
  `ToggleButton` with the connected shapes) instead of the segmented button.
  The unchosen buttons sit on `secondaryContainer` (owner's request, same day): Material's default
  for them, `surfaceContainer`, is the settings tiles' own tone, so on a tile they read as plain text.
- Risk accepted: experimental APIs may change name in a later Compose update; CI catches that at the
  update.

## 2026-12-05: Subtext under settings rows

The owner approved one rule for the text under settings rows, following Android's settings pattern
("If the label is sufficient on its own, don't add secondary text ... show the setting status
instead of describing the setting") and settings guidelines (menu links show status). The rows
that open a page now show its state (While snoozing "Off" / "1 of 2 on", Mode and Follow Bedtime
"On" / "Off", Appearance the theme; Shortcuts and Tasker plugin have none). The descriptions under
the toast and persistent notification switches were removed. The state is computed in
`ui/settings/PageSummary.kt` and unit tested. The rule is in `CLAUDE.md`.

## 2026-12-04: Grouped look and settings as pages

The owner liked the look of another app of theirs (grouped rounded tiles, bold titles) and asked
for it in Snoozer, with Snoozer's own colours and icon. Settings rows now sit on tiles in
`surfaceContainer` with 20dp outer and 4dp inner corners and 2dp gaps; screen titles are bold; the
Back button of a settings page and of the access guide sits in a round container; switches show a
check when on. Settings was one long page of six sections and is now a short list that opens a
page per subject: While snoozing, Mode, Follow Bedtime, Shortcuts, Tasker plugin and Appearance.
The back stack holds `Screen`s (a `Destination` or one `SettingsPage`) and is saved as text, so
an open page survives rotation and process death; a saved text this version does not know is
skipped instead of crashing. On the Mode page the on/off switch is a pill at the top, and the
"needs Do Not Disturb access" warning is a notice under it instead of red text in the row. No
setting was added, removed or renamed, no string changed, and no new library: only stable
Material 3 components and five small Material icons as drawables. Opening Snoozer from Android's
Settings › Modes still lands on the Settings list, not on the Mode page. Details are in
`docs/design.md`. Rejected: the experimental Material 3 Expressive list components, because the
same look is possible with stable ones.

## 2026-12-04: The package name is `to.wim.snoozer`

The owner chose `to.wim.snoozer` as the package name, replacing `to.wim.snoozer`. It
changes the application ID, the code namespace and Kotlin packages, the shortcut action
(`to.wim.snoozer.action.TOGGLE`) and the Tasker extra (`to.wim.snoozer.extra.COMMAND`). The
Tasker command ids (`toggle`, …) and the shortcut id stay the same. Android treats the renamed
app as a new one: versions up to 1.5.9 don't update to it, so the new version is installed
next to the old one, which is then uninstalled. Settings, notification access, the Tasker
actions and the Quick Tap choice have to be set up again once. Debug builds become
`to.wim.snoozer.debug`. The entries below keep the old names as they were at the time.

## 2026-12-04: No shared DESIGN.md; this app's decisions stay in this app

`DESIGN.md` was a copy of design rules shared with the sibling apps, and choices made while
working on one app ended up as rules for all of them without the owner noticing. It is removed.
This app's own design choices are in `docs/design.md`; everything else follows Material 3 (the
`material-design-3-ui` skill). `CLAUDE.md` gained "Decisions stay in this repository": a choice
made for this app is never copied into the template or another app, or written down as a rule
for all apps, unless the owner asks for exactly that. Rejected: keeping a shared design file (it
turned one app's choices into rules for every app).

## 2026-11-22: Icons: same padding in every app, white background, white details; colour scheme follows the icon

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

Part of the owner's icon family for all apps. Snoozer goes back to the icon from before the
"bell with a Z" change: the nine-lobed cookie (teal → blue → indigo) with a white bell, now with
a Z cut into the bell and the bell 22% larger. Launcher foreground and themed layer sit in one
padding group (pivot 54, 53.375, scale 0.8903, translate 0, 0.625) so the shape's furthest
point is 26.3 units from the middle of the canvas. The adaptive-icon background is plain white
and the home-screen shortcut shows the launcher icon on it (`src/main/res/xml/shortcuts.xml` and
the debug copy needed no change). The status bar, Quick Settings tile and Do Not Disturb icon
(`ic_tile`) are the bare bell with the Z, the same shape as `ic_notifications_paused`. The app
has no plate behind its logo, and the colour scheme already used the icon's middle stop
`#3E7BDA` as seed, so it did not change.

## 2026-11-22: New icon: a bell with a Z

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

Part of the owner's icon family for all apps: one meaningful shape with one gradient on a soft
plate tinted with the app colour, never white. Snoozer's icon is now the bell itself (teal →
blue → indigo) with one fat Z on it in the plate's colour, instead of a white bell on the
toggle's cookie shape. The plate is `drawable/ic_launcher_background.xml` (`#ECF2FB` →
`#D8E5F8`). The status bar icon, Quick Settings tile and Do Not Disturb mode icon
(`ic_tile`) are the same bell, and the home-screen shortcut shows the app icon on its plate.
Chosen by the owner from four mockups (round 20).

## 2026-11-09: No Quick Tap guide in the app

The Shortcuts section no longer has the "Gesture: tap the back of your phone" guide, at the
owner's request. The shortcut still works with Pixel Quick Tap and similar features
(`docs/usage.md` keeps how to set it up).

## 2026-11-09: The shortcut is back in the manifest, no relay

Pixel Quick Tap shows no settings gear for an app without manifest shortcuts: the dynamic
shortcut of 1.5.7 could not be chosen at all. The owner chose the gear over staying in the open
app, so the shortcut is back in `res/xml/shortcuts.xml` (and the debug copy) with its original id
`toggle_snooze` and the same action, pointing straight at `ShortcutActivity`. After a Quick Tap
the home screen shows, because Android adds `FLAG_ACTIVITY_TASK_ON_HOME` to manifest shortcuts.
The relay is not brought back: it made no difference. `SnoozerApp` removes the dynamic shortcut
1.5.7 published. Rejected: a separate app-list entry for the action (Quick Tap would open it
without the home screen, but it adds an icon to the app drawer).

## 2026-11-09: The shortcut is published from code again; the relay is gone

The relay below did not help: Quick Tap still showed the home screen. AOSP `Task.moveToFront`
moves the home screen behind any task whose first intent has `FLAG_ACTIVITY_NEW_TASK |
FLAG_ACTIVITY_TASK_ON_HOME` the moment that task starts, so the relay's own task already put home
in between. Only a shortcut that never gets `TASK_ON_HOME` avoids this: a dynamic shortcut
published with `ShortcutManager` (`Shortcuts.publish`, id `snooze_toggle`, same action
`to.wim.snoozer.action.TOGGLE`). `ShortcutActionActivity` and both copies of
`res/xml/shortcuts.xml` are removed. Open question: the first try (PR #47) could not be chosen in
Quick Tap; the app now has to be opened once after installing so the shortcut exists before
picking it. Rejected: a usage-access permission to bring the previous app back.

## 2026-11-09: The launcher shortcut goes through a relay, so Quick Tap returns to the open app

With the shortcut set as Pixel Quick Tap, the app the owner was in disappeared and the launcher
showed. Android adds `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK | FLAG_ACTIVITY_TASK_ON_HOME`
to every manifest shortcut (AOSP `ShortcutParser`). That flag is only stored on the task at launch
(`ActivityStarter`) and read when the task finishes (`Task.returnsToHomeRootTask`). So the shortcut
still targets `ShortcutActivity` (same id `toggle_snooze`, same action), which is now an invisible
relay: it starts `ShortcutActionActivity` in a task of its own (its own `taskAffinity`) with only
`FLAG_ACTIVITY_NEW_TASK`, and closes; the action toggles and closes, and Android returns to the app
the user was in. A first attempt (a dynamic shortcut published from code, PR #47) was reverted:
Pixel Quick Tap only offers manifest shortcuts.

## 2026-11-06: "Do later" removed

The "Do later" feature of versions 1.5.1 to 1.5.3 (a widget and quiet notifications for single notifications put aside) is removed at the owner's request; the code is back to how it was before. One cleanup stays, because those versions stored notification titles and texts on the phone: `RemoveKeysMigration` deletes their keys from the device-state file, and `SnoozerApp` deletes the `later` notification channel (and with it any of its notifications) and the stored icons. It can be dropped once no phone runs 1.5.1 to 1.5.3 any more. A widget or "Do later" shortcut already on a home screen is removed or greyed out by the launcher, because its target no longer exists.

## 2026-11-01: Claude Code sessions don't build the APK before pushing

Sessions ran `./gradlew testDebugUnitTest lintDebug assembleDebug` before every push, and CI then
runs the same and more. The APK built in the session was never used: the owner installs the one
from CI. Sessions now run only the unit tests and lint, which catch nearly every problem and
compile the app's code and resources. CI still builds the debug and release APKs, so a packaging
problem still turns the pull request red. Rejected: no local checks at all (every test or lint
failure would then cost a CI round trip).

## 2026-10-17: Shared shapes and readable width

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

A design review of the sibling apps added shared rules to `DESIGN.md` (reordering, navigation icons, readable width, wording). Snoozer has no lists to reorder, so it leaves `Reorder.kt` out, but it takes `Layout.kt`: the Tasker action screen keeps a readable width on wide windows. Hand-typed corner sizes became the shared tokens: the Tasker command card and the info banners use `AppShapes.Group`, as banners do in every app, and the adb command box uses Material's medium shape. Rejected: nothing else changes on screen.

## 2026-10-17: Less help text

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

The owner found the app over-explanatory; the shared rule is in `DESIGN.md` ("Wording"): help text only says what the screen can't. Removed: the "why Snoozer has no schedules of its own" paragraph in the Tasker section. Shortened: the long mode explanation under "Turn on a mode while snoozing", the home status line ("Tap to snooze all notifications.") and the Dynamic color line. Kept: consequences, privacy notes and setup steps. Rejected: removing every hint (the remaining ones say something the screen doesn't).

## 2026-10-16: Notification access: a button under the toggle instead of a banner

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

Without notification access the home screen showed a red banner at the top and, under the disabled toggle, the same message again. The shared design rules now say a screen that can't work shows what to do in place, not in a banner (`DESIGN.md`, "Empty and setup states"). The banner is gone; the message under the toggle got an "Allow access" button that opens the same guide. Rejected: replacing the toggle with a generic empty state (the toggle is the app's signature and shows what will work once access is given).

## 2026-10-16: Settings as one list; guide pages without a card per section

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

A Material 3 audit (owner's request) found that every setting sat in its own collapsed card, so a
single switch took two taps to reach. Settings are now one list grouped by section headers, from
the shared `SettingsKit.kt` (see the android-app template's decision log): the toast and the
persistent notification share a "While snoozing" section, "Open mode settings" and "Open Tasker"
are list rows that open another app, and only setup instructions stay folded away. The access
guide keeps cards for the status and the restricted-settings tip, but its steps and privacy note
are plain page content, as Material 3 advises against a card around every section. Rejected:
keeping a section per switch (two section headers with one row each).

## 2026-10-15: Settings screens make room for the keyboard

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

The app targets Android 15+ and draws edge to edge, so the system no longer shrinks the screen when the keyboard opens. `SettingsScaffold` (shared design kit, same change in every app) now adds the keyboard to its content insets, so a focused text field scrolls into view instead of hiding behind the keyboard. Rejected: opting out of edge-to-edge (not possible for apps targeting Android 15+).

## 2026-10-15: Settings are backed up, device state is not

Backups were switched off completely, so a new or reset phone started Snoozer from scratch. Now Android's own backup (to the Google account) and phone-to-phone transfer copy the settings: theme, wallpaper colours, the toast message, the persistent notification, the mode and its name. They live in their own DataStore file, `backed_up_settings`, and the backup rules list only that file, so anything added to another file is never backed up by accident. The switch, the snoozed notification keys and Follow Bedtime stay on the phone (meaningless or surprising on another device; Bedtime needs adb set-up per phone). Existing settings are moved over once by a DataStore migration. Rejected: backing up the whole old file (would restore "snoozing on" and stale keys) and excluding single keys (Android's rules work per file, not per key).

## 2026-10-15: Phone testing doesn't block merging

The owner can't review code and can't always test a pull request on the device right away, so pull requests waited for a manual test that adds little over CI. Green CI (unit tests, lint, builds) is now enough to merge; the owner tests afterwards with the steps from the pull request and always before a release, and problems are fixed in a new pull request. Merging to `main` does not reach users: releases stay manual. Rejected: keeping the phone test as a merge gate (pull requests pile up and go stale).

## 2026-10-14: Back to GitHub Releases instead of Google Play

The owner chose to publish through GitHub Releases again, as before the Google Play entry below. The Release workflow once more builds a signed APK and attaches it (with the R8 mapping file) to a GitHub Release with the `vX.Y.Z` tag; the Play upload job, the AAB and the `PLAY_SERVICE_ACCOUNT_JSON` secret are no longer used. The signing key stays the one already in the GitHub secrets, so phones that installed a GitHub APK keep updating. Trade-off: the repository is public, so anyone can download the APK. Rejected: keeping Play internal testing (the developer account and its setup are not wanted for now).

## 2026-10-14: Shared design rules have their master copy in the template

_Replaced on 2026-12-04: the shared DESIGN.md was removed; see that entry. Kept for history, not as a rule._

`DESIGN.md` was kept identical in the three sibling apps by hand, with no single place to start a change, and the copies had drifted (Snoozer was missing the Loading section; the Tracker for Simkl icon row was out of date in two apps). The android-app template (`wimvdon/android-app`) now holds the master copy; each app keeps a full copy so Claude sessions can read the rules without opening another repository, and only its "This app" section is its own. This change also brings Snoozer's copy up to date. Rejected: keeping the file only in the template (sessions in an app would have to fetch it every time) and a shared library for the design kit (a new dependency and more setup than three small apps need). The design kit files (`ui/theme/`) stay in the apps.

## 2026-10-14: Publish through Google Play instead of GitHub Releases

The repository becomes public (free GitHub Actions minutes), and the app should not be freely downloadable as an APK. The Release workflow now builds a signed AAB and uploads it to Google Play's **internal testing** track; the owner installs from Play with automatic updates and no longer needs Obtainium. No GitHub Release is created any more; the `vX.Y.Z` tag is still created (after a successful upload), and the version rules (`scripts/release_version.py`) are unchanged. Same setup as the sibling apps Tracker for Simkl and Time Tracker for Notion.

- **Upload with `r0adkll/upload-google-play`** (approved by the owner), a widely used action, pinned to the v1.1.5 commit. It runs in its own job with read-only GitHub access and only the Play service account secret; the tag is created by a separate job afterwards, so a failed upload leaves no tag and can be re-run. Rejected: a hand-written upload script against the Play Developer API (more code to maintain).
- **A new Google-generated app signing key** (Play App Signing), not the key shared with the owner's other apps; the existing key is only the upload key. Cost: the GitHub-installed app must be uninstalled once, losing its settings and shortcuts. Rejected: giving Google the shared key, which keeps current installs updating but ties the three apps' signing together.
- **The dry run (`none`) still produces an APK and an AAB as artifacts**, for checking the build and for the first upload by hand, with versionCode 1 so they can never update an installed app. The R8 mapping file stays an artifact and is also sent to Play.
- Selling the app later would need Google's billing library (a new dependency); not part of this change.

## 2026-10-14: All rights reserved, no open-source licence

The repository becomes public so GitHub Actions minutes are free, but the code is not meant to be reused: the app may become paid later. `LICENSE` is therefore a plain copyright notice ("all rights reserved"): the source can be read, but not copied, modified, distributed or sold without written permission. Without any licence the default is the same under copyright law; the explicit notice makes it clear to readers. Rejected: MIT, Apache 2.0 and GPL, which would let anyone reuse the code or publish their own build. Note that by GitHub's terms of service, other GitHub users may still view and fork a public repository on GitHub itself; that grants no other rights.

## 2026-10-14: Aligned with the android-app template

Snoozer now follows the same rules, layout and workflows as the private `wimvdon/android-app` template, so every app is built, checked and released the same way.

- **Rules for Claude Code sessions** in `CLAUDE.md`; a plain-language pull request template; weekly Dependabot updates for Gradle and GitHub Actions.
- **CI** now also runs lint (errors fail the build) and the release-script tests, cancels outdated runs, and uploads `snoozer-<version>-debug.apk` unzipped so it installs straight from the download.
- **Release workflow** from the template: version maths in `scripts/release_version.py` (unit tested), the signing key checked before the build (`scripts/VerifySigningKey.java`), tests and lint before a signed build, and the R8 mapping file attached to each release. It publishes with `gh release create` instead of a third-party action, one fewer dependency with write access. The old secret names without `ANDROID_` keep working.
- **Debug builds get `applicationIdSuffix = ".debug"` and the name "Snoozer Dev"** (`src/debug/res/values/strings.xml`), so a pull request's APK installs next to the released app and can be told apart in the launcher and the notification access list. Two things name the package and follow it: the static launcher shortcut (a copy in `src/debug/res/xml/`, because `shortcuts.xml` cannot use placeholders) and the Follow Bedtime adb commands (now built from the installed package name).
- **Sources moved from `src/*/java/` to `src/*/kotlin/`**, the template's layout. No code changed.
- **Kept on purpose, unlike the template:** `minSdk` 26 (Android 8.0) instead of 31 (raised to 30 on 2026-12-23, see above). Also kept: the ktlint settings in `.editorconfig` (140 columns), `build.bat`, six languages instead of two, and the existing `docs/` set.


## Snooze instead of cancel or Do Not Disturb

**Decision:** use `NotificationListenerService.snoozeNotification` rather than `cancelNotification` or an interruption filter.

- Cancelling is destructive: the notification and its actions are gone for good.
- Do Not Disturb only suppresses sound and peeking; the shade still fills up.
- Snoozing hides the notification and lets the system repost it intact, with its original actions and content.

**Trade-off:** the platform has no "snooze until further notice" and no public unsnooze. Snoozer works around both:
- It snoozes for 7 days and re-snoozes anything that resurfaces.
- It "unsnoozes" by re-snoozing each key for 1 second.

This forces it to persist the keys it snoozed (`snoozed_keys`) so a restore still works after process death.

## Never snooze non-clearable notifications

`shouldSnooze` skips anything with `isClearable == false`: calls, alarms, media, navigation and foreground services. Hiding those can hide critical controls, and the system often refuses anyway. Snoozer's own notifications are skipped so the indicator can't hide itself.

## One switch, many writers

Every surface (app, tile, shortcut, Tasker, indicator action, Bedtime) writes a single DataStore boolean. Only the listener acts on it.

- **Discarded alternative:** having the tile, shortcut or receiver call into the listener directly. That would fail whenever the listener is unbound, and it would duplicate the snooze/restore logic per surface.
- **Benefit:** surfaces work without the UI, and conflicting inputs resolve to the last write.

## DataStore, not Room or SharedPreferences

The state is a handful of flags and one string set. DataStore gives atomic `edit` transactions (needed for toggle and the Bedtime ownership rules) and a `Flow` API without a database schema. SharedPreferences lacks safe read-modify-write, and Room would be oversized.

## No foreground service

The listener service is kept alive by the system as long as notification access is granted, so Snoozer needs no background service of its own.

- The persistent indicator is a plain ongoing notification. On Android 14+ users can swipe it away; the listener reposts it after 400 ms while snoozing.
- The tile is declared `TOGGLEABLE_TILE` but deliberately **not** `ACTIVE_TILE`. The system then queries fresh state each time Quick Settings opens, so no service has to push updates.

## Tasker plug-in instead of built-in schedules

Snoozer has no triggers, schedules or location rules. It exposes Snooze, Unsnooze and Toggle through the Locale plug-in contract, which Tasker, MacroDroid and Automate all support. This avoids background work and permissions in Snoozer, and leaves scheduling to apps built for it.

Command ids (`snooze`, `unsnooze`, `toggle`) are stored inside users' Tasker tasks and must never change. `TaskerContractTest` enforces this.

## Optional system mode, configured by the user

On Android 15+ Snoozer can own one `AutomaticZenRule` and activate it while snoozing.

- It is created with Android's defaults and no device effects of its own. Android's default for a new mode is priority interruptions only: starred contacts and repeat callers get through, other calls don't ring (corrected 2026-12-29; the Mode page says so). Users choose effects (dim wallpaper, dark theme, who may interrupt) in **Settings › Modes**, so Snoozer never fights their configuration.
- It is created with `setManualInvocationAllowed(false)` so Snoozer stays the only thing that turns it on.
- Only the name is managed from the app.
- The condition id `snoozer://mode/dim` and the preference key `dim_enabled` are leftovers from an earlier "dim" feature. They are kept so existing rules and settings keep working.
- State is written only when it changes. Every write alters the zen configuration and wakes automation apps that watch it.

## Follow Bedtime via `dumpsys --proto`

Android exposes no API for "which mode is active" to third-party apps. The only reliable source found is the notification service dump. Reading it needs `DUMP` and `PACKAGE_USAGE_STATS`, which only adb can grant.

- **Parsing:** a tiny hand-written protobuf reader (`ProtoReader`) instead of the protobuf library or generated classes. Only two field numbers are needed, and it keeps the APK small.
- **Detection:** the parser only looks inside `ZenModeProto.enabled_active_conditions` for the `winddown` marker. Notifications live in a different top-level field, so Bedtime's own "Bedtime is on" notification can't cause a false positive. This is covered by tests.
- **Unexpected layouts:** reported as **Unreadable** rather than guessed. The feature is marked experimental and only tested on Pixels.
- **Change detection:** event-driven (policy broadcasts plus `SCREEN_ON`) with a double reading, instead of polling.
- **Ownership:** a snooze started by Bedtime is only undone by Bedtime ending, and any manual change takes ownership away from it.

## Privacy by construction

There is no `INTERNET` permission and no analytics SDK. Backups and device transfers copy only the settings (see "Settings are backed up" above). `dependenciesInfo.includeInApk = false` drops the Google Play dependency blob. Notification content is never read; only the posting app's label is read, for the optional toast.

## Release signing only in CI

Signed APKs come only from GitHub Actions:

- **Signing key:** `keystore.properties` is written at build time from secrets and never committed.
- **Versioning:** versions come from tags (`major × 10000 + minor × 100 + patch`), so version codes always increase with semver.
- **Secret decoding:** `scripts/decode_keystore.py` tolerates common copy-paste damage (line breaks, quotes, URL-safe alphabet, double encoding) and reports what's wrong without printing the secret, because a broken secret was the most common release failure.

## Navigation without a library

Three screens don't justify Navigation Compose. A saveable enum back stack plus `AnimatedContent` handles transitions, back and deep links (tile, shortcut and mode settings route via an intent extra or the `AUTOMATIC_ZEN_RULE` action).
