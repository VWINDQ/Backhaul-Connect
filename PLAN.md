# Milestone Plan — Backhaul Connect

<!-- PHASE9-CURRENT -->
## Phase 9 — local preparation verified; public deployment BLOCKED (2026-12-06)

Baseline PR #10 / main `be561e3328d93a8aea602ac791f88c2e5d33a128`; Backend CI47621030434 PASS. Work on `feature/phase9-deployment`, budget0 THB. Owner has no cloud account/server and delegates free routing choice: explicit synthetic FIXTURE demo.

Local production containers, private persistent MySQL, HTTPS/session/CSRF/trusted-proxy checks, fresh synthetic import, encrypted backup/empty-target restore and compatible-image rollback are verified. Regression PASS:172 backend,60 contracts,11 frontend unit; all16 existing browser cases (including4 public) plus4 public separately;9 additional production-asset browser journeys. Domain LINE98.77% / matching96.22%. All historical Phase8 evidence and approved application/frontend source remain unchanged; only deployment UML17 is authorized to change.

Public deployment remains **BLOCKED**: accountless Quick Tunnel provisioning returned HTTP429 on2026-12-06; no public URL/trusted public HTTPS exists. Hardened proxy still has2 High dependency advisories awaiting independent review; no automatic waiver. No permanent VM, offsite backup, external LIVE scalability, public uptime or Phase9 full approval is claimed. NFR-20 remains WAIVED/humans0; P8 root cause UNCONFIRMED/notFIXED. No Phase10 or automatic merge. Actual evidence and owner actions: [Phase9 report](tests/reports/phase9/REPORT.md).

Review handoff: [Draft PR #11](https://github.com/VWINDQ/Backhaul-Connect/pull/11). First review head `0e0250e0381244c6a0b44a9aaae2c0deb4d3245b` passed push/PR Backend and Deployment preparation CI (four runs, attempt1); see `tests/reports/phase9/ci-evidence.json`. Final handoff commit checks are verified separately on current PR head. Public deployment and proxy-advisory gates remain open.
<!-- /PHASE9-CURRENT -->

### Phase9 milestone gate snapshot

| Milestone | Current status |
|---|---|
| 9.0 readiness | PASS: exact merged baseline, tools and unchanged-protected-file inventory |
| 9.1 hosting/cost | Analysis/selection complete; accountless online path blocked429, permanent account absent |
| 9.2 containers | PASS locally: pinned multi-stage builds and hardened runtime images |
| 9.3 DB/secrets | PASS locally: isolated synthetic data, scoped users, unchanged migrations, bootstrap non-reset |
| 9.4 HTTPS/security | PARTIAL: local TLS/CSRF/proxy pass; public TLS/HSTS/host gates and2 proxy High findings open |
| 9.5 online deployment | BLOCKED: no actual public URL, no verified permanent host |
| 9.6 smoke/operations | Local9 production journeys PASS; external browser/network acceptance not executed |
| 9.7 recovery/docs | Local encrypted restore/rollback/manuals prepared and verified; offsite/daily hosting operations not verified |
| 9.8 handoff | Draft review; exact-head remote CI evidence recorded separately. Phase9 exit/Phase10 not approved |


<!-- PHASE8-FINAL-VERIFICATION -->
## Current Phase 8 owner acceptance — 2026-12-06

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

S1 sensitivity แยกเพิ่ม 120 runs / 30 datasets / 52,000 requests / 18,955 simulated allocations เก็บ primary 120 runs / 30 datasets / 52,000 requests / 18,979 allocations เดิมครบ พบ v1 baseline แปรตาม request ใน 6,200/6,200 trips. ตรวจ S1 ครบ 5,260,000 pairs ว่าตรึง original distance/duration ต่อ trip และคง signed increments/detours ทั้งสอง model ยังไม่ยืนยัน geographic/road validity.

ผล full regression ที่เก็บไว้ก่อน owner acceptance (dated logs) PASS: Backend 172, Frontend unit 11, real-backend browser 16 + public browser 4, contracts 60, UML 18 ไม่มี failures/errors/skips หรือ hidden retries ในรอบนี้ Coverage: domain 98.77% / matching 96.22%. ตรวจ protected files 345 รายการและ original raw evidence ว่าคงเดิม.

NFR-20 คง **WAIVED for MVP** ผู้เข้าร่วมจริง 0 คน ไม่มี usability PASS. JFR ของ diagnostic cohort ใหม่ export ไม่สำเร็จตอน shutdown จึงไม่มี class/stack evidence ส่วนนั้น แต่เก็บ callback counter snapshot ครบ แก้ future dumpOnExit และตรวจผ่าน lifecycle controls โดยไม่รัน cohort ซ้ำ External LIVE capacity/truck suitability และ P7-007 palette documentation ยังเป็นข้อจำกัด ไม่เริ่ม Phase 9/10, deploy หรือ automatic merge. Current public exports ใช้ symbolic paths; ระบุ paths ใน archive เก่าโดยคง historical evidence เดิม.

Actual report: [final verification](tests/reports/phase8-final-verification/REPORT.md)
<!-- /PHASE8-FINAL-VERIFICATION -->

## Current MVP scope overlay — owner approval 2026-12-05

NFR-20 is **WAIVED for MVP**, by explicit instruction “อนุมัติยกเว้น NFR-20 สำหรับ MVP”. Human usability is not a mandatory MVP exit gate; original ID/target/history are retained. Actual participants remain0; no usability PASS, score or completion rate is claimed. P8-001/NFR-03 and independent review remain open; no Phase9/10/deployment/merge authorization. See [MVP waiver](experiments/design/MVP-WAIVER.md).


## Phase 8 exit for independent review — 2026-12-05

Approved baseline42de829;branchfeature/phase8-evaluation. Phase0–7 approved. Actual results, failure history and limits: docs22–24 / tests/reports/phase8 / experiments. No application/frontend/schema/security/rule changes;no publicproviderload,Phase9/10,deployment or automaticmerge.

| Milestone | Actual deliverable / validation | State |
|---|---|---|
|8.0|Frozen design/config/seeds/NFR/statistics/environment before measurement,commit5f8f037|DONE|
|8.1|30datasets/30hashes;all90files independently regenerated byte-identically;canonical matrix/manifest/invariants|PASS|
|8.2|Evaluation-onlyFIRST_FEASIBLE with actualJava policy/strategies/state/ranking;22assertions|PASS|
|8.3|3JVMforks/1440recorded/384warmup;20/100/500/1000enteringcandidates;scopes/GC-count/JITlimits|DONE|
|8.4|120complete allocationruns/52000requests/18979allocations;paireddata/routehashes and raw observations preserved|PASS|
|8.5|ActualMySQL1000/2000,REST100samples/primaryendpoint,fullsearch20/100/500/1000,20clients,705normalops+36fullsearches,144invariants0violations,fixture/concurrency/pagination/audit/JFR|Measured;P8-001partialresponsecauseUNCONFIRMED,NFR03readinessNOT_VERIFIED despitepassinglatency|
|8.6|Thai protocol/consent/U1–7/custom7item/templates/privateimporter;ownerconfirmednohumans|WAIVED for MVP by owner;actualhumanN0;no usabilityPASS|
|8.7|Pairedseedstatistics/commonmatchedintersections/coverage/nullnegativeimpact;15PNG/SVGpairs/sourcehashes;byte-identicalregeneration|DONE|
|8.8|172backend/11frontendunit/public4/full16/60contracts/Python3+9+12/22Java/18UML;coverage98.77%/96.22%;evidenceaudit/docs/PRplan|LocalPASS;independentreview/openphasegatesremain|

Phase8 is not unconditionally complete/approved. Owner actions: causal/reliability reviewP8-001;NFR20humanstudywaivedforMVP;reviewknownlimits andfocusedPRplan targetingmain. Merging evaluation evidence is an owner decision and does not itself approve unresolvedNFRs. Priorplanning/status snapshots follow.

## Historical Phase7 CI recovery snapshot — 2026-12-05

Merged baseline `b8ab33558f7eadb39029040cfc00e4777098347a` includes PR6/7. Frontend main47379833563 PASS;backend main47379833621 blocked by Central429 before compilation. Work on `fix/phase7-ci-reliability`;user approves dependency caching and current-status reconciliation only. No frontend redesign/Phase8/deployment/automaticmerge

| Gate | Current result |
|---|---|
| Inspect actual repository/settings/bootstrap cache and failing job145204624934 | DONE;ZIP-only cache misses actual .local-tools/m2 |
| Add compatible dependency cache for backend and browser jobs;preserve pins/checksums/tests | IMPLEMENTED;static YAML/key/path check PASS |
| Full local regression | PASS172backend/11frontendunit/16browser/60contracts;Python3+9;coverage98.77%/96.22% |
| Exact fix commit push/PR CI and actual cache behavior | PASS bd1ff4a Push/PR backend+frontend;sharedcache actualrestoreverified;latest docs-only head CI checked before handoff |
| Owner merge focused PR | PENDING;agent must not merge |
| Merged main backend and frontend CI | PENDING fix merge;required before Phase7 fully approved |
| P3 palette documentation alignment | Owner approval required;UI unchanged |

Historical Phase7 planning follows;earlier source-head PASS is not merged-main final approval.


## Authorized Phase7 — merged baseline2be4b1e (2026-12-04)

Owner authorizes sequential7.0–7.7 and closing Phase6 verification gaps. Separate fix/phase7-backend and fix/phase7-frontend branches/worktrees; no automatic merge. Phase8 performance experiments/Phase9 deployment/Phase10 implementation remain unauthorized.

| Milestone | Deliverables / gate | Current status |
|---|---|---|
|7.0|Exact baseline, tool/environment, isolated synthetic DB/Flyway/backend/frontend/proxy, actual browser login/protected routes|PASS actual Chrome/real MySQL/FIXTURE; evidence under phase7/7.0|
|7.1|All42 API operations, types/schema/IDs/decimals/versions/time/pagination/errors/privacy compatibility|PASS actual HTTP42/42; types regenerated comment only; schema/time/negative input checks|
|7.2|Real roles/session/ownership/CSRF/quotes/secrets/cross-tab review; classify dependency advisories|PASS scoped real HTTP/browser;13 HTTP+6 browser cases,8 unit;dev advisories fixed/audit0;cross-tab/manual HTTPS limits explicit|
|7.3|Three strategies/hard constraints/order/failures/rate limits; finite FIXTURE and permitted limited LIVE/browser geometry|PASS_SCOPED|
|7.4|Actual browser lifecycle/cancel/reject, exact capacity restoration, duplicate/concurrent/state/rollback/audit integrity on MySQL|PASS|
|7.5|Actual Chrome/available engines, responsive375/768/1440, keyboard/focus/zoom/Thai/maps/errors; inspect screenshots and state limitations|PASS_SCOPED|
|7.6|Evidence-backed AC01–76 system matrix, DT01–18/NFR review; distinguish real/double/FIXTURE/LIVE/browser/failed/unverified|PASS_SCOPED_MATRIX|
|7.7|Preserve171 tests/frontend tests; full regression/contracts/coverage>=80%, types, browser suites, main frontend CI, exact-head CI; no P0/P1|PASS; independent review required|

Report actual commands/results/files/limits at every milestone; continue only unblocked; stop for independent review at Phase7 exit. Current records: PROGRESS.md,docs/20-SYSTEM-INTEGRATION.md,docs/21-SYSTEM-ACCEPTANCE-TRACEABILITY.md,tests/reports/phase7/REPORT.md.

## Historical planning snapshots

Current authorized backend follow-up2026-12-04: main2f42bf7 includes prior Phase5/CSRF fixes; teammate frontend Draft PR#4 is at a0da1a1. Investigate backend PR bootstrap failure46862385856 versus same-head successful push46862376045. On feature/matching-engine restore approved ACCOUNT_HAS_OPEN_WORK for AC-71 work blockers without changing self/last-active INVALID_STATE, guards or frontend. Deliver separate checksum-verified Maven download/cache/diagnostics with bounded network-only retry, exact-code/no-write regressions, full171-test preservation/contracts/coverage/affected UML, historical-report preservation, then owner-authorized commit/push and exact-head remote CI verification. Do not merge main or begin subsequent phases. Current results in PROGRESS.md and tests/reports/phase5-ci-admin-contract/REPORT.md.

Historical Phase5 planning and approval snapshots follow:
Phase0–3/DD01–09 approved; Phase4/5 implemented. Current independent-review baseline87b8f29ea8b33cff97b3ca562161dcfbdc66f09e on feature/matching-engine has successful remote Actions46020869218. User authorizes targeted Phase5 review fixes on2026-11-28: atomic self/last-active Administrator suspension safety, repository status/handoff updates and a reproducible isolated synthetic demo seed. Existing157 tests and historical reports must be preserved. New patch passed local gates; owner now authorizes agent commit/push, followed by exact-head remote CI verification. Phase6–10 implementation still requires separate approval.

Current publication is3214d0e98effeb1b4b6015fa797a7ac5f36a9e4f, PR#1: push46158313903 passed, PR46158688938 failed on the same head at shared-session concurrent administrator suspension (expected200/403). Additional authorized Phase5 CI fix: investigate/reproduce before concluding, initialize post-login CSRF sequentially then retain concurrent POSTs/readiness barrier; preserve166 original tests and all security/business guards, add diagnostic/negative coverage, run target20 independent real-MySQL iterations with no retries plus full clean verify/Python/contracts/coverage. Current evidence/status: tests/reports/phase5-csrf-ci-incident/REPORT.md and PROGRESS.md. Prepare focused fix commit; successful new-head push/PR checks required before review/merge. No frontend/Phase6/deployment/automatic merge.

CI-fix local exit PASS: reproduced InvalidCsrfTokenException with both MockHttpSession/real Tomcat, initialized positive controls200/200; target20/20 independent MySQL runs,0 test retries;73 unit +98 integration =171 tests (166 originals preserved),0 failures/errors/skips; Python3/3, contracts60/60, domain+matching97.88%. Focused commit ready; fix not pushed/new-head CI pending. Production/frontend/migrations/UML/historical reports preserved; single-flight CSRF bootstrap documented in handoff17.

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


## Authorized Phase5 independent-review patch

| Work | Deliverable / gate |
|---|---|
| Administrator safety |409 for own account/last ACTIVE Administrator; count/current actor/target under existing write guard; actual MySQL mutual/concurrent suspension tests; preserve BR54 blockers |
| Synthetic demo | Explicit fresh loopback backhaul_demo_* DB, private environment credentials, future relative dates, Carrier/Shipper/Admin, vehicles/trips/requests, real FIXTURE matching, booking/impact examples; refuse overwrite/rerun/production |
| Repository/handoff | README/PLAN/PROGRESS reflect published87b8f29 + successful46020869218; preserve frozen reports; six frontend contract points explicit; no frontend edits |
| Exit | Full157 original tests plus additional regressions, schema/coverage/affected UML; actual seed safety/CLI verification; clean commit/PR plan targeting main, no automatic merge |

## Phase7–8 pending verification (not performance results)

Measure complete full-search latency at agreed dataset sizes without truncating candidates. Record retrieval/refresh/scoring/routing/queue components, p50/p95/distribution and attempted/eligible/unavailable counts; distinguish computation-only precomputed/fixture measurements from actual provider E2E. Verify configured provider rate/concurrency, queue/deadline/capacity and acceptable complete-search latency against approved NFRs using controlled or appropriately provisioned/permitted infrastructure. Public OSRM demo servers must never be load-tested. No benchmark, provider capacity or performance claim is made by current correctness/seed tests. Actual experiments remain separately authorized Phase7–8 work.


Review-fix local exit2026-11-28 PASS:166 backend tests (157 original preserved +9 additional),3 Python tests,60/60 contracts,97.88% domain/matching line coverage,18 UML syntax/3 affected renders and actual fresh local FIXTURE seed/reseed refusal. Concrete file/commit/draft PR plan prepared for owner, targeting main without auto-merge. New remote CI must be checked for the published head after authorized agent commit/push; historical87b8f29/run46020869218 remain the reviewed remote evidence. No next-phase implementation starts.

## Phase 6 frontend authorization — 2026-11-28

ผู้ใช้อนุมัติ Phase 6 บน `feature/frontend` จาก baseline `2f42bf7def6490a4c8a113ccffccf4f511956878` ข้อนี้มีผลเหนือสถานะ Phase 6 ในบันทึกเดิม ให้ทำตาม milestone และ gate ที่ระบุใน [Phase 6 readiness](docs/ui/00-PHASE6-READINESS.md) Phase 7–10 รออนุมัติแยก
