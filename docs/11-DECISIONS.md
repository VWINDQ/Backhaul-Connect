# Decision Log — Backhaul Connect

<!-- PHASE9-CURRENT -->
## Phase 9 — local preparation verified; public deployment BLOCKED (2026-12-06)

Baseline PR #10 / main `be561e3328d93a8aea602ac791f88c2e5d33a128`; Backend CI47621030434 PASS. Work on `feature/phase9-deployment`, budget0 THB. Owner has no cloud account/server and delegates free routing choice: explicit synthetic FIXTURE demo.

Local production containers, private persistent MySQL, HTTPS/session/CSRF/trusted-proxy checks, fresh synthetic import, encrypted backup/empty-target restore and compatible-image rollback are verified. Regression PASS:172 backend,60 contracts,11 frontend unit; all16 existing browser cases (including4 public) plus4 public separately;9 additional production-asset browser journeys. Domain LINE98.77% / matching96.22%. All historical Phase8 evidence and approved application/frontend source remain unchanged; only deployment UML17 is authorized to change.

Public deployment remains **BLOCKED**: accountless Quick Tunnel provisioning returned HTTP429 on2026-12-06; no public URL/trusted public HTTPS exists. Hardened proxy still has2 High dependency advisories awaiting independent review; no automatic waiver. No permanent VM, offsite backup, external LIVE scalability, public uptime or Phase9 full approval is claimed. NFR-20 remains WAIVED/humans0; P8 root cause UNCONFIRMED/notFIXED. No Phase10 or automatic merge. Actual evidence and owner actions: [Phase9 report](../tests/reports/phase9/REPORT.md).
<!-- /PHASE9-CURRENT -->

### Phase9 deployment decisions (authorized scope; no requirement renumbering)

| ID | Decision / status | Evidence / limitation |
|---|---|---|
| P9-HOST-01 | Budget0 THB; no owner account/server. Prepare temporary isolated local demo; permanent provisioning BLOCKED. | Quick Tunnel actual429, no automatic retry/public URL. Account/card/DNS/billing prerequisites remain owner-controlled. |
| P9-ROUTE-01 | FIXTURE selected under owner delegation for academic demo. | Synthetic banner, finite tuples, all-unavailable503 preserved, no LIVE fallback or real-road/impact claim. |
| P9-SEC-01 | Runtime hardening only; preserve Java/Spring/MySQL engine and approved application/security/schema semantics. | Separate DML/migration principals, strict private proxy alias, readonly/nonroot images, OS maintenance fixes and unused tool removal. |
| P9-SEC-02 | Remaining2 High Caddy dependency advisories require independent review before public release. | No exploit/reachability conclusion, verified fix or residual-risk acceptance is recorded. |
| P9-OPS-01 | Immutable compatible-image rollback and encrypted empty-target restore verified locally. | No schema downgrade, data deletion, offsite/HA/SLA claim. Backend restart requires login/CSRF initialization. |


<!-- PHASE8-FINAL-VERIFICATION -->
## Current Phase 8 owner acceptance — 2026-12-06

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

S1 sensitivity แยกเพิ่ม 120 runs / 30 datasets / 52,000 requests / 18,955 simulated allocations เก็บ primary 120 runs / 30 datasets / 52,000 requests / 18,979 allocations เดิมครบ พบ v1 baseline แปรตาม request ใน 6,200/6,200 trips. ตรวจ S1 ครบ 5,260,000 pairs ว่าตรึง original distance/duration ต่อ trip และคง signed increments/detours ทั้งสอง model ยังไม่ยืนยัน geographic/road validity.

ผล full regression ที่เก็บไว้ก่อน owner acceptance (dated logs) PASS: Backend 172, Frontend unit 11, real-backend browser 16 + public browser 4, contracts 60, UML 18 ไม่มี failures/errors/skips หรือ hidden retries ในรอบนี้ Coverage: domain 98.77% / matching 96.22%. ตรวจ protected files 345 รายการและ original raw evidence ว่าคงเดิม.

NFR-20 คง **WAIVED for MVP** ผู้เข้าร่วมจริง 0 คน ไม่มี usability PASS. JFR ของ diagnostic cohort ใหม่ export ไม่สำเร็จตอน shutdown จึงไม่มี class/stack evidence ส่วนนั้น แต่เก็บ callback counter snapshot ครบ แก้ future dumpOnExit และตรวจผ่าน lifecycle controls โดยไม่รัน cohort ซ้ำ External LIVE capacity/truck suitability และ P7-007 palette documentation ยังเป็นข้อจำกัด ไม่เริ่ม Phase 9/10, deploy หรือ automatic merge. Current public exports ใช้ symbolic paths; ระบุ paths ใน archive เก่าโดยคง historical evidence เดิม.

Actual report: [final verification](../tests/reports/phase8-final-verification/REPORT.md)
<!-- /PHASE8-FINAL-VERIFICATION -->

## MVP-WAIVER-NFR-20-20261205 — approved owner scope exception

วันที่2026-12-05 owner ยืนยัน **“อนุมัติยกเว้น NFR-20 สำหรับ MVP”**. สถานะcurrentMVPของNFR-20เป็น **WAIVED**, ไม่ใช่PASS. คงIDและapprovedbaselinecriterion `>=80% testers complete defined core tasks` และhistoricalevidenceทั้งหมด. Humanstudyไม่เป็นmandatoryMVP/Phase8exitgateในscopeนี้. ไม่มีactualparticipants/results และไม่อ้างว่าautomatedtests/expertreviewแทนhumanusabilityevidenceได้

ผลเฉพาะscope:อนุญาตปิดhuman-studygateด้วยownerwaiver;protocol/templates/importerยังoptionalสำหรับfuturestudy. ไม่เปลี่ยนbusinessrules/thresholdsอื่น,ไม่ยกเว้นP8-001/NFR-03หรือindependentreview,ไม่อนุมัติPhase8ทั้งหมด/Phase9/10/deployment/merge. รายละเอียด [MVP-WAIVER](../experiments/design/MVP-WAIVER.md), [machine-readable approval](../experiments/config/mvp-waivers.json). Frozen experimentconfig/measurementsและpre-waiverreportsคงเดิม;currentreportgeneratorต้องรักษาWAIVEDโดยไม่แปลงเป็นPASS

Historical decisions below preserve their original pre-waiver interpretation.


## Phase 8 measured findings and exit interpretation — 2026-12-05

No approved requirement/threshold or application behavior changed. Frozen design5f8f037 executed:30datasets/120primaryruns,actual1000/2000MySQL,20independent full-searchsessions/peak20,fullpreservedregressionPASS and15reproduciblefigurepairs. Results do not requireBalancedtooutperformalternatives;LARGEFFsuccessmean40.90%,Distanceleastconditionaldetour/Costleastconditionalfreightunderthissyntheticmodel. Ratios0.4/0.4/0.5trips/requestconfoundcross-scalesuccesscomparisons;known/missingimpactcoverageandhypotheticalnegativeresultsmustremainvisible.

P8-001 retainsone1000candidateHTTP200partial999/unavailable1 withproviderHTTP200logs;causenotconfirmed. Later100searchesandseparate5000comparisonJFRprobedidnotreproduce;handledexceptioncountsarenotcausalproof. OriginalNFR03latencythresholdobservedPASS;full-search/provider-conditionreadinessreportedNOT_VERIFIEDpendingcausalreview,withoutchangingvalidpartialAPIsemanticsorintroducingzero-failurebusinessrules. No productionfix/automaticretry/versiondowngrade. Failed/abortedv1/v2/v3rawhistorypreserved;v4remaining-workcohortsseparate.

Ownerconfirmednohumanparticipants:materials/importerprepared,actualN0/NFR20NOT_VERIFIED. Local/synthetic/controlledHTTPresultsarenotexternalLIVE/truck/physicaldelivery/emissionevidence. Phase8notunconditionallyapproved;ownerindependentreviewandactualhumanevidencestillrequired. Mergingevaluationevidence,ifownerchooses,isnotanapprovalofunresolvedNFRs. No Phase9/10/deployment/automaticmerge. See docs22–24/tests/reports/phase8;historicaldecisionsbelowunchanged.


## Phase 8 authorization and measurement overlay — 2026-12-05

Owner approves Phase0–7 at42de829 and explicitly authorizes sequential8.0–8.8 evaluation. No approved FR/BR/AC/NFR/DR/DD/TC ID or threshold changes. FIRST_FEASIBLE exists only in experiments. Synthetic metrics and hypothetical impact factors must be labeled; no measured delivery/environmental claims. Existing Java policy/strategies, security/write guard and schema stay unchanged. Local controlled routing is separate from external LIVE capacity. Human usability requires actual consenting participants; unavailable means NOT_VERIFIED, not AI substitution. Freeze experiments/design/config before final observations. No Phase9/10/deployment/automatic merge. Historical phase gates below are snapshots superseded only within this authorization.


## 2026-12-04 Backend CI / AC-71 contract correction

Owner authorizes the focused backend patch, regression, commit and push on feature/matching-engine after PR#4 investigation. Approved docs08 already requires409 ACCOUNT_HAS_OPEN_WORK for an OPEN trip OR Pending/Active booking blocking suspension. Returning INVALID_STATE in requireNoOutstandingWork was an implementation defect, not a newly approved contract. Restore ACCOUNT_HAS_OPEN_WORK and assert exact code/no-write with real MySQL. Self/last-active Administrator safety continues409 INVALID_STATE under the existing write guard. No FR/BR/AC/DR/DD/TC renumbering, changed business blocker, DTO/schema field change or frontend source edit.

PR run46862385856 on frontend head a0da1a1 failed before Maven/tests because quiet wget could not fetch the pinned3.10.2 ZIP; exact HTTP/network cause was not logged. Same-head push46862376045 passed171 backend/3 Python/60 contracts/coverage. Current cold download and pinned SHA-256 succeeded; do not infer a nonexistent version or fabricate a root HTTP status. Add separate bootstrap with HTTP/error-category diagnostics, checksum-keyed verified ZIP cache and maximum3 download attempts only for transient HTTP408/429/5xx/network failures, bounded1s/2s backoff; fail immediately on404 or integrity mismatch. Full build/tests execute once, with unchanged Maven/JDK/dependency pins. Preserve historical reports; no automatic main merge/deployment or frontend implementation.

## Phase 2 approval interpretation
User: “อนุมัติ Phase 2 เริ่ม Phase 3 ได้”. Interpret as approval of Phase 2 including DR-07–12. Explicitly disclose this interpretation; user can correct it before implementation. This overlay supersedes historical “pending approval” markers in frozen Phase 0–2 documents for those decisions only. Original baseline IDs remain unchanged; no silent rewrite of requirements. DR-01–06 are inherited clarifications from SDS. RD-01–10 approved with Phase 1.

| ID | Effective Phase 2 decision |
|---|---|
| DR-07 | Distance-only uses request maximum detour denominator; hard filter and Balanced still use shared minimum. AC-32 preserved. |
| DR-08 | Pending booking rejected by system when request latest pickup passed; request EXPIRED. |
| DR-09 | Material changed quote -> reject STALE_QUOTE and reopen/expire request; transient routing failure retry while valid. |
| DR-10 | Cancel accepted -> reopen only if ready before departure, else CANCELLED before departure or EXPIRED after; cancel pending leaves trip unchanged. |
| DR-11 | Suspend blocked if any pending/active booking OR open trip; suspended shipper requests excluded from matching until reactivated. |
| DR-12 | VehicleType enum; immutable value objects, BigDecimal money/quantity, canonical precision specified in Phase 3. |

## Phase 3 approved decisions

ผู้ใช้อนุมัติ Phase 3, DD-01–09 และ Phase 4 milestones 4.0–4.8 อย่างชัดเจนเมื่อ 2026-11-27 (Asia/Bangkok) ผ่านข้อความ “Phase 3 Approval & Phase 4 Authorization”. Phase 0–3 เป็น approved baseline; ต้องปิด blocking gaps ของ 4.0 ก่อน application source code และดำเนิน milestone ต่อเมื่อไม่ blocked. การอนุมัติไม่ครอบคลุม Phase 5, React frontend, public matching/ranking/strategies, live OSRM หรือ deployment. FR/NFR/BR/US/UC/AC เดิมคง identifiers และ expected business behavior.
| ID | Decision | Rationale / trade-off |
|---|---|---|
| DD-01 | Modular monolith + feature modules, Java 21, MySQL 8.4 LTS, Flyway, React/Vite, same origin; pin compatible dependencies later | small team; no microservices |
| DD-02 | Decimal/time/ID/field-length contracts in 07/08; decimal strings, UTC, HALF_UP canonical money/distance, score full precision | reproducible values, JS ID safety; validation targets |
| DD-03 | Single-row business write guard for short domain transactions, generated unique active booking keys, READ COMMITTED, optimistic edit versions | correctness first; serialization may limit throughput, benchmark before tuning |
| DD-04 | Server-side session + CSRF; same-origin, HTTPS; explicit resource privacy and no stale suspended sessions | fewer token complexities; single backend restart logs users out |
| DD-05 | Signed 10-minute submit quote, material equality includes content revisions, amount, detour; fresh route validation outside transaction, recheck under guard | no trusted client price or stale accept; route changes can trigger rematch |
| DD-06 | Fixture provider explicit separate mode; partial route errors reported, no synthetic silent fallback; route data redacted for unrelated parties | truthful results and privacy; route visualization may be incomplete before acceptance |
| DD-07 | Current snapshot match cohort by latest pickup deadline, utilization from known original load; use modeled new distance for CO2 if route shorter than baseline; baselines optional, reviewed fixture/reference inputs | clear denominators, no invented savings; not historical as-of analytics |
| DD-08 | No GET writes, lazy effective expiry + guarded periodic/command cleanup; no active booking expiry automatically; prevent overlapping vehicle schedules including planned interval of completed trips | safe HTTP and no untracked active work; no-show recovery not supported |
| DD-09 | API contracts, typed commands, immutable role, no vehicle reassign on trip edit, no hard deletion, stable error codes, ownership 404 | predictable frontend and safe history; reduced scope |

### Open limitations / gates
Design approval does not imply executed DDL/API/application/tests or successful diagram rendering. Actual verification is recorded in PROGRESS.md and milestone reports. Provider restrictions, hosting cost, version compatibility, truck routing profile, baseline provenance, actual workload and usability require verification. No real user data or fabricated metrics. No-show and post-pickup incidents remain outside MVP. DD-01–09 are approved. Any later material change requires a recorded decision, affected FR/BR/AC, diagram/API/schema updates and approval.

## Milestone 4.0 authorized technical clarifications

ผู้ใช้อนุมัติการปิด contract gaps ตาม repository review แล้ว รายละเอียด normative อยู่ใน [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md). TC เป็น technical clarification identifiers ไม่ใช่การเปลี่ยนหรือเพิ่ม approved acceptance criteria.

| ID | Effective clarification | Trace / affected artifacts |
|---|---|---|
| TC-01 | Phase 4 owns reusable eligibility/time/cost, routing port/evidence and signed quote foundation; public search/scoring/strategies/live OSRM remain Phase 5 | FR-30–40; PLAN; 06; UML 04–08/16 |
| TC-02 | BigDecimal; canonical original/new km first, then detour, then HALF_UP money; fixed scales/overflow; score DECIMAL128 calculation vs independent 2-place display and numeric-ID tie-break | DD-02; BR-17–29/35; AC-34/35/40/41/54; 07/08; UML 03/04 |
| TC-03 | Versioned JSON Schema 2020-12 for internal route evidence; required canonical metrics/ETAs; optional genuine geometry; LIVE/FIXTURE source consistency; immutable submitted vs accepted evidence | DD-05/06; AC-42/54; docs/contracts; 07; UML 04 |
| TC-04 | Full BookingView cargo/windows/price projections; exact/generalized location union and state/actor privacy matrix; no raw JSON/token/contact leakage | DD-04/06/09; FR-31/38; AC-22/53/63; NFR-11; 08 |
| TC-05 | Pure failures rollback/no-write; expiry and stale rejection commit typed outcomes before HTTP 409; route failure retries only while pending valid; guarded expiry precedence | DR-08/09; DD-03/08; AC-21/49/52/54; DT-02/03/04/08; UML 07/08/12 |
| TC-06 | DD-08 planned half-open interval overlap includes COMPLETED; overdue reserved/in-progress vehicle blocked; adjacent intervals allowed | BR-07; AC-15; DT-06; 07; UML 14/18 |
| TC-07 | Retain approved role hierarchy with polymorphic authorization capability behavior implementing existing permission matrix; no marker subclasses; domain/persistence separated | RD-01/10; NFR-08/22–24; 05/06; UML 03/05; material redesign still needs approval |
| TC-08 | E.164/Thai domestic phone normalization; canonical email/plate; strict decimal/version/timestamp/unknown-field validation; immutable ownership/role | BR-01–16; AC-01–23; 07/08 |
| TC-09 | IDs positive Long strings; rowVersion/contentRevision nonnegative Long strings; optimistic edit contract and separate content vs state revisions | DD-02/05/09; AC-19/20/23/54; 07/08; UML 03 |
| TC-10 | UTC microseconds; pickup ETA=start; delivery ETA=unloading complete; waiting plus 15min handling each; inclusive pickup/deadline checks and explicit expiry equality | RD-06; BR-09/10/12/20; AC-14/21/28/43; 03/07/08 |
| TC-11 | HMAC-SHA256 scoped 10-minute tokens; strict bounded payload; environment-only secret; immutable price-policy snapshot; controlled user/system reason codes and consistent audit actor | DD-05; BR-30–40/47; AC-44–56/62; DT-07/14; 07/08; UML 03/05/07/08 |
| TC-12 | Stable error envelope, permission-before-disclosure, ownership 404, current account status, no-store operational responses; actual test evidence distinguishes real infra/double/unverified/failed | DD-04/09; AC-06/09/22/52/60/64; NFR-07–17/26; 08/10; PROGRESS |

Dependency versions remain provisional until actual artifact resolution/build/compatibility checks pass. Local tools must be isolated where possible; unrelated installations are not upgraded. Six restored project skills are present and read. No user hierarchy/material requirement change has been applied.

### Phase 4 implementation detail: immutable booking history

2026-11-27: TC-04/TC-11 require a private immutable booking input snapshot as well as quote/route evidence. After terminal cancellation/rejection, original Trip/Request may be edited under existing rules. Projecting historical bookings from those live values would misrepresent cargo/windows and disclose a later job location. Store a versioned JSON snapshot through an additive Flyway migration; all new application bookings require it, no raw JSON in DTOs. Legacy missing snapshots fail explicitly instead of inventing historical data. Contacts remain current only when the existing active-state privacy matrix allows them. No change to FR/BR/AC, roles, lifecycle, architecture or Phase boundary. Details in 12 section 6; executable evidence will be reported in 4.6/4.8.

PATCH nested value replacement and optional originalLoad clearing are specified in 12 section 7; all merged commands validate full domain invariants.

### Phase 4 exit contract alignment

Implemented-only OpenAPI 3.1 artifact is bound to `/v3/api-docs`; mapping/HTTP/schema tests prevent generic Map bodies hiding field contracts or publishing future Phase 5 endpoints. History uses the approved common page envelope. Standard unsupported HTTP method/content type failures receive stable safe envelopes (405 METHOD_NOT_ALLOWED with Allow, 415 UNSUPPORTED_MEDIA_TYPE) instead of unexpected 500. No existing business error code/AC changed. UML reflects guarded preparation, outside-transaction routing and final guarded policy re-evaluation, plus shared ResourceExpiry port/worker/scheduler. Existing approval and baseline identifiers remain authoritative.

### Phase 4 exit result

2026-11-27: Phase 4 exit checks passed; see milestone-4.8/REPORT.md for executed evidence and limits. Exit review exposed raw JDBC audit DATETIME timezone conversion masked by API round-trip; fixed with explicit UTC LocalDateTime read/write and verified raw MySQL/microsecond assertions. This corrects implementation to TC-10; no approved business rule changed. Phase 5 remains unauthorized.

## Phase 5 explicit authorization and ISSUE-01

User conditionally approves Phase 4 reviewed commit 6217dfc29c87543faaa6045806553a90eda11f24 and authorizes sequential milestones 5.0–5.9 on feature/matching-engine. Original FR/NFR/BR/US/UC/AC/DR/DD/TC identifiers remain unchanged. Phase 6/8 experiments/deployment are outside this authorization. Frontend teammate owns frontend work; notify them of finalized approved API contracts and coordinate shared contract changes.

ISSUE-01 is a confirmed implementation inconsistency, not a new business rule: PENDING cancellation belongs only to owning Shipper (03 lifecycle / UML13); owning Carrier can accept/reject. ACCEPTED cancellation remains available to both parties before pickup. Denial must precede expiry cleanup and write nothing. Server and allowedActions must agree. Full Phase 4 regression gates further implementation.

Quote replay clarification (existing TC-11/DD-05 behavior): nonce is signature entropy, not a single-use consumption record. Replaying while the request has a Pending/active booking conflicts. After REJECTED/CANCELLED, the same still-valid token may create a new historical booking if actor/IDs/material revisions/current canonical metrics match, resources reopened and all fresh constraints pass. After token expiry/material change it fails; completed/otherwise unavailable resources remain ineligible. Repeating a terminal booking command is still409 without event/capacity changes. No nonce table or new single-use requirement is introduced.


### Phase 5 implementation findings (preserves approved decisions)

Milestones5.1–5.8 implement approved complete matching, immutable per-call strategies, bounded OSRM/explicit FIXTURE, public scoped HMAC quotes, DD07 current-snapshot analytics and BR54/DR11 administration. Source kinds/negative/null estimates and privacy remain explicit. Existing Phase4 fields/paths preserved; no new FR/BR/AC/DR/DD/TC identifiers or changed requirement rows. Dedicated Admin operational DTOs never grant party commands. Global write guard unchanged. Frontend integration handoff is docs/17-PHASE5-API-HANDOFF.md; user commits/pushes feature work for review.

Impact raw-date integration exposed a pre-existing Hibernate/JDBC Thai Buddhist Calendar bug (2026 Instant roundtrip but2569 stored year). Narrow pinned SPI adapter now binds/extracts ISO UTC LocalDateTime for all Instant persistence/native parameters; approved UTC DATETIME(6) contract unchanged. Explicit th_TH/Asia_Bangkok raw MySQL assertions and full regressions pass. Read-only development audit found zero users/trips/bookings, so no data repair. Do not infer or automatically repair other legacy databases. Final exit re-verifies V3->V4 upgrade preservation and a bounded LIVE journey with raw ISO UTC assertion. Future dependency upgrades must preserve these tests. No new infrastructure, architectural permission model, emission assumptions or experimental result introduced.


## Phase 5 independent review — authorized Administrator safety extension

2026-11-28 (Asia/Bangkok): user conditionally accepts reviewed Phase5 commit `87b8f29ea8b33cff97b3ca562161dcfbdc66f09e` and explicitly authorizes the additional rule: Administrators cannot suspend their own accounts or the last ACTIVE Administrator. This is a user-approved extension to FR-48/BR-54/DR-11 administration behavior, not a reinterpretation of an earlier approval. Existing identifiers and baseline requirement rows are not renumbered or silently rewritten.

`AdminService.changeStatus` must re-read current actor/target and count ACTIVE role=ADMINISTRATOR in the existing singleton write guard, then enforce both new restrictions before any save/audit. Return existing409 INVALID_STATE; optional rowVersion and all existing OPEN-trip/Pending/Active-booking OR blockers remain. Reactivation semantics unchanged. Two active administrators trying to suspend each other serialize: one may succeed, the other is then unauthorized; at least one remains active. With self-suspension forbidden and current actor reauthorization, the last-active guard is intentionally a separate defensive invariant, even where implied by the actor rule. Tests exercise each independently (sole Administrator and multiple Administrators) and concurrent calls.

Lockout review: these controls prevent normal API suspension from removing administrative access. They do not recover forgotten credentials, external SQL changes or existing legacy databases with no active Administrator. Existing trusted opt-in AdminBootstrap may provision a new Administrator with a new unused email and environment-supplied credentials; it never resets/reactivates/promotes an existing account automatically. No new public recovery endpoint or password reset is introduced.

Remote evidence independently checked through GitHub connector: Actions run46020869218 has completed/success verify job140579888708 including report upload. Artifact15208396687 `backend-reports-46020869218-1` associates head SHA87b8f29ea8b33cff97b3ca562161dcfbdc66f09e with feature/matching-engine. Run URL: https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46020869218 . This proves the reviewed commit's remote result; new review fixes need their own run after owner commit/push. Historical milestone reports remain frozen.

Synthetic demo seeding is explicit operator-only, uses a fresh loopback `backhaul_demo_*` schema, independently supplied demo credentials, future-relative schedules, finite FIXTURE metrics and clearly SYNTHETIC booking/impact examples through the existing services. It refuses a nonempty schema before Flyway; no automatic seed/reset on normal startup, production target or LIVE fallback. A lifecycle simulation is not a real completed shipment or experiment.

Full-search latency and provider capacity are deferred verification in Phases7–8: complete candidate retrieval/ranking, routing time, queued/unavailable counts, provider pacing/concurrency and realistic permitted capacity must be recorded separately from computation-only timing. No public OSRM load tests or fabricated performance figures are authorized.

## Phase7 authorization and execution record — 2026-12-04

User authorizes sequential7.0–7.7 from merged2be4b1e,includingPhase6verificationgaps. This records authority/evidence and does not renumber or change existingFR/BR/AC/DR/DD. Separatebackend/frontendfixbranches,noautomaticmerge. LocalrealMySQL/HTTP/browser/FIXTURE plusonepolicy-reviewedLIVE6callsmoke;actualreports20/21/tests/reports/phase7. SharedAPIshapes/rules/security/writeguardunchanged;generateddescriptiononlyrefreshed. CompatibleTailwind4.1.18/cross-spawn7.1.2devpatches removeadvisories;incompatibletar8overrideexplicitlyrejected. LIVEOSRM/ODbL/fixmapattributionadded. OlderpaletteguidanceconflictP3retainedforownerreview,nosilentUIredesign. Performance/usabilityPhase8,deploymentPhase9,Phase10remainunauthorized. Phase7exitrequiresfreshregression/coverage/currentCIandindependentreview.

## Phase7 final CI recovery authority and technical record — 2026-12-05

Owner authorizes fix/phase7-ci-reliability from mergedb8ab335 afterPR6/7.Mergedfrontendmain47379833563passed16browsercases;backendmain47379833621failedCentral429parentresolutionbeforetests.Dependencycachemustmatchbackend.py .local-tools/m2;compatibleOS/arch/exactJava/configuration-hash keys restoreverify/browser variants while retaining full verification primarycache. ExistingpinnedWrapperZIPchecksum,Central-onlymirror,versionsandalltestsunchanged.Cacheisoptimization,notdependencyverificationbypassoravailabilityguarantee.Maincachebranchscopemaycoldstartafterownermerge.FullPhase7approvalwaitsforactualmergedmainbackend/frontendCI;noautomaticmerge,newbusinessrule/ID,frontendredesign,Phase8or deployment.P3paletteguidancediscrepancyrequiresownerapproval.
