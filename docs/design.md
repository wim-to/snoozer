# Design of Snoozer

This app's own design choices. They apply to this app only (see CLAUDE.md, "Decisions stay in this repository"). Everything not covered here follows Material 3 (the material-design-3-ui skill).

- Seed `#3E7BDA` (blue), tertiary from the icon's teal (`#22C3B4`).
- Signature element: the home screen toggle, a cookie shape that morphs into a flower while
  snoozing, with a slow glow behind it.
- The launcher icon is the toggle's nine-lobed cookie (teal to blue to indigo) with a white bell
  and a Z cut into it, on white; the shortcut shows the same icon. The status bar, Quick
  Settings tile and Do Not Disturb mode use the bare bell with the Z, without the cookie.
- Setup needed (no notification access): the toggle stays in the middle, disabled, with
  "Notification access needed" under it and an "Allow access" button that opens the guide.
  No banner on top. Snoozer has no lists, so it has no `EmptyState.kt`, `Skeleton.kt` or
  `Reorder.kt`.
