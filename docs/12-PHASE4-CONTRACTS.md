# Phase 4 implementation contracts

Milestone 4.0 | Authorized technical clarifications | 2026-11-27 Asia/Bangkok

เอกสารนี้ปิด implementation gaps ตามคำอนุมัติ Phase 3 / DD-01–09 และ Phase 4 ของผู้ใช้ ไม่เปลี่ยน FR/NFR/BR/US/UC/AC เดิม อ่านร่วมกับ 03/05/06/07/08 และ Decision Log TC-01–12 เมื่อมีรายละเอียดต่างระดับ ให้ใช้ clarification นี้ประกอบ baseline ไม่ใช้เป็นสิทธิ์เพิ่ม scope

## 1. Phase boundary and domain ownership

Phase 4 implements accounts, vehicles, trips, requests, booking/tracking/expiry and the reusable validation foundation: EligibilityPolicy, TimeWindowEvaluator, CostCalculator, RoutingService port, RouteMetrics, FreightQuote and SignedQuoteService. Public matching search, ranking, concrete matching strategies, live OSRM and React remain Phase 5/6. Test doubles are explicit test-scoped adapters; missing live adapter must never silently activate fixtures. No public test-quote endpoint. Booking integration tests issue scoped signed tokens internally using the same signer/verifier contract.

Use feature packages account/vehicle/trip/shipment/booking/routing/shared. The booking application orchestrates transactions through inward-facing read/repository ports; trip/vehicle/shipment domain objects do not import booking application or persistence. Reusable eligibility/time/cost policies belong to booking.domain.validation and are reusable by Phase 5 matching; matching does not own Phase 4 booking invariants. Domain has no Spring/JPA/HTTP dependency. Persistence records map explicitly to domain objects.

Retain the approved abstract User and Carrier/Shipper/Administrator hierarchy. User owns common identity, active-status and profile invariants; role subtypes implement immutable authorization capability policies through `allows(Permission)` for the existing SRS permission matrix. `requirePermission` checks ACTIVE plus that policy; resource ownership is separately checked with current persisted owner identity. This is server-side authorization behavior, not marker inheritance or a new permission scheme. Spring Security coarse RBAC and application ownership checks remain mandatory. No role mutation, admin booking bypass or extra subtypes. No material hierarchy redesign is authorized by this clarification.

## 2. Canonical decimal arithmetic

Construct BigDecimal from decimal text (provider numeric conversion through a documented decimal representation), never from a binary double constructor. Reject NaN/Infinity/exponent notation in write decimal strings. Write inputs with scale beyond the contract are rejected, not silently rounded. Canonical outputs are plain decimal strings with the specified fixed scale, no grouping separators or negative zero. Validate overflow before persistence.

| Quantity | Contract |
|---|---|
| Money / base price / quoted amount | DECIMAL(14,2), THB; HALF_UP only at derived amount boundary |
| Detour rate | DECIMAL(12,2), THB/km |
| Weight / volume | DECIMAL(12,3), kg/m³ |
| Distance | DECIMAL(12,3), km; provider distances converted to km then HALF_UP to 3 places |
| Input coordinates | DECIMAL(9,6), degrees; lat [-90,90], lon [-180,180] |
| Duration | Decimal seconds, 6 fractional places, nonnegative, maximum 999999999.999999; provider conversion HALF_UP to microseconds |
| Emission factors | DECIMAL(12,6), kg CO2/km; Phase 5+ |

Canonicalize Do and Dn independently first. Then Da=max(0,Dn−Do), scale 3; C=HALF_UP(base+Da×rate,2). Apply hard detour and budget limits to these canonical values. Sign, compare, persist and expose exactly those same values. Equality uses numeric compareTo, not BigDecimal.equals scale identity. Example: raw Do=1.0004, Dn=1.0005 km -> canonical 1.000/1.001 -> Da=0.001 km. With base=0.00 and rate=20.00, C=0.02 THB. Da remains zero when Dn<Do, but actual canonical Dn is retained for impact modeling.

Score contract for Phase 5 only: use BigDecimal with MathContext.DECIMAL128 (34 significant digits, HALF_EVEN for intermediate division), exact decimal weights 0.45/0.35/0.20. Do not round factors or score to display precision before sorting. Distance-only denominator=request max; Balanced denominator=min(carrier max,request max). Compare calculation-precision score DESC, canonical detour ASC, numeric positive Long trip ID ASC; no epsilon equivalence. Display score HALF_UP to 2 decimal places. Numeric display values must not be used by clients to reorder results. This defines finite calculation precision explicitly; it does not claim infinite-precision division.

## 3. Time and ETA semantics

Accept RFC3339 timestamps with explicit UTC offset, up to 6 fractional digits; reject absent offset, leap-second text, invalid calendar dates and excess precision. Store UTC DATETIME(6), use Instant in domain, output exactly 6 fractional digits plus Z. Normalize injected Clock instants to microseconds at command entry and re-read Clock inside the write guard. UI displays Asia/Bangkok; no implicit host timezone.

Let t0=trip departure, legs L0=origin→pickup, L1=pickup→dropoff, L2=dropoff→destination. Pickup start=max(t0+L0,earliestPickup). Pickup complete=pickup start+900s. Dropoff arrival=pickup complete+L1. Delivery complete=dropoff arrival+900s. Trip arrival=delivery complete+L2. `estimatedPickupAt` means pickup start; `estimatedDeliveryAt` means delivery complete; `estimatedTripArrivalAt` means final original destination arrival. Earliest/latest pickup bounds apply to pickup start inclusively; delivery complete<=delivery deadline; trip arrival<=latest arrival.

Create/edit OPEN trip requires departure>now and departure<latest arrival. Create/edit OPEN request requires earliest<=latest<deadline and latest>=now. Pending request expires only when now>latestPickup; OPEN trip expires when now>=departure. Submit token valid only while now<expiresAt. These equality cases have dedicated tests. Accepted/PICKED_UP/IN_TRANSIT never auto-expire for these deadlines; no-show recovery remains outside MVP.

Vehicle schedule uses half-open planned intervals [departure,latestArrival). Overlap is a.start<b.end AND b.start<a.end. Under DD-08, compare against OPEN/RESERVED/IN_PROGRESS/COMPLETED trips, excluding the edited trip itself; CANCELLED/EXPIRED do not block planned intervals. An overdue RESERVED/IN_PROGRESS trip also makes its vehicle unavailable even when the proposed interval does not overlap. Logical completion at cargo delivery does not release the original planned interval early. Adjacent intervals are permitted.

## 4. Versioned route evidence

The normative structural contract is `contracts/route-metrics-v1.schema.json` (JSON Schema 2020-12, schemaVersion 1.0.0). Distances/durations are canonical strings; geometries are GeoJSON LineString in longitude/latitude order or null when genuinely unavailable. Each comparison has exactly three new-route leg durations in fixed waypoint order. Missing distance/duration is routing unavailable, not zero; geometry alone can be unavailable while metrics remain usable. Do not create synthetic geometry to satisfy the schema.

`computedAt` is route acquisition/calculation completion time; `evaluatedAt` is policy/ETA evaluation time using a particular trip/request snapshot. Both are real instants from Clock and cannot be future-dated relative to the snapshot. source.kind is LIVE or FIXTURE; source.provider/profile are nonblank; datasetVersion is a known provider value or null. FIXTURE requires fixture=true and a nonblank fixtureId; LIVE requires fixture=false and fixtureId=null. A comparison must use one source/profile/dataset context for both original and new routes. Stored evidence is internal/private; never return this JSON directly through an API DTO.

Schema validation does not prove cross-field equations. Domain validates detour equation, ETA equations, coordinate ranges, source consistency and precision. `accepted_route_metrics_json` stores current accepted evidence separately; immutable submitted quote/evidence is never overwritten. JSON remains evidence; relational distances/amount/revisions are authoritative indexed fields and must agree with the evidence. Fixtures have explicit provenance and are never reported as live results.

## 5. Signed submit quote

Use HMAC-SHA256 with at least 256 bits of environment-supplied secret; no hardcoded fallback. Token is purpose-specific signed data, not an authentication JWT. Format `base64url(payloadBytes).base64url(mac)` with unpadded encoding; MAC over the exact payload bytes, constant-time verification, maximum token size 8192 bytes, strict field allowlist and version="1". All payload members use JSON strings, including version; generated payload uses canonical field order and exact byte encoding. Payload contains purpose=BOOKING_SUBMIT, actorId, requestId, tripId, trip/request/vehicle contentRevision strings, canonical amount/detour strings, issuedAt, expiresAt=issuedAt+10 minutes and cryptographically random nonce. Do not embed route geometry, addresses, contacts or password data. Verify purpose, actor, IDs, signature, field types, timestamp order and expiry before accepting token contents. Replay cannot create duplicate booking because active-request uniqueness/state checks run under guard.

At accept, token expiry is irrelevant after valid submit; compare the immutable quote snapshot against freshly calculated canonical amount/detour and all quoted content revisions. Geometry-only changes are not material if canonical amount/detour/revisions and time constraints still pass. State-only rowVersion changes do not increment contentRevision. Route unavailable while still valid leaves PENDING; never accept a client-supplied amount. External routing and BCrypt work run outside the business write guard.

## 6. Booking projection and privacy matrix

BookingView retains id/tripId/requestId/status, quotedAmountThb/quotedAt, cargoCapacity, estimatedRouteSummary, timestamps, rowVersion and allowedActions. Add `cargo` (name,category,capacity), `shipment` (pickup,dropoff,earliestPickupAt,latestPickupAt,deliveryDeadlineAt), `priceInformation` (currency=THB,basePriceThb,detourRateThbPerKm,detourKm,quotedAmountThb,quotedAt), `contacts` (carrier/shipper or null) and `visibility` (locationPrecision,geometryRedacted,contactsVisible). Price policy is snapshotted in FreightQuote/bookings, not read from a potentially edited historical trip. Exact field names are shared with the OpenAPI contract generated in Phase 4.

Implementation detail for TC-04/TC-11: freeze a private immutable input snapshot at submit (cargo name/category/capacity, request pickup/dropoff/windows, original trip endpoints/schedule, vehicle type and price policy). Historical projections read this snapshot, never later mutable Trip/Request values. Contacts are looked up only when the active-state privacy matrix permits them. Persist as versioned `booking_input_snapshot_json` alongside immutable route evidence, through an additive migration; never expose the raw JSON. Legacy rows lacking a snapshot are explicitly unavailable rather than reconstructed from potentially changed data. New application bookings require a snapshot. This implements existing truthful-history/privacy requirements without new roles, states or public features.

Location projection is either `ExactLocation{precision:EXACT,label,latitude,longitude}` or `GeneralizedLocation{precision:APPROXIMATE,gridCell:{south,west,north,east},label:"Approximate area"}`. GeneralizedLocation has no raw label, exact coordinate or street/address field. Build grid cells by floor(coordinate/0.1)*0.1 with 0.1-degree bounds; this is a display/privacy cell, never routing evidence or road distance. No reverse-geocoding inference or untrusted raw label reuse. Geometry is omitted/null when the projection cannot reliably exclude private segments; visibility must explain redaction. Generalized visuals must never be presented as actual route geometry.

| Viewer / state | Cargo / windows / agreed price | Request pickup/dropoff | Carrier original endpoints | Counterparty contacts | Original/new geometry |
|---|---|---|---|---|---|
| Owning Shipper, PENDING | full | own exact | approximate | null | null/redacted |
| Owning Carrier, PENDING | full (AC-53) | approximate | own exact | null | new null; original only own data |
| Both parties, ACCEPTED/PICKED_UP/IN_TRANSIT | full | exact needed operational data | exact needed operational data | name/phone only | available authorized geometry |
| Both parties, DELIVERED | full history | authorized exact history | authorized exact history | null | authorized history geometry |
| REJECTED/CANCELLED | full history for parties | Shipper own exact; Carrier approximate | Carrier own exact; Shipper approximate | null | private cross-party geometry null |
| Admin operational booking projection (Phase 5) | necessary operational data | approximate | approximate | null | null |
| Unrelated user / wrong resource owner | no representation, 404 | none | none | none | none |
| Wrong role / unauthenticated | 403 / 401 | none | none | none | none |

Admin user-management projections remain separately authorized per approved UserView; this does not grant booking commands. Contact fields never include email/password hashes. Own profile still exposes own email/phone. Nested request IDs never grant Carrier access to Shipper-only RequestView. Projection tests assert both permitted fields and absence of forbidden fields recursively, including raw geometry JSON, labels and history. Responses carrying sessions, quotes, personal/operational data use Cache-Control:no-store; logging excludes tokens, phone, precise labels/coordinates and geometry. allowedActions is advisory and every command re-authorizes current persisted state.

## 7. Input, version and error contracts

IDs are positive decimal strings within signed BIGINT; rowVersion/contentRevision are nonnegative decimal strings within signed BIGINT. No leading zeros except version zero, no signs/exponents/fractions. Domain uses Long/long. Edits require rowVersion; commands permit optional rowVersion and still guard current state. JSON number versions are invalid. Status/revisions/remaining capacity/ownership are never mass assigned.

Phone accepts E.164 `^\+[1-9][0-9]{7,14}$` or Thai domestic `^0[1-9][0-9]{7,8}$`. Strip ASCII spaces, hyphens and parentheses only; normalize Thai domestic by replacing leading 0 with +66; reject other punctuation/extensions/letters, missing phone or values outside these patterns. Store normalized E.164, max 16 characters including + (DB length 32 retained). This checks supported syntax, not carrier allocation or phone ownership.

Names/cargo/location labels are trimmed nonblank within existing lengths. Email is trimmed and lowercased with Locale.ROOT, valid <=254; uniqueness is canonical stored value. License plate is trimmed/uppercased Locale.ROOT and owner-local unique. Avoid accent-insensitive SQL equality merging distinct normalized labels/emails: use explicit binary collation for these canonical unique fields. Password is at least 8 Unicode code points and at most 72 UTF-8 bytes; never trim/lowercase or log it. Cargo hazardous/temperature flags must both be explicitly false. Empty edits, unknown write fields, null required fields, duplicate categories and malformed decimal/date/version strings return 400 without state changes. Merged edits revalidate all invariants, not only patched fields. PATCH merges supplied top-level fields; supplied nested value objects replace the whole value and require their mandatory members. `originalLoad:null` clears both optional quantities; an object may provide one known quantity and leave the other unknown. No-op content changes retain contentRevision; rowVersion still follows persistence updates.

User rejection reason allowlist: CARRIER_REJECTED. Cancel reasons: SHIPPER_CANCELLED or CARRIER_CANCELLED according to actor, plus PLAN_CHANGED. Omitted reason defaults to the action/actor-specific code. System-only reasons: STALE_QUOTE, TRIP_RESERVED, EXPIRED. Clients cannot submit system reasons or the other actor's code. Other transition events use reasonCode=null. actorKind USER requires actorUserId; SYSTEM requires null actorUserId. Audit creation previousStatus=null, nextStatus=PENDING; later events have actual previous/next values and deterministic event-ID order.

All errors have `{code,message,fieldErrors,traceId}`; fieldErrors=[] when not a field error. Fields are `{field,message}` and never include rejected sensitive values. traceId is a generated opaque correlation ID, also returned in X-Trace-Id. Optional `resource` is a privacy-filtered BookingView only for owned state conflicts; never leak resource existence before authorization. 400 validation, 401 authentication, 403 role/CSRF, 404 missing/not owned, 405 METHOD_NOT_ALLOWED with Allow, 415 UNSUPPORTED_MEDIA_TYPE for HTTP protocol errors, 409 state/version/duplicate/quote conflict, 429 rate limit, 503 routing unavailable, 500 unexpected rollback. Generic credential errors do not reveal account existence/status. Existing 08 error codes remain; REQUEST_EXPIRED/TRIP_EXPIRED/QUOTE_INVALID are not new HTTP codes: use INVALID_STATE/STALE_QUOTE with safe messages and event reason EXPIRED where relevant.

## 8. Transaction outcomes and expiry precedence

Authenticate/authorize before disclosing or cleaning an unrelated resource. A pure validation/permission/version failure writes nothing. Under the guard, use typed transaction outcomes returned to the controller after commit; do not throw a rollback-triggering exception to represent an intentionally committed expiry or stale rejection. Unexpected persistence/domain failure rolls back all changes including events.

| Situation | Required write outcome | HTTP result |
|---|---|---|
| Invalid input/signature/owner/role before mutation | no writes | 400/401/403/404 or 409 STALE_QUOTE for invalid submit token |
| Eligible submit | insert PENDING + creation event; request PENDING_BOOKING; capacity unchanged | 201 |
| Expiry reached during authorized command | guarded cleanup, reject due Pending with SYSTEM EXPIRED, reopen/expire affected requests; commit | 409 INVALID_STATE |
| Pending material quote changed | guarded re-read; reject STALE_QUOTE, request OPEN/EXPIRED, event; commit | 409 STALE_QUOTE |
| Route timeout/failure while Pending still valid | after guarded expiry recheck, no booking mutation | 503 ROUTING_UNAVAILABLE, retry allowed |
| Another acceptance won | no second acceptance; retain winner and already-committed competing rejection | 409 BOOKING_CONFLICT |
| Successful accept | ACCEPTED/RESERVED/BOOKED + snapshot reservation + reject other Pending + all events atomically | 200 |
| Unexpected error midway | rollback entire transaction | 500 without stack/secrets |

If route failure and expiry coincide, current guarded expiry wins: commit cleanup then 409, not stale 503. For signature-invalid/unauthorized calls do not mutate resources based on untrusted token fields. Scheduler and explicit commands perform cleanup; GET derives effective expiry and redacted allowedActions without persistence. Do not hold the guard while routing. After acquiring it, re-read current actor/account/vehicle/trip/request/booking, check material input revisions and recompute ETA against current clock before any reservation. New snapshot while routing was running -> return conflict or refetch/revalidate outside lock, never commit stale validation. Repeated accept/cancel returns 409 and adds no event/capacity adjustment.

## 9. Milestone verification and scope

Add technical regression cases without renumbering AC: canonical-rounding counterexample; ETA waiting/loading/unloading and exact expiry equality; rowVersion string overflow/format; all privacy matrix cells; committed expiry/stale 409 vs rollback; routing failure vs expiry; overlapping COMPLETED planned interval vs adjacent interval; quote actor/signature/tamper/replay and no public test endpoint; JSON Schema valid LIVE/FIXTURE/missing geometry and invalid cross-field evidence; polymorphic permissions match existing role matrix. Map to BR-01–48, AC-01–23/44–64, AC-41/42/54 and DT-02–18 where applicable. Strategy execution remains Phase 5. This document defines expected behavior; executable validation results belong in milestone reports and PROGRESS.md.

## Phase 5 review alignment (existing contracts)

ISSUE-01: owning Carrier may ACCEPT/REJECT a PENDING booking, not CANCEL it; owning Shipper may CANCEL it. ACCEPTED cancellation remains available to both before pickup. This enforces the existing approved lifecycle, not a new API field/role. Denied commands must not perform lazy expiry cleanup or write events/capacity changes.

TC-11 replay: nonce is not persisted as a single-use key. A replay while any Pending/active booking exists for the request conflicts. After terminal REJECTED/CANCELLED and resource reopening, the same unexpired, scoped, materially unchanged token may submit a new historical booking after full fresh route/eligibility revalidation. Expired/materially changed tokens fail; completion/unavailable resources cannot be reopened by replay. Repeating cancel/accept on the same terminal booking remains409. No single-use requirement is introduced.
