# Project Progress

## Current status — Backend follow-up for Draft PR#4 (2026-12-04)

Merged main baseline `2f42bf7def6490a4c8a113ccffccf4f511956878` includes the Phase5 CSRF fix through PR#3. Frontend Draft PR#4 head `a0da1a1c3ca502ac0339ab0abe37fe0f21a868ce` is separate teammate work. Frontend PR CI46862385970 passed. Backend PR CI46862385856 failed before compile/tests at quiet wget downloading Maven3.10.2; exact HTTP/network cause was not recorded. Same-head backend push46862376045 passed171 backend tests,3 Python tests,60 contracts and coverage; current cold ZIP download and pinned SHA-256 also succeeded. No evidence that a version downgrade is needed.

Owner explicitly authorizes this focused backend fix, commit and push on feature/matching-engine. Restore approved AC-71/docs08 `409 ACCOUNT_HAS_OPEN_WORK` for OPEN-trip OR Pending/Active-booking blockers; retain self/last-active Administrator `409 INVALID_STATE` and existing atomic write guard. Exact-code/no-write HTTP and domain assertions added, no frontend source changes. Separate Maven bootstrap/cache verifies the unchanged distribution SHA-256 and bounds retries to3 transient download attempts,1s/2s backoff; builds/tests are never retried automatically. Local exit PASS: all171 original backend tests (73 unit/architecture+98 MySQL),0 failures/errors/skips; bootstrap Python9/9 and demo3/3; contracts60/60; domain+matching692/707=97.88% (domain98.77%,matching96.22%). Real cold/cache-hit checks and affected UML syntax/SVG/PNG visual checks PASS. Initial run failed because Docker Desktop was stopped; its infrastructure-failure summary is preserved, then Docker readiness was verified before an explicit clean regression. Historical reports/frontend/migrations/write guard preserved. This is the local pre-publication snapshot; exact-new-head remote CI must be observed separately after the authorized push. Evidence: tests/reports/phase5-ci-admin-contract/REPORT.md. No main merge/deployment or later-phase implementation.

## Historical Phase5 blocking CI fix (2026-11-28)

Published independent-review patch: `3214d0e98effeb1b4b6015fa797a7ac5f36a9e4f` on feature/matching-engine, PR#1 targeting main. [Push Actions46158313903](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46158313903) passed; [PR Actions46158688938](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46158688938) failed at AdminSafetyHttpIT line85 (expected200/actual403,93 integration tests/1failure). Connector artifact metadata verifies both runs have this same head SHA. Phase5 remains blocked for merge pending fix verification and successful exact-new-head remote checks.

Confirmed mechanism: concurrent first CSRF GETs after login clears the old token can generate competing session tokens. Deterministic test-only repository rendezvous + original CsrfFilter/AccessDeniedHandler reproduces authenticated ROLE_ADMINISTRATOR/InvalidCsrfTokenException403 with both MockHttpSession and real Tomcat/MySQL; sequential post-login initialization gives200/200. Original CI lacks inner-exception diagnostics; do not claim a retrospective captured trace. Fix pre-acquires authenticated CSRF before readiness/start barriers and passes it to both concurrent POSTs. Target/actor/count/self-denial assertions are explicit; missing/invalid CSRF remains403 and existing security/domain/write guard is unchanged. Frontend single-flight initialization documented; production synchronization evaluated and deferred for arbitrary-bootstrap-client support, no frontend source change.

Final local verification: PASS — exact target20/20 independent Maven/MySQL iterations,0 failures and0 test retries; `python3 scripts/backend.py clean verify` passed73 unit/architecture +98 integration =171 tests,0 failures/errors/skips. All166 original identities preserved +5 diagnostic/control regressions. Python demo tests3/3 and contracts60/60 PASS. JaCoCo domain+matching692/707=97.88% (domain98.77%,matching96.22%); existing booking/admin concurrency tests PASS.356 protected production/frontend/UML/historical-report files byte-identical to baseline. Evidence/report: tests/reports/phase5-csrf-ci-incident/REPORT.md. Focused fix commit prepared after gates; remote fix CI not yet run/not pushed. No merge/Phase6/deployment; full-search latency/provider capacity remain Phase7–8 verification without public OSRM load tests.

## Phase5 independent-review verification snapshot (before publication)

Phase5 reviewed commit `87b8f29ea8b33cff97b3ca562161dcfbdc66f09e` is committed/pushed on feature/matching-engine. [Remote Actions46020869218](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46020869218) completed successfully, including build/unit/MySQL/architecture and report upload; connector verified job140579888708 and artifact15208396687 associated with this exact head SHA. Independent-review fixes are COMPLETE with local gates PASS:166 backend tests (all157 originals +9 additions),3 Python tests,60 contract checks,692/707 domain+matching lines97.88%, all18 UML syntax checks and3 affected rendered/visual checks. Owner explicitly authorized agent commit/push on2026-11-28; publication/new-head CI is tracked in Git/Actions separately from this verification snapshot. User-approved extension prevents own/last ACTIVE Administrator suspension atomically. Actual isolated CLI/Compose seed passed and reseed was refused without overwrite; test containers stopped with own demo volume retained. Demo seed/handoff/exit evidence is recorded under tests/reports/phase5-independent-review; original milestone reports remain historical and unchanged.

Full-search latency/provider capacity: PENDING Phase7–8 with controlled/provisioned/permitted provider; no public OSRM load test or fabricated timings. No frontend edits/Phase6/deployment/merge.

## Phase5 historical milestone evidence (2026-11-27)

Phase 5 milestones 5.0–5.9 are authorized by the user's Phase 4 Review Approval & Phase 5 Authorization. Reviewed baseline: 6217dfc29c87543faaa6045806553a90eda11f24; clean working tree confirmed, branch feature/matching-engine created from that exact commit. Phase 4 approval is conditional on ISSUE-01 correction. Frontend belongs to a teammate; no frontend implementation changes, no independent shared contract changes. Phase 6, full Phase 8 experiments and deployment remain unauthorized.

| Phase 5 milestone | Current status | Evidence |
|---|---|---|
| 5.0 | COMPLETE: ISSUE-01, replay semantics, readable touched methods, native Compose selection, CI artifacts;53 unit +56 MySQL integration;51 contract checks passed | tests/reports/milestone-5.0/REPORT.md |
| 5.1 | COMPLETE: owned OPEN request, complete SQL-filtered/batched candidates, shared DD-08 schedule predicate;53 unit +61 MySQL tests;25-candidate bounded-query regression passed | tests/reports/milestone-5.1/REPORT.md |
| 5.2 | COMPLETE: bounded OSRM HTTP adapter + finite FIXTURE mode;61 unit +61 MySQL tests;51 contract checks; permitted LIVE Berlin smoke passed, generic car only | tests/reports/milestone-5.2/REPORT.md |
| 5.3 | COMPLETE: stateless polymorphic strategies, DECIMAL128/DR-07/unrounded ranking;66 unit +61 MySQL tests; domain+matching coverage98.7% | tests/reports/milestone-5.3/REPORT.md |
| 5.4 | COMPLETE — MatchingEngine orchestration, stale refresh and failure isolation | [report](tests/reports/milestone-5.4/REPORT.md) |
| 5.5 | COMPLETE — approved matching/route APIs, signed quotes, privacy/rate limits;53 contract checks | tests/reports/milestone-5.5/REPORT.md |
| 5.6 | COMPLETE — public quote→delivery with MySQL/FIXTURE/controlled HTTP and permitted LIVE journey passed | tests/reports/milestone-5.6/REPORT.md |
| 5.7 | COMPLETE — scoped Impact, V4 baselines, null/negative/source coverage; raw UTC calendar defect fixed;55 contract checks | tests/reports/milestone-5.7/REPORT.md |
| 5.8 | COMPLETE — dedicated Admin APIs/privacy; atomic suspend/reactivate and real MySQL races;60 contract checks | tests/reports/milestone-5.8/REPORT.md |
| 5.9 | COMPLETE —157 tests,60 contracts,97.86% domain/matching,18 UML syntax/7 renders, corrected LIVE raw UTC journey; frontend notified via authorized private channel | tests/reports/milestone-5.9/REPORT.md |

## Phase 4 historical verification

Phase 0–3, DR-07–12, DD-01–09 and sequential Phase 4 milestones were explicitly approved on 2026-11-27 Asia/Bangkok. Phase 4 is COMPLETE within its approved backend/test-double scope after milestone 4.8 exit validation; At the Phase4 exit, later phases were not yet authorized; Phase5 authorization/completion is recorded above. Phase6/deployment remain unauthorized.

| Milestone | Actual status | Evidence |
|---|---|---|
| 4.0 | COMPLETE: TC-01–12, privacy/DTO/arithmetic/time/version/quote/route schema contracts; unchanged original FR/NFR/BR/US/UC/AC rows and IDs; six custom skills restored/read; 18/18 UML syntax/render/visual checks | tests/reports/milestone-4.0/REPORT.md |
| 4.1 | COMPLETE: checksummed Wrapper/Maven 3.10.2, enforced Java 21, executable Boot 4.1.3 foundation, Compose/env/launcher/CI; build passed; initially no tests | tests/reports/milestone-4.1/REPORT.md |
| 4.2 | COMPLETE persistence foundation: V1 guard/core, V2 booking/events/active keys, transaction adapter; 2 unit + 11 real MySQL tests passed; feature JPA mappings validated with owning milestones | tests/reports/milestone-4.2/REPORT.md |
| 4.3 | COMPLETE: FR-01–04, AC-01–06/11; account/JPA/BCrypt/session/CSRF/RBAC/current-status/privacy/error/opt-in admin bootstrap; final run 31 unit + 20 real MySQL integration tests passed, no skips; current 9-class domain 89/89 lines | tests/reports/milestone-4.3/REPORT.md |
| 4.4 | COMPLETE core resource foundation: owner APIs/JPA/domain/revisions/DD-08 schedule; 40 unit + 27 real MySQL tests passed; current domain 100.0% lines; cross-booking guards and persisted expiry completed with 4.6/4.7 | tests/reports/milestone-4.4/REPORT.md |
| 4.5 | COMPLETE validation/ETA/cost/route contracts+codec/HMAC; 47 unit + 27 MySQL regression tests passed; current domain 100.0% lines; route metrics explicit doubles only | tests/reports/milestone-4.5/REPORT.md |
| 4.6 | COMPLETE Booking submit/review/cancel, immutable snapshots/privacy, guard/atomic events; 51 unit + 38 MySQL tests passed; concurrency/rollback/release-once; current domain 99.69% | tests/reports/milestone-4.6/REPORT.md |
| 4.7 | COMPLETE tracking/history/command+worker expiry; 53 unit + 46 MySQL tests passed; scheduled trigger retry/pickup-cancel/expiry-accept verified | tests/reports/milestone-4.7/REPORT.md |
| 4.8 | COMPLETE: final clean build, 53 unit/architecture + 49 real MySQL integration tests; 0 failures/errors/skips; domain 321/322 lines (99.69%); 32 API operations, 51 contract/privacy checks, 18 UML syntax/SVG checks; packaged JAR smoke passed; raw UTC audit regression fixed | tests/reports/milestone-4.8/REPORT.md |

Project-local ARM64 Temurin 21.0.13.1+2, Maven 3.10.2, PlantUML 1.2026.10 and static Graphviz 16.1.2 verified; existing system installations unchanged. Docker Desktop 29.7.2 linux/aarch64 and Compose 5.4.0 available. Pinned MySQL image tag 8.4.13.1 has ARM64 manifest and reports native server banner 8.4.13. Development MySQL Healthy, localhost:13306; tests use isolated containers. Initial download timeout/transitive-repository authentication warning resolved by successful retry/Central-only mirror.

Historical Phase4 verification distinguishes real MySQL/HTTP, mocks for transaction-retry/isolated unit cases, structural schema examples and not-yet-verified features. Matching, live routing/truck suitability, production HTTPS/load, UI/usability and analytics baselines remain unverified. No application code was generated before 4.0 contract gate completion. RTM: docs/13-PHASE4-TRACEABILITY.md.

Phase 4 exit: 102 tests passed, domain >=80% gate passed, RTM updated for all 44 Phase 4 AC targets. Real infrastructure, explicit routing doubles and unverified external/production/UI work are distinguished in milestone-4.8/REPORT.md. Exit review found a raw JDBC audit DATETIME timezone defect masked by API round-trip; explicit UTC LocalDateTime persistence and raw MySQL/microsecond history assertions now pass. Original 250 requirement rows and all identifier sets are preserved. Current implementation guide: docs/14-PHASE4-IMPLEMENTATION.md. No Phase 5 implementation, public quote endpoint, live OSRM, React, commit/push or deployment. Await separate user instruction/approval for the next phase.

Phase5 exit: complete and ready for independent review; frontend handoff sent through the authorized private channel with sending status cleared (read acknowledgment not claimed). The owner subsequently committed/pushed Phase5 as87b8f29 with passing remote run46020869218; main has not been merged by the agent. Per-file owner Git commands: tests/reports/milestone-5.9/GIT-COMMANDS.md. Stop before Phase6/Phase8/deployment.

Independent-review patch exit (2026-11-28): PASS local. Exact original157 identities/source files and historical reports preserved. Existing write guard/migrations/frontend unchanged. New self/last-active admin policy is an explicitly authorized extension, not an unnoticed old requirement. Actual final commands/results/limits/files: tests/reports/phase5-independent-review/REPORT.md; concrete owner staging/commit/push and main-target draft PR plan are prepared. New remote workflow (including Python/script/schema checks) must be verified against the published new head; no automatic merge/Phase6/deployment.

Publication authorization2026-11-28: owner explicitly requested agent commit and push on feature/matching-engine using the existing Git identity (VWINDQ). This supersedes earlier owner-self-commit instructions for this patch only. No PR creation, main merge or deployment is authorized by that request. Commit/CI identifiers are observable in Git/Actions after publication; prior verification reports remain evidence of their recorded runs.

## Phase 6 frontend authorization — 2026-11-28

ผู้ใช้อนุมัติ Phase 6 บน `feature/frontend` จาก baseline `2f42bf7def6490a4c8a113ccffccf4f511956878` ข้อนี้มีผลเหนือสถานะ Phase 6 ในบันทึกเดิม ให้ทำตาม milestone และ gate ที่ระบุใน [Phase 6 readiness](docs/ui/00-PHASE6-READINESS.md) Phase 7–10 รออนุมัติแยก

Milestone 6.0 readiness เสร็จและ 6.1 foundation พร้อมทดสอบ. Milestone 6.2 มี account UI, generated API types และ isolated CSRF tests ผลจริงและ blocker อยู่ใน [frontend checkpoint report](frontend/reports/phase6/REPORT.md).

2026-12-01: Windows demo ใช้ OpenJDK 21 และ MySQL 8.4 แบบแยกใน worktree. Health check ผ่าน และ real browser authentication/CSRF gate ผ่าน (รวม concurrent writes) ดูหลักฐานใน frontend/reports/phase6/REPORT.md

2026-12-01: Milestone 6.3 Carrier PG-04–08 implemented and verified against isolated real demo backend with FIXTURE routing. See [Carrier checkpoint](frontend/reports/phase6/carrier/REPORT.md). Milestone 6.4 not started.

2026-12-02: Milestone 6.4 Shipper PG-09–11 implemented. Playwright regression 8/8 with real demo backend and FIXTURE routing. See [Shipper checkpoint](frontend/reports/phase6/shipper/REPORT.md). Milestone 6.5 not started.

2026-12-02: Milestone 6.5 PG-12–14 implemented. Playwright Chrome regression 9/9 with real demo backend, including stale quote recovery, role privacy and full FIXTURE booking timeline. See [Booking checkpoint](frontend/reports/phase6/bookings/REPORT.md).

2026-12-02: Milestone 6.6 PG-15–17 implemented and verified on the local Spring Boot/MySQL demo. Chrome regression 11/11. See [Impact/Admin checkpoint](frontend/reports/phase6/impact-admin/REPORT.md).

2026-12-02: Milestone 6.7 refined responsive layouts, keyboard focus and map/matching fallback. PG-01–17 representative views checked at 375/768/1440 in Chrome. Demo regression 11/11. See [Responsive and accessibility checkpoint](frontend/reports/phase6/responsive-accessibility/REPORT.md).

2026-12-02: Phase 6 frontend handoff verified locally. Chrome with Spring Boot/MySQL FIXTURE 11/11, Vitest 7/7, lint/typecheck/build passed. Checked PG-01–17, 41 typed application operations plus health probe, and PENDING booking cancellation through the UI. See [Phase 6 completion report](frontend/reports/phase6/completion/REPORT.md). Phase 7–10 await separate approval.
