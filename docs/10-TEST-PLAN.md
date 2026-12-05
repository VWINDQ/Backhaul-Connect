# Test & Evaluation Plan

> Owner-approved MVP exception2026-12-05: only NFR-20 human usability is WAIVED for MVP, not PASS. Original rows/targets below remain for historical traceability. NFR-18/19/21, functional/security/browser tests and all other criteria remain unchanged. See [waiver decision](11-DECISIONS.md) and [MVP scope overlay](../experiments/design/MVP-WAIVER.md).

Phase 3 approved verification design; no tests executed. AC-01–76 in 04 remain authoritative. Each milestone maps test files/results to AC IDs; record environment, dates, commands, pass/fail, coverage and known gaps.

| Suite | Coverage | Method |
|---|---|---|
| Account/authorization | AC-01–06,11,69–76; NFR-06–12 | Spring Security integration incl CSRF, logout, suspended session, role and object ownership |
| Vehicle/trip/request | AC-07–23 | domain unit and MySQL integration; concurrent overlapping trips; immutable fields; expiry boundary |
| Matching | AC-24–38 | JUnit parameterized fixture, weights, exact bounds, varying detour limits DR-07, tie-breaking, no eligible, partial errors |
| Route/quote | AC-39–43,54 | stub routing then controlled live check; ETA, fixed waypoint, rounding, quote signature/tamper/expiry and price change |
| Booking | AC-44–56 | Testcontainers MySQL; concurrent independent connections, barrier before accept, unique active keys, rollback injected midway, repeat cancel and request double submit |
| Tracking | AC-57–64 | valid/invalid transitions, actor, audit, terminal state and history |
| Impact | AC-65–68,73–75 | cohort boundaries, missing/negative estimates, optional original load, fixture provenance |
| UI/E2E | core role flows; NFR-18–21 | Playwright real backend + seeded MySQL, 375/768/1440 widths; keyboard and actual browser testing |
| Performance | NFR-01–05,25 | p95 API/matching, 500 candidates with ready route metrics, 20 concurrent users, 1000 trips/2000 requests; JaCoCo domain/matching >=80% |
| Design/doc | NFR-22–24,26 | dependency review, add strategy without editing engine, setup from README, UML/API/DB consistency |

Additional approved technical regression IDs (not new AC): DT-01 varying candidate detour limits (5/10 vs 10/50) must rank 5 first under Distance; DT-02 pending expiry vs accept race exactly one terminal or accepted outcome; DT-03 stale quote rejection committed even when HTTP 409; DT-04 route timeout leaves valid pending unchanged; DT-05 suspend OR blockers incl concurrent creation; DT-06 concurrent vehicle overlap; DT-07 token tampering and wrong actor; DT-08 current effective expiry in GET without write; DT-09 cancellation pending no capacity release; DT-10 reserved after departure not auto-expired; DT-11 no money/route fabricated; DT-12 match strategies concurrent different selection; DT-13 missing baseline returns N/A; DT-14 client cannot overwrite price/status; DT-15 generated unique key protects active request/trip even if app bug; DT-16 all competing pending requests reset/expire atomically; DT-17 redacted locations for unauthorized/pending users; DT-18 session status rechecked after suspension. Use deterministic Clock and seeded RNG; explicit fixture provider not live fallback.

Evaluation (Phase 8): First Feasible baseline vs Distance/Cost/Balanced on same request ordering, hard constraints, routes, capacity reservation policy and seed. Small 20/50, medium 100/250, large 500/1000 trips/requests; >=10 seeds per size if feasible as Phase 0 proposal; report actual completed runs. Separate computational timing with ready routes from live E2E. Record matches/denominator, detour, costs, capacity metrics, missing baseline coverage, estimated emissions (not measured actual). Report distributions and tradeoffs, no guarantee Balanced wins. Usability 10–15 proxy users proposed; ≥80% core task completion target, identify proxy users; no fabricated surveys. Phase 7/8 generate actual evidence under tests/reports, not this document.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).

## Phase 4 execution evidence

Actual backend verification is recorded by milestones 4.0–4.8 under tests/reports. Required local gate: `python3 scripts/backend.py clean verify` and `python3 scripts/validate-contract-artifacts.py` (Python jsonschema 4.25.1 locally). Tests use real MySQL 8.4 Testcontainers, actual Spring Security via MockMvc and selected random-port Tomcat HTTP; executable JAR is separately smoke-tested against development MySQL. Independent-request concurrency covers overlapping Trip creation, duplicate submit, simultaneous accept, pickup/cancel and expiry during routing. Fault injection proves whole-transaction rollback. Published OpenAPI/controller mappings, actual synthetic HTTP examples and private persisted snapshots are structurally validated; source/target hashes and UML visual review are recorded in 4.8. RTM distinguishes Phase 4 backend completion from deferred public matching, LIVE routing, UI, production load/HTTPS and experimental baselines. Never interpret FIXTURE routing or local component BCrypt timings as provider/load results.


## Phase5 review follow-up: pending Phase7–8 capacity work

Full-search latency must include all candidates and be separated into repository retrieval/refresh, policy/scoring, provider pacing/queue/network and end-to-end time. Record distributions, dataset/seed/provider/profile/cache mode, attempts/eligible/unavailable counts and source/provenance; do not infer full-search capacity from per-comparison timeout or a successful smoke. Use controlled HTTP or permitted provisioned infrastructure for load/capacity tests; never load-test public OSRM demos. These measurements are pending Phase7–8 authorization, not executed or fabricated here. Additional Administrator safety tests supplement existing DT05/DT18 without renumbering any requirement/test identifier.
