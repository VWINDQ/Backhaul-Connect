## Problem and behavior

Completes the approved Phase5 backend and closes independent-review Administrator lockout risks. Suspension rejects own/last ACTIVE Administrator atomically under the existing write guard, preserving BR54 work restrictions/current status/session rules. Adds MySQL concurrency regressions.

Adds an explicit, reproducible synthetic demo seed using a fresh local backhaul_demo_* schema, environment credentials, future schedules and actual finite FIXTURE matching/booking/impact examples. Refuses existing/remote/production targets; no automatic seed/reset, public seed endpoint or public OSRM load test. Updates current remote status, API/decisions/UML and all six frontend handoff points; preserves frontend source and historical reports.

## Validation

- 166 backend tests passed (73 unit/architecture,93 actual MySQL integration),0 failures/errors/skips; all157 original test identities/source files preserved,9 additions.
- 3/3 Python seed-script tests;60/60 contract checks;97.88% domain/matching line coverage.
- All18 UML syntax checks; affected03/05/16 rendered/visually checked.
- Actual isolated Compose/CLI seed passed; rerun refused without overwrite. No production data touched. Full evidence: tests/reports/phase5-independent-review/REPORT.md.

Reviewed baseline87b8f29 has successful Actions46020869218; this PR's new head needs its own remote CI/artifacts before merge consideration. No frontend/Phase6/deployment/auto-merge. Full-search latency/provider capacity remain pending Phase7–8 on permitted provisioned infrastructure; no fabricated performance/impact results.
