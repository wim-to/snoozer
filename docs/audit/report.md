# Full audit of Snoozer, 2026-12-23 (third round)

Areas: bugs, every screen, Android code, architecture, security, performance. The list with
evidence is in `findings.md`, the numbers in `baseline.md`, the threat model in `threat-model.md`.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 2 | 1 | 1 |
| Medium | 4 | 4 | 0 |
| Low | 7 | 3 | 4 |

# Proposal: Android 8, 9 and 10 (S-17)

Snoozer brings notifications back by snoozing them again for one second. Android 8 to 10 only
look among the visible notifications for that call, so there it does nothing and everything stays
hidden until the 7 days end. No public call does better on those versions. Choices:
1. Raise the minimum to Android 11 (people on older phones keep the version they have).
2. On Android 8 to 10 snooze for a shorter time, such as one hour, and snooze again while the
   switch is on: unsnoozing then takes at most that long.
3. Leave it and say so in the user guide.
Recommended: 1, unless someone is known to use it on an older phone.

**Decided 2026-12-23:** the owner chose 1. `minSdk` is now 30 (Android 11), in a follow-up pull request.

# Verified sound

- Backup holds only the settings; the switch and the list of snoozed notifications stay on the phone.
- No notification text is stored or logged.
- Tasker bundles, the `dumpsys` parser and saved screens handle malformed input.
- Pending intents are immutable; internal components are not exported.
- 25 scenes in 6 variants (light, dark, German at 200% text, landscape, tablet, Dutch) were drawn; apart from S-22 and S-27 they are clean.
- Android's limit of 500 snoozed notifications is handled: a refused snooze is not remembered.

# Residual risks

- Nothing ran on a phone or emulator. S-16 is fixed from reading Android's source; the restart
  case has to be tried on a phone (steps in the pull request).
- The hostile review of the fix was done by the same session that wrote it: the separate
  reviewers were not available at that point.
- Follow Bedtime reads an undocumented Android format and may break with an Android update.
- Only on GitHub, not checkable from here: branch protection, and whether the signing secrets can be moved into an Environment that needs approval.
