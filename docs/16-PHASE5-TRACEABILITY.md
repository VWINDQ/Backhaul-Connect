# Phase 5 backend requirement traceability

2026-12-04 AC-71/FR-48/BR-54/DR-11 correction: SuspensionPolicyTest and AdminHttpIT now assert exact ACCOUNT_HAS_OPEN_WORK for work blockers plus unchanged user status/version/timestamp and event count on real MySQL. AdminSafetyHttpIT asserts self/last-active failures retain INVALID_STATE. This restores docs08, without renumbering criteria/changing blockers or frontend. Follow-up evidence: tests/reports/phase5-ci-admin-contract/REPORT.md.

Approved scope FR-18–29/41–50 and AC-24–43/65–76; original identifiers/expected rows preserved. This implementation RTM supplements Phase4 RTM in13, never rewrites baseline requirements. PASS means executed backend behavior named below; UI display/browser/real-world performance/usability are explicitly outside Phase5 implementation and unverified. Actual commands/counts/coverage/provider evidence: tests/reports/milestone-5.9/REPORT.md. No invented measured benefits.

| AC | FR | Executed evidence | Result / scope |
|---|---|---|---|
| AC-24 | FR-18–19 | CandidateRetrievalIT, MatchingBoundaryHttpIT | PASS backend — Weight/capacity pass; exact inclusive boundaries |
| AC-25 | FR-18–19 | CandidateRetrievalIT, MatchingBoundaryHttpIT | PASS backend — Overweight excluded before provider |
| AC-26 | FR-18–19 | CandidateRetrievalIT, MatchingBoundaryHttpIT | PASS backend — Excess volume excluded before provider |
| AC-27 | FR-18–19 | CandidateRetrievalIT | PASS backend — Unsupported cargo category excluded in SQL/basic policy |
| AC-28 | FR-19 | MatchingEngineIT, BookingValidationTest | PASS backend — Pickup/delivery/final-arrival windows and handling/waiting |
| AC-29 | FR-19 | MatchingEngineIT, MatchingBoundaryHttpIT | PASS backend — Canonical detour limit inclusive;0.001 excess excluded |
| AC-30 | FR-19 | MatchingEngineIT, MatchingBoundaryHttpIT | PASS backend — Canonical price/budget inclusive;0.01 excess excluded |
| AC-31 | FR-20 | MatchingStrategyTest, MatchingBoundaryHttpIT | PASS backend — Eligible-only0–100 DECIMAL128 factors |
| AC-32 | FR-21–22 | MatchingStrategyTest, MatchingEngineIT | PASS backend — Distance A/B/D and variable per-trip limits DR07 |
| AC-33 | FR-21–22 | MatchingStrategyTest, MatchingEngineIT | PASS backend — Cost B/D/A |
| AC-34 | FR-20–22 | MatchingStrategyTest, MatchingEngineIT | PASS backend — Balanced B61.20/A60.30/D29.33 from full precision |
| AC-35 | FR-22 | MatchingStrategyTest | PASS backend — Raw score vs display, detour ASC, numeric ID2 before10 |
| AC-36 | FR-24 | MatchingHttpIT, MatchingEngineIT | PASS backend — 200 empty distinct from provider unavailability |
| AC-37 | FR-23 | MatchingHttpIT, MatchingEngineIT | PASS backend — Approved factors/weights/denominator, cost/ETA, internal formula explanations; UI text belongs Phase6 |
| AC-38 | FR-19–22 | MatchingEngineIT, MatchingStrategyTest | PASS backend — Incompatible C absent under all three strategies |
| AC-39 | FR-25–26 | OsrmRoutingTest, MatchingHttpIT, MatchingBookingHttpIT | PASS backend — Actual original/new geometry supported internally; pre-acceptance both null per approved privacy. Backend PASS; map rendering Phase6 unverified |
| AC-40 | FR-27 | BookingValidationTest, OsrmRoutingTest, MatchingBoundaryHttpIT | PASS backend — Canonical original/new distances and nonnegative detour equation; actual new retained if shorter |
| AC-41 | FR-28 | MatchingHttpIT, MatchingEngineIT, MatchingBookingHttpIT | PASS backend — 1700+5*20=1800THB, same values signed/revalidated/persisted |
| AC-42 | FR-29 | OsrmRoutingTest, MatchingHttpIT, MatchingEngineIT | PASS backend — Timeout/malformed/partial/all503; no synthetic fallback |
| AC-43 | FR-27–28 | MatchingHttpIT, MatchingBookingHttpIT | PASS backend — Three-leg duration, handling/waiting ETAs, distance/price/source. Backend PASS; browser visualization Phase6 unverified |
| AC-65 | FR-41 | ImpactHttpIT, ImpactCalculatorTest | PASS backend — Actual MySQL6 DELIVERED of10, Pending excluded |
| AC-66 | FR-44 | ImpactHttpIT, ImpactCalculatorTest | PASS backend — 3500-1800=1700THB with explicit synthetic provenance |
| AC-67 | FR-45–46 | ImpactHttpIT, ImpactCalculatorTest | PASS backend — Missing baseline/factor null, counts/units/assumptions |
| AC-68 | FR-45 | ImpactHttpIT, ImpactCalculatorTest | PASS backend — Negative CO2/savings preserved; accepted actual shorter distance |
| AC-69 | FR-47–50 | AdminHttpIT, ApiContractHttpIT | PASS backend — Non-admin denied; Admin cannot party-command bypass |
| AC-70 | FR-48 | AdminHttpIT, AccountHttpIT | PASS backend — Suspended login401/current session invalidated; protected mutations denied |
| AC-71 | FR-48 | AdminHttpIT, SuspensionPolicyTest | PASS backend — BR54 OR trip/Pending/Active guard and actual MySQL create/submit races |
| AC-72 | FR-47–50 | AdminHttpIT | PASS backend — All admin lists/system summary, dedicated safe projections |
| AC-73 | FR-42 | ImpactCalculatorTest, ImpactHttpIT | PASS backend — 24/30=80% unit; actual current SQL cohort excludes Pending, scoped owners/half-open dates |
| AC-74 | FR-43 | ImpactHttpIT, ImpactCalculatorTest | PASS backend — Known400+300/max1000=70%; unknown component null; reserved share separate |
| AC-75 | FR-46 | ImpactHttpIT, ImpactCalculatorTest | PASS backend — Baseline/assumptions/units/period/asOf/coverage/provenance and source separation |
| AC-76 | FR-48 | AdminHttpIT | PASS backend — Reactivate under guard, new login/protected actions succeed |

## Reverified Phase 4 targets

All44 original Phase4 AC targets (01–23,44–64) re-run under the final Phase5 build. Mapping remains docs/13-PHASE4-TRACEABILITY.md; actual final tests AccountDomainTest/AccountHttpIT, CoreDomainTest/CoreHttpIT, BookingValidationTest/BookingDomainTest/BookingHttpIT, TrackingExpiryHttpIT and ApiContractHttpIT, with Phase5ReviewHttpIT correcting ISSUE01 and replay-after-terminal regressions. Original tests remain; no replacement of MySQL locking/concurrency/rollback with mocks. Phase4's frozen report still describes its historical provider scope, not current LIVE status.

| Existing target / technical rule | Final evidence |
|---|---|
| AC01–06/11, TC07/12 | AccountDomainTest/AccountHttpIT, AdminHttpIT current session/suspension/roles; real MySQL/Spring Security |
| AC07–10/12–23, TC06/08/09/10 | CoreDomainTest/CoreHttpIT, CandidateRetrievalIT/UtcPersistenceIT: schedule/ownership/effective expiry/strict values/raw ISO UTC |
| AC44–56, TC02/03/05/11 | BookingHttpIT/BookingDomainTest/BookingValidationTest: actual concurrent winner, rollback, capacity release once, quotes/evidence/revisions; MatchingBookingHttpIT public quote flow |
| AC50/51, ISSUE01 | Phase5ReviewHttpIT: Carrier Pending cancellation403/no mutation; Shipper cancel/Carrier reject; accepted cancel parties/release once; replay current/unexpired/reopened only |
| AC57–64, TC04/05/12 | TrackingExpiryHttpIT: legal sequence/party privacy/history, pickup/cancel and expiry/accept races; accepted immutable snapshots |
| DD03 / database defense | PersistenceFoundationIT actual clean + V1->V3->V4 additive upgrade preserving existing row, repeat/checksum/FK/UQ/CHECK/guard/transaction rollback |
| TC08 ISO UTC | UtcPersistenceIT + ImpactHttpIT: th_TH/Asia_Bangkok raw MySQL2026 dates, microseconds, native Instant parameter and JDBC date queries; no API-only roundtrip assumption |
| NFR22–24 | ArchitectureTest: no domain framework/web/infrastructure dependency and no feature cycles; JaCoCo all domain plus entire matching >=80% |
| DD06 / routing honesty | OsrmRoutingTest controlled actual HTTP units/decimals/legs/geometry/bounds/policy guards; finite FixtureRoutingService; separately recorded external LIVE adapter/journey |
| DTO/privacy compatibility | ApiContractHttpIT all42 mappings, semantic preservation of Phase4 paths/schemas; actual examples through Python JSON Schema validator, no-store/error/trace/protocol tests |

## Verification boundaries

- Real infrastructure: pinned MySQL8.4, migrations/JPA/JDBC/guard/current status, actual transactional races/rollback, Spring Security/controller requests through MockMvc, selected real Tomcat session HTTP from Phase4.
- Controlled HTTP provider: real Java HttpClient against deterministic local HTTP server. LIVE source enum here identifies adapter behavior; it does not claim external provider availability.
- Explicit FIXTURE: finite versioned synthetic waypoint tuples; unknown tuple unavailable. No silently substituted road route or measured impact.
- External LIVE: permitted bounded OSRM demo smoke and public backend journey, with source/dataset unknown retained and raw UTC assertion in final journey. Generic driving is not certified truck routing.
- Not verified: teammate frontend/browser map/responsiveness, production HTTPS, actual AMD64 teammate runtime, new unpushed GitHub Actions execution, distributed deployment, live provider capacity for large candidate sets, production benchmarks, emissions-factor validity/observed savings, Phase8 experiment/usability study.

Finalized frontend API notification was sent through the user-authorized private channel; outbound message/sending completion verified, recipient read not claimed. Private contact information remains outside repository. No Phase6 implementation, Phase8 experiments, deployment or merge is performed.


## Authorized independent-review supplement (2026-11-28)

FR48/BR54/DR11/AC69–71,76/DT05,18 retain identifiers; additional user-approved own/last-active Administrator safety is verified by AdminSafetyHttpIT (sole admin, multi-admin self denial, other-admin reactivation and two concurrent suspension scenarios). Existing157 test identities remain. DemoSeedConfigTest/SyntheticDemoSeedIT and Python demo-script tests are operator-tooling correctness/safety evidence, not new requirements or Phase8 experimental outcomes. Published baseline87b8f29 remote CI46020869218 success is distinct from this unpushed patch's local verification; new report tests/reports/phase5-independent-review. Six frontend handoff points remain explicit in17.
