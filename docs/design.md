# Design of Snoozer

This app's own design choices. They apply to this app only (see CLAUDE.md, "Decisions stay in this repository"). Everything not covered here follows Material 3 (the material-design-3-ui skill).

- Seed `#3E7BDA` (blue), tertiary from the icon's teal (`#22C3B4`).
- Signature element: the home screen toggle, a cookie shape that morphs into a soft clover while
  snoozing, with a slow glow behind it. Both are Material's own shapes (`MaterialShapes.Cookie9Sided`
  and `MaterialShapes.Clover8Leaf`); Material's `Flower` was tried and looked too spiky.
  It is flat: `secondaryContainer` when off, `primary` while snoozing. No shadow, because color and
  shape already set it apart (grey with a shadow looked muddy, and grey without one looked disabled).
- The toggle never moves when tapped: the status text under it keeps room for its longest version.
  The label and that text fade through, so old and new are never on top of each other.
- In dark theme the glow is at 60% strength, so the status text keeps a contrast of at least 4.5:1.
- Motion: springs come from the theme (`MaterialTheme.motionScheme`, Material's expressive set).
  Hand-set times are only for the slow glow, breathing and turning, and for the fades in `Motion.kt`.
  Going between screens is Material's shared axis; each screen keeps its scroll position.
- The launcher icon is the toggle's nine-lobed cookie (teal to blue to indigo) with a white bell
  and a Z cut into it, on white; the shortcut shows the same icon. The status bar, Quick
  Settings tile and Do Not Disturb mode use the bare bell with the Z, without the cookie.
- Setup needed (no notification access): the toggle stays in the middle, disabled, with
  "Notification access needed" under it and an "Allow access" button that opens the guide.
  No banner on top. Snoozer has no lists, so it has no `EmptyState.kt`, `Skeleton.kt` or
  `Reorder.kt`.
- Grouped look: settings rows sit on tiles in `surfaceContainer` on the lighter page (`surface`).
  A group has 20dp outer corners, 4dp corners between its tiles, 2dp gaps and 16dp side margins,
  and never a divider line. Row titles are `titleMedium`; switches show a check when on.
  Rows that do something are Material's segmented list items (`TileButton`): same shape and colour
  at rest, their corners round to 16dp while pressed.
- Buttons and icon buttons morph their shape while pressed (`ButtonDefaults.shapes()`,
  `IconButtonDefaults.shapes()`). Icon-only buttons (Back, the cogwheel) show their name in a
  plain tooltip on long press.
  The pieces are in `ui/theme/Tiles.kt`, `TopBars.kt` and `SettingsKit.kt`.
- Screen titles are bold: `titleLarge` is SemiBold in the theme (the home screen's top bar and
  status line). Settings pages and the notification access guide have a large bold title that
  shrinks into the bar on scroll, and their Back arrow sits in a round tonal container. Other
  top-bar icons (the cogwheel) stay plain. That bar is Material's flexible large one (120dp), and on
  a wide window its arrow and title line up with the centered content (`readableBarInsets`).
- A word too long for its line (German, large text) gets a hyphen, set once in the theme's type.
- Settings is a short list of six rows, each with an icon, in three groups without labels:
  While snoozing, Mode, Follow Bedtime / Shortcuts, Tasker plugin / Appearance. Under it the app
  name and version. Each row opens a page with the settings of that subject and shows that page's
  state under its name: While snoozing "Off" or "1 of 2 on", Mode and Follow Bedtime "On" or
  "Off", Appearance the theme. Shortcuts and Tasker plugin have no single state, so no subtext.
  The two switches on While snoozing have no subtext either: their labels are enough.
- The Mode page is about one switch, so that switch is the page's one stand-out element: a pill
  in `primaryContainer` at the top. When Do Not Disturb access is missing, a notice in
  `errorContainer` under it says so and opens the system setting. No other page has a pill.
- The theme is chosen with three connected buttons (System, Light, Dark), not chips or a dropdown.
- Banners and callouts (the "experimental" note, the guide's cards) have the 20dp group corner.
  The "Switch greyed out?" card in the guide has the tile colour. The choices on the Tasker action
  screen are segmented list items, the chosen one in `secondaryContainer`.
- Illustrations: only where a page sets up something outside the app that the page can't show.
  The Shortcuts page opens with a drawing of Android's Quick Settings with the Snooze tile
  (`ui/theme/QuickSettingsIllustration.kt`, on a 20dp `surfaceContainer` card, drawn with the
  theme's colour roles, hidden from screen readers). No other page has one: the empty states keep
  their icon, and Tasker's own screens aren't drawn.
- A longer explanation under a group is footer text with the info icon above it
  (`ui/theme/SettingsInfo.kt`), as on the Mode page.
- Where connected buttons get less than 112dp each (scaled with the text size: a three-way choice with large text), they use 8dp side padding and the chosen one shows only its fill, without the check, so a word never breaks in the middle ("Syst-em" before 2026-12-05).
