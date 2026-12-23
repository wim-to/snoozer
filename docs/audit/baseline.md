# Baseline: Snoozer, 2026-12-23 (sixth round)

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 85 pass | 88 pass |
| Android lint (debug) | 0 errors, 2 warnings ("newer version available") | the same |
| gitleaks, full history | no leaks | |
| zizmor (workflows) | traced, see S-25 | |
| Semgrep, OSV-Scanner | not run: blocked in this session | |

# Baseline: Snoozer, 2026-12-23 (fifth round)

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 78 pass | 85 pass |
| Android lint (debug) | 0 errors, 2 warnings ("newer version available") | the same |
| gitleaks, full history | no leaks | |
| zizmor (workflows) | traced, nothing reachable | |
| OSV-Scanner | not run: its service is blocked in this session | |

# Baseline: Snoozer, 2026-12-23 (fourth round)

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 61 pass | 78 pass |
| Android lint (debug) | 0 errors, 2 warnings ("newer version available") | the same |
| gitleaks, full history (153 commits) | no leaks | |
| zizmor (workflows) | 22 findings, traced | unchanged, see S-25 |
| Semgrep rule packs, OSV-Scanner | not run: blocked in this session | |

# Third round

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 54 pass | 62 pass |
| Android lint (debug and release) | 0 errors, 2 warnings ("newer version available") | the same |
| Script tests | 26 pass | 26 pass |
| gitleaks, git history (50 commits, shallow copy) | no leaks | |
| zizmor (workflows) | 22 findings, none High | see S-24, S-25 |
| Semgrep (Kotlin, Android and workflow rules) | 14 leads, none a finding beyond S-25 | |
| OSV-Scanner | not run: its service is blocked in this session | |
