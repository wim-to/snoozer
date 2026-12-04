Full audit of Snoozer, 2026-12-04. Areas: functional bugs, visual bugs, architecture, account and data security.

# Counts

| Severity | Found | Fixed | Open or proposal |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 0 | 0 | 0 |
| Medium | 1 | 0 | 1 |
| Low | 5 | 0 | 5 |

# Findings

Details of each finding (what happens, how it is reached, evidence) are in `docs/audit/findings.md`.

| Id | Title | Severity | Evidence | Status | Note |
| --- | --- | --- | --- | --- | --- |
| S-1 | Any app can turn snoozing on (hides clearable notifications up to 7 days) | Medium | CONFIRMED | **PROPOSAL** | see proposals |
| S-2 | Tasker path skips NotificationAccess.isGranted check | Low | CONFIRMED | **OPEN** | Low: not fixed in this audit |
| S-3 | Deleted Mode is recreated on every resume while on | Low | SUSPECTED | **OPEN** | Low: not fixed in this audit |
| S-4 | addSnoozedKey silently drops keys past 1000 | Low | SUSPECTED | **OPEN** | Low: not fixed in this audit |
| S-5 | dumpsys stderr not drained | Low | SUSPECTED | **OPEN** | Low: not fixed in this audit |
| S-6 | Tile and shortcut lack isLocked guard | Low | SUSPECTED | **OPEN** | Low: not fixed in this audit |

# Proposals

- **S-1, any app on the phone can turn snoozing on through the Tasker action.** The receiver has to be open for Tasker, and checks neither the sender nor a permission. Snoozing hides clearable notifications for up to 7 days, and the indicator is off by default. Proposed: a setting "Allow Tasker" that is off until you add the action in Tasker (the edit screen turns it on), or a per-install token stored in the Tasker action. Existing Tasker tasks would need opening once, so it is your call.

# Visual pass

Not done on a device: this repository's emulator workflow has no manual start, and adding one is a workflow change for the owner to decide. The code review of the screens found nothing to report.

# Verified sound

- Tasker bundle parsing catches RuntimeException.
- ProtoReader bounds checks.
- Backup rules include only backed_up_settings.
- String parity complete.
- takeSnoozedKeys is atomic; listener restore logic correct.
- Bedtime debounce.
- No alarms or DST logic exists.
- PendingIntents immutable; no secrets in history; workflows fine.

# Residual risks

Nothing was run on a device. Lock-screen behaviour of the tile and shortcut (S-6) was not checked.

# Gates, baseline and final

| Gate | Baseline | Final |
| --- | --- | --- |
| Script tests | 26 pass | 26 pass (untouched) |
| Android tests and lint | green on main (CI) | CI on this pull request |
