# Phase 5 implementation and coordination

Authorization: user-approved milestones5.0–5.9, reviewed baseline6217dfc29c87543faaa6045806553a90eda11f24; backend branch feature/matching-engine. Preserve frontend teammate files and approved shared DTO fields. Current status/evidence in PROGRESS.md and tests/reports/milestone-5.x. This document records implementation details, not new FR/BR/AC/DR/DD/TC identifiers.

## 5.0 review and portability

PENDING cancellation is Shipper-only; Carrier accepts/rejects. ACCEPTED cancellation remains available to both before pickup. Domain authorization runs before lazy expiry so denied Carrier calls write nothing. Quote replay after terminal records preserves existing reusable-token semantics, with fresh constraints/signature/expiry/material checks and active-request uniqueness. No single-use nonce table.

Native MySQL OCI index/digest unchanged; removed forced ARM64 Compose platform. Registry has AMD64 and ARM64/v8 variants. Local tests verify ARM64 runtime; baseline GitHub push CI success is recorded separately. Modified CI always uploads Surefire/Failsafe/JaCoCo/API artifacts (14-day retention), with remote execution still pending for unpushed changes. Broad formatter adoption is deferred to a formatting-only change; touched methods use readable explicit steps. Global business write guard unchanged.

## 5.1 complete candidate retrieval

Owned eligible OPEN request checked before candidate reads. Availability query excludes departed/non-OPEN/confirmed trips, inactive vehicles/suspended carriers and DD-08 unavailable schedules. Same TripScheduleSql predicate is reused for booking/write schedule checks. Cargo compatibility is filtered in SQL before routing, then EligibilityPolicy remains the domain authority. No LIMIT/page truncation; batched vehicle/categories/account loading uses <=500 IDs per batch, not one query per candidate. A short repeatable-read snapshot ends before routing. evaluatedCount is the available-trip cohort before cargo filters, preserving the approved fixture example where incompatible C is evaluated but never routed. Actual25-candidate query-count regression uses7 prepared statements including actor/request authorization; no latency/benchmark claim.

## Routing modes and limits

Server configuration `backhaul.routing.mode` / BACKHAUL_ROUTING_MODE selects DISABLED (default503), FIXTURE or LIVE. LIVE requires explicit server-configured base URL (BACKHAUL_ROUTING_BASE_URL), no request-supplied URL or redirects; profile defaults driving. FIXTURE reads a finite classpath dataset routing/phase5-demo.json with explicit synthetic provenance and no geometry; unknown waypoint tuples are unavailable, never inferred from straight-line distance. No automatic LIVE->FIXTURE fallback.

Default bounds: connect2s, request/full-body5s, comparison15s, body2,000,000bytes, retries0 (maximum configurable1), concurrent comparisons1 (maximum4), queue wait1s and provider launch interval1.1s. Configuration validates bounded ranges. Public demo hosts enforce concurrency1 and interval>=1s. Body size enforced while streaming even without Content-Length; async body completion has a deadline and cancellation. Requests use explicit application User-Agent and no provider URLs/precise coordinates in application logs. Routing rejects active database transactions. Retries remain bounded and respect provider pacing.

Original origin->destination and new origin->pickup->dropoff->destination comparisons use one provider/profile and matching data_version (both absent recorded as unknown/null). Require2/4 waypoints and1/3 legs. Numeric metrics parsed as BigDecimal lexemes, meters converted to km before TC-02 canonical rounding. Preserve actual new distance when shorter, while detour remains nonnegative. Raw total/leg consistency permits at most0.5m/0.5s provider rounding difference, independently of canonical price/detour policy. Missing metrics, negative values, invalid units/types/coordinates/geometry, inconsistent dataset, errors/timeouts/oversized body are ROUTING_UNAVAILABLE; missing genuine geometry alone may remain null.

## Provider policy and attribution

Checked2026-11-27: official OSRM demo wiki permits reasonable non-commercial use at <=1request/second; operator's English excerpt requires attribution, valid User-Agent/referrer where applicable, no scraping/heavy use. Sources: https://github.com/Project-OSRM/osrm-backend/wiki/Demo-server and https://routing.openstreetmap.de/about.html. Full German policy URL was protected by an access-denied challenge; no bypass attempted. Operator's own published excerpt was readable. API syntax/units/leg/data_version contract: https://project-osrm.org/docs/v5.24.0/api/.

Any permitted LIVE smoke uses only one comparison/two sequential requests on public Berlin demo coordinates; never load-test this public service. Larger datasets require an appropriately provisioned/permitted provider, not candidate truncation or public-demo flooding. Include OSRM/OpenStreetMap/ODbL attribution and fix-the-map link in frontend handoff. Generic driving/car routing does not guarantee truck height/weight/hazmat suitability. No fabricated road/truck suitability or performance claim.

Frontend coordination uses only the private channel supplied in the conversation; personal contact information is not committed here. Final approved API handoff will identify schema version/paths/errors/privacy/source semantics without editing frontend implementation.

## Matching execution and public quotes

CandidateRetrieval/MatchingEngine are read-only. StrategyCatalog is an immutable per-call registry; Distance/Cost/Balanced implement real formulas. DECIMAL128 calculation, independent HALF_UP2 display, score DESC/detour ASC/numeric Trip ID ASC. DR-07 Distance denominator=request max; Balanced denominator=shared minimum. Basic/time/detour/budget validation reuses BookingValidation/EligibilityPolicy; no new pricing or eligibility authority. Candidate-specific failures are isolated. One fresh batched availability/revision read after routing discards stale results; no transaction spans external HTTP. New candidates arriving mid-evaluation belong to a later search, not a fictional atomic HTTP/database snapshot.

GET matches returns approved full envelope/counts/warnings and signed quotes. GET exact route re-evaluates one trip and conflicts409 if no longer eligible. Empty without provider failures200; some unavailable200 partial; all attempted unavailable503. Shared actor allowance12/minute per API instance, bounded10000 windows, atomic admission before expensive work; this does not certify a distributed quota or throughput. Current APIs implement all42 operation/path pairs and preserve Phase4 schemas/paths in phase5.json; phase4.json remains the compatibility baseline. Existing field names/ID/version/decimal strings unchanged. Quote ten-minute HMAC scope/revisions/replay are reused; submit/accept still route/revalidate outside the guard and atomically recheck/write inside.

Pre-acceptance match endpoints are generalized0.1-degree cells with generic labels; no precise Carrier label/coordinates/contact/plate. RouteView both geometry fields null because safe private-segment trimming cannot be guaranteed. Distances/durations/ETAs/source are actual evaluated data. After acceptance, existing party-authorized BookingView carries permitted geometry; admin operational views never do. A null pre-acceptance geometry must produce a labeled redacted visualization, not an invented road line. Score explanation is the approved breakdown/weights/denominator and formula; no unapproved extra public explanation field was added.

## Impact and administration

ImpactRepository reads a short repeatable-read snapshot. from<to<=asOf, with asOf=current captured snapshot only; no historical as-of input/reconstruction. Completed deliveries use deliveredAt [from,to); request cohort uses latestPickupAt [from,to) and <=asOf. Distinct confirmed noncancelled current requests are successes; Pending excluded. Carrier has no request denominator. Known original weight/volume components separately support full utilization against immutable vehicle maximum; reserved shares use advertised capacity separately. Percent units for rates/shares. Average per completed trip for utilization/shares, covered-only sums for savings/emissions. Cost uses immutable paid quote; CO2 uses accepted actual original/new metrics, including shorter new distance. Missing inputs null, negatives valid. Missing and covered counts disclosed per metric, with provenance/units/assumptions. Mixed route LIVE/FIXTURE top-level model metrics/rate null with separate source groups. SYNTHETIC baseline provenance is explicit even when the route adapter uses LIVE. No measured environmental/economic benefit claimed.

Additive V4 impact_baselines, FK RESTRICT/unique booking/check constraints, no default factors, no public editor/automatic seed. Inputs must come from reviewed synthetic/reference evidence. No baseline required for counting deliveries. User/system summary scope is authorized server-side.

AdminService reauthorizes current persisted Administrator inside unchanged DomainWrites. Rechecks target/version, OPEN trips/requests and Pending/Active bookings atomically. DR-11: any persisted OPEN trip OR outstanding booking blocks; ordinary cleanup resolves expired persisted OPEN work, not hidden cleanup in a denied command. OPEN Shipper requests alone may remain suspended/unmatchable until reactivation. User-management email/phone uses separately authorized UserView; no hash. Dedicated operational DTOs generalize both parties' endpoints, redact all geometry/contact, allow no booking actions. Same-owner APIs never become accessible to Admin through monitoring IDs. No accept/track/price/experimental-result override. Concurrent MySQL tests assert no suspended user with newly created open/pending work.

## ISO UTC JDBC correction found during analytics

Native macOS JVM default is th_TH/Asia/Bangkok. Legacy Hibernate Instant binding used a Buddhist Calendar: public Instant roundtrip appeared2026 while raw MySQL stored2569. Impact date selection exposed this previously missed defect. Pinned Hibernate SPI UtcInstantJdbcType/TypeContributor binds and extracts ISO UTC LocalDateTime for Instant entity and native-query parameters; no domain/API/time contract changed. UtcPersistenceIT asserts raw dates/microseconds for core/booking/events under explicit Thai locale and non-UTC timezone. Preserve these raw tests on dependency upgrades. Official SPI reference: https://docs.hibernate.org/orm/7.4/javadocs/org/hibernate/boot/model/TypeContributor.html . Local development audit found users/trips/bookings empty; no old records repaired. Do not automatically subtract543 years from other databases; audit any legacy data separately before a reviewed repair.

## Verification and operator commands

```sh
python3 scripts/backend.py clean verify
python3 scripts/validate-contract-artifacts.py
```

Tests exercise actual MySQL migrations/constraints/locking/rollback/UTC, Spring security/controllers, pure domain/strategy formulas, finite FIXTURE and controlled HTTP provider responses. Coverage includes all domain plus entire matching package >=80%. Public quote-to-delivery integration keeps all Phase4 race tests. Browser/frontend journeys, production HTTPS, AMD64 teammate runtime and throughput/usability experiments remain unverified.

Only after reviewing the selected provider's current usage policy and obtaining an appropriate noncommercial allowance, opt in to one bounded live journey (eight requests paced>=1.1s, no retries/fallback/load test):

```sh
python3 scripts/backend.py test-compile dependency:build-classpath -Dmdep.outputFile=target/smoke-classpath.txt -DincludeScope=test
python3 scripts/live-backend-smoke.py --provider https://router.project-osrm.org
```

CLI uses isolated Testcontainers MySQL, public Berlin coordinates and synthetic future Dec10 shipment scheduling; application Clock fixed to invocation UTC, not a real shipment. Requires Docker, network and Java21; target classpath must be rebuilt after dependency changes. Report target/live-backend-flow-smoke.json omits tokens/contact/geometry. Public demo must never be used for the full candidate dataset/performance study; use a permitted provisioned provider. Final exit evidence supersedes the earlier public-flow smoke for corrected raw UTC storage.

Frontend handoff: docs/17-PHASE5-API-HANDOFF.md. RTM: docs/16-PHASE5-TRACEABILITY.md. Independent review evidence: tests/reports/milestone-5.9. No Phase6 implementation/Phase8 experiments/deployment/merge authorized by this work.


## Independent-review follow-up (2026-11-28)

Published reviewed baseline87b8f29ea8b33cff97b3ca562161dcfbdc66f09e passed remote Actions46020869218 including report upload. Historical milestone reports describe their original runs and remain unchanged. New authorized Administrator rule rejects own account and last ACTIVE Administrator suspension under the existing guard/current actor/target/count; existing DR11 work blockers/reactivation/DTO fields unchanged. Actual additional concurrency tests and local gates are in tests/reports/phase5-independent-review. Operator-only reproducible FIXTURE seeding: docs/18-SYNTHETIC-DEMO.md. New patch remains owner-committed/pushed for fresh CI and independent main-target PR review; no auto merge. Full-search latency/provider capacity verification is explicitly pending Phase7–8, with no public OSRM load test.
