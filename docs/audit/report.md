# Full audit of Snoozer, 2026-12-29 (fourteenth round, with a check of the design)

By four other new reviewers. **Nothing Critical or High: two clean rounds in a row, so the rounds stop here.** Four Medium: three fixed,
one open (S-106, the same limit as S-67). See `findings.md` (S-105 to S-118). Every screen was drawn again. Nothing ran on a phone.

**Proposal for S-106 and S-67:** decide by what Android really holds instead of by the remembered keys, also when the screen turns on,
and store until when each key counts. It takes some 500 notifications within a week, and it changes what is stored.

# Full audit of Snoozer, 2026-12-29 (thirteenth round, with a check of the design)

By four new reviewers, after the Material 3 check of the same day. This time every screen was drawn: light, dark, on its side, tablet,
large text and six languages, plus frames of the animations. **Nothing Critical or High.** Two Medium: one fixed, one is S-67 again.
Most Low ones are fixed. See `findings.md` (S-93 to S-104). Nothing ran on a phone.

# Full audit of Snoozer, 2026-12-29 (twelfth round)

By four other new reviewers. **Nothing Critical or High: two clean rounds in a row, so the rounds stop here.** Six Medium: four fixed, one
documented because it is Android's own limit, one left as a proposal. See `findings.md` (S-84 to S-92). Nothing ran on a phone.

**Proposal for S-67:** store until when each remembered key can still count for Android's limit. It takes a restart plus some 500
different notifications within a week. It changes what is stored, and two earlier attempts at a simpler rule made things worse, so it is not done here.

# Full audit of Snoozer, 2026-12-29 (eleventh round)

The first of a new series, after version 1.11.3, by four new reviewers. **Nothing Critical or High.** Four Medium, all fixed; of the
Low ones the simple ones are fixed. See `findings.md` (S-69 to S-83). Residual risk: nothing ran on a phone, and the screens were
read, not drawn: this session can't download the Android SDK. Tests and lint ran on GitHub. Semgrep's rules and OSV's service are blocked here.

# Full audit of Snoozer, 2026-12-28 (tenth round)

By another new reviewer. **Nothing Critical or High: two clean rounds in a row, so the rounds stop here.** One Medium (S-66), made by the
fix of S-64 and never released: fixed. Two Low about the same limit stay open (S-67, S-68). Residual risk: nothing ran on a phone.

# Full audit of Snoozer, 2026-12-28 (ninth round)

By another new reviewer, after the eighth round's fix. **Nothing Critical or High: the first clean round of this series.** One Medium
(S-64) and one Low (S-65), both fixed; see `findings.md`.

# Full audit of Snoozer, 2026-12-28 (eighth round)

By another new reviewer, who took Android's own code for versions 11 to 17 apart. One High: the fix of round 7 for S-62 was
wrong and made large groups disappear on Android 11 to 14. It was never released and is replaced. The count of clean rounds
starts again. Nothing else was found.

# Full audit of Snoozer, 2026-12-27 (seventh round)

The first of a new series of rounds, by a reviewer who had not seen the earlier findings. One High, so the count of clean
rounds starts again.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 1 | 1 | 0 |
| Medium | 0 | 0 | 0 |
| Low | 1 | 1 | 0 |

The list is in `findings.md` (S-62, S-63). Residual risk: nothing ran on a phone.

# Full audit of Snoozer, 2026-12-23 (sixth round)

The second round in a row without anything Critical or High, so the rounds stop here.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 0 | 0 | 0 |
| Medium | 2 | 2 | 0 |
| Low | 9 | 5 | 4 |

The list is in `findings.md` (S-51 to S-61). S-1, S-25 and S-44 stay open from earlier rounds.

Residual risk: nothing ran on a phone or emulator. S-51 has to be tried with an app that has more
than 50 notifications.

# Full audit of Snoozer, 2026-12-23 (fifth round)

The first of the rounds that go on until two in a row find nothing Critical or High.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 0 | 0 | 0 |
| Medium | 2 | 2 | 0 |
| Low | 3 | 3 | 0 |

Proposal for S-1 (any app can switch snoozing on through the Tasker action): always show the
persistent notification when another app switched snoozing on. Not done: it changes what the
owner sees.

Residual risk: nothing ran on a phone or emulator. S-46 has to be tried with a real call or player.

# Full audit of Snoozer, 2026-12-23 (fourth round)

Areas: bugs, every screen, Android code, architecture, security, performance, with extra attention
for the fix of the third round. The list with evidence is in `findings.md`, the numbers in
`baseline.md`, the threat model in `threat-model.md`.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 2 | 2 | 0 |
| Medium | 6 | 5 | 1 |
| Low | 9 | 6 | 3 |

**The third round's fix (S-16)** is right about Android, and waiting is the right design. It had
gaps: groups (S-29), a quiet phone (S-33) and an Android that can't answer (S-34).

# Proposal: the limit after a phone restart (S-44)

Snoozer can't see how many older snoozes Android still counts. It could estimate them by storing
when each notification was snoozed, which changes what is stored. Recommended: leave it, because
it takes hundreds of different notifications in one week with a restart in between. Counting the
remembered keys instead was tried in the sixth round and dropped: after weeks of snoozing it would
stop snoozing for no reason.

# Open for the owner

- **Release runs with `none`** build an APK signed with the real key from any branch (S-25). In
  GitHub: Settings, Environments, create one for releases that needs approval, move the signing
  secrets there; and protect `main` and the version tags.
- **Any app can switch snoozing on through the Tasker action** (S-1, unchanged).

Two separate reviewers checked the fixes; their remarks were fixed or are listed below.

# Verified sound

- Backup holds only the settings; the switch and the list of snoozed notifications stay on the phone.
- No notification text is stored or logged; no secrets in the whole git history (gitleaks).
- Tasker bundles, the `dumpsys` parser and saved screens handle malformed input.
- Pending intents are immutable; internal components are not exported.

# Residual risks

- Nothing ran on a phone or emulator. S-29 to S-33 are fixed from reading Android's source; the
  steps to try them are in the pull request.
- An ordinary message notification that its app later turns into a call under the same id stays
  hidden until Snoozer next looks (see below): Android tells nobody about updates to a snoozed
  notification.
- A call or player that Android hides with its group (up to early Android 14, or when both arrive in the
  same instant) stays hidden until Snoozer next looks: 2 seconds after it snoozes something of a
  group, or when the screen turns on. With the screen on and nothing else arriving, that can last.
- A message you snoozed by hand comes back early when Snoozer also snoozed something of the same
  group: Android doesn't say who snoozed what.
- Follow Bedtime reads an undocumented Android format and may break with an Android update.
- Known vulnerabilities in dependencies were not checked: the services for it are blocked here.
