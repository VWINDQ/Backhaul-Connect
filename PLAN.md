# Milestone Plan — Backhaul Connect
Phase 0–3 and DD-01–09 approved; Phase 4 milestones 4.0–4.8 authorized by the user on 2026-11-27. Finish all blocking contracts in 4.0 before application code. Continue sequentially while unblocked. Phase 5 milestones 5.0–5.9 are explicitly authorized after conditional review of Phase 4 commit 6217dfc29c87543faaa6045806553a90eda11f24. Phase 6–10 still require separate approval.

| Phase | Scope / deliverable | Exit gate / validation |
|---|---|---|
| 4 Core Backend | inspect environment, pin dependencies, repository scaffold, Flyway migrations, security/account, vehicle/trip/request, booking/tracking state/transaction and expiry; reusable eligibility/time/cost/route contracts and signed quote infrastructure; initially use explicit routing test double through port; no live routing claim | build and unit/MySQL integration tests FR-01–17,30–40; concurrent accept, authorization, migration clean run; document unresolved external integration |
| 5 Matching Engine | reuse Phase 4 validation foundation; public search/ranking, strategies, scoring, public quote issuance, OSRM adapter, explicit fixture mode, basic impact/admin as approved | tests FR-18–29, 41–50; complete booking revalidation with real adapter path; DR-07, route failures, quote tests; verify all approved API contracts |
| 6 Frontend | React pages PG-01–17, real APIs, Leaflet, role navigation, responsive/error states | lint/build, browser walkthrough, core user journeys; no fake buttons or mock-only UI |
| 7 Integration & Testing | E2E, security review, race tests, load smoke, fix issues, RTM | actual AC/NFR test report, coverage, known gaps; no claim of all pass without evidence |
| 8 Performance Evaluation | repeatable experiments and usability tests as 10 | raw evidence and metrics, baseline comparison, limitations |
| 9 Deployment & Documentation | choose hosting within budget with approval, secure deployment, backup/migrations, README and demo setup | smoke tests, reproducible setup, no secrets, hosting limitations disclosed |
| 10 Final Report & Presentation | report and deck derived from actual results, consistent UML/code | verify sources, no fabricated outcomes, demo rehearsal |

Phase 4 actual commands: `python3 scripts/backend.py clean verify`, `python3 scripts/validate-contract-artifacts.py` and project-local PlantUML syntax/SVG validation; results in milestone reports. Frontend npm/Playwright commands remain future-phase work and were not executed. Tested dependency versions are recorded in docs/14-PHASE4-IMPLEMENTATION.md. After each phase: report completed items, AC mapping, actual commands/results, remaining issues, changes and approval request. Stop before next phase.

## Authorized Phase 4 milestones
| Milestone | Deliverables | Exit / trace |
|---|---|---|
| 4.0 | approval records; docs/12 contracts; route JSON Schema; aligned UML; environment and rendered-diagram report | preserve baseline IDs; all blocking gaps resolved; 18 syntax/render/visual checks; report tooling blockers truthfully |
| 4.1 | Maven Wrapper/pinned distribution; feature packages; Compose/env example; CI foundation | Java 21 ARM64; compatible dependency resolution; clean compile/checks; no secrets |
| 4.2 | V1 guard + users/vehicles/categories/trips/requests; V2 bookings/events/active keys; adapters | clean and upgrade migrations on actual MySQL 8.4; FK/CHECK/UQ; no auto-DDL |
| 4.3 | accounts, profile, BCrypt/session/CSRF/RBAC/current status | FR-01–04; AC-01–06,11; negative auth/ownership/session cases |
| 4.4 | vehicle/trip/request commands and reads; revisions/schedules/effective expiry | FR-05–17; AC-07–23; completed planned overlap, boundary and concurrent edits |
| 4.5 | eligibility/time/cost, route port/evidence, HMAC quote, explicit test doubles | booking validation; quote tamper/actor/expiry; no route under lock; no public test quote |
| 4.6 | booking submit/accept/reject/cancel; guard, unique keys, audit | FR-30–36; AC-44–56; real MySQL concurrent winner/rollback/release-once |
| 4.7 | tracking/history, command and worker expiry | FR-37–40; AC-57–64; pickup/cancel and expiry/accept races |
| 4.8 | actual build/unit/MySQL/concurrency/architecture/migration/API/coverage/RTM evidence | domain >=80% lines; mark real infrastructure vs test double vs unverified/failed; stop before Phase 5 |

Baseline clarification is authorized; a material requirement/architecture change still needs a user decision. Tests with routing doubles do not establish live routing correctness. No React/public matching/OSRM/deployment in Phase 4.

## Executed Phase 4 exit

Milestones 4.0–4.8 completed on 2026-11-27 within approved backend/explicit routing-double scope. Actual results: tests/reports/milestone-4.8/REPORT.md; current implementation/commands: docs/14-PHASE4-IMPLEMENTATION.md. This records completion, not authorization for Phase 5.

## Authorized Phase 5 milestones

Work only on `feature/matching-engine`. Frontend belongs to another team member; preserve existing shared API fields, coordinate any finalized contract additions.

| Milestone | Deliverables | Required validation |
|---|---|---|
| 5.0 | ISSUE-01 Pending cancellation/allowedActions; readability; portable pinned MySQL Compose; CI reports; quote replay semantics | full Phase 4 regression + schema artifacts; do not continue on failure |
| 5.1 | owned OPEN request, complete candidate retrieval, efficient joined/batched hard-constraint filtering and schedules | MySQL ownership/filter/no N+1/no truncation/read-only |
| 5.2 | bounded real OSRM adapter + explicit deterministic fixture mode | controlled provider failures/units/geometry; verify provider policy before permitted LIVE smoke |
| 5.3 | stateless per-call Distance/Cost/Balanced strategies and metrics | DECIMAL128, DR-07, unrounded ranking, numeric ID ties, concurrent selection |
| 5.4 | MatchingEngine orchestration through existing policies/ports | hard constraints first, candidate-specific failures, deterministic full ranking |
| 5.5 | approved matching/route endpoints, rate limits, safe views | empty/partial/all-unavailable, privacy, OpenAPI alignment |
| 5.6 | public signed quote->booking->delivery integration | actual MySQL, controlled provider + fixture; preserve concurrency/replay/stale contracts |
| 5.7 | impact backend and additive baseline migration | approved cohort/known load/negative and null metrics/provenance; no invented factors |
| 5.8 | Administrator lists/suspend/reactivate/impact | real MySQL atomic BR-54 guards and existing-session invalidation; private projections |
| 5.9 | Phase 5 exit report/RTM/UML/OpenAPI | FR-18–29/41–50, AC-24–43/65–76 + all44 Phase4 targets; domain/matching>=80%; stop before Phase6 |
