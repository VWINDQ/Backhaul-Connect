# Backhaul Connect — REST API Specification
Phase 3 | v1.1 | Approved contract with milestone 4.0 clarifications (not running endpoints)

Base `/api/v1`, JSON UTF-8, same-origin HTTPS in deployment, session cookie + CSRF for all unsafe methods. IDs serialized as positive decimal strings; rowVersion/contentRevision as nonnegative decimal strings; monetary/capacity/distance decimals as strings at canonical DB precision, timestamps ISO-8601 UTC (offset accepted on input); score numeric 0–100 rounded to two decimals for display only. Server owns IDs/status/remaining capacity/owner/role except role at register. Reject unknown write fields. Use DTOs, never expose ORM entities. All protected endpoints require active account; actor comes from session, not request body. Paths below omit base prefix. `GET` must not perform business mutations; derive effective expiry in read response, persist via expiry worker or relevant write transaction. Responses shown are illustrative contracts, not executed HTTP calls.

## 1. Response conventions
Single resource: resource JSON object; creation 201 + Location; commands 200 with updated resource except logout 204. Lists: `{items: [...], page: 0, size: 20, total: 100}`; defaults page=0,size=20,max=100; stable order createdAt DESC,id DESC (history ascending event ID); status filter enum optional. Query page/size validated. Errors: `{code:"VALIDATION_ERROR", message:"Invalid input", fieldErrors:[{field:"cargo.capacity.weightKg",message:"Must be positive"}], traceId:"..."}`. No stack traces. Error statuses 400 invalid input/enum, 401 unauthenticated, 403 role/CSRF, 404 missing or not owned, 409 state/duplicate/stale/version conflict, 429 rate limited, 503 routing unavailable, 500 unexpected rollback. Use stable machine codes. Return 409 after stale quote rejection committed (do not throw inside transaction causing rollback); return current safe booking status or allow refetch. Partial matching is 200 with warnings. No blind retry of state-changing requests.

## 2. Endpoint catalogue
| Method | Path | Actor | Operation / success | FR |
|---|---|---|---|---|
| GET | /auth/csrf | All | CSRF token/header name 200 | 02–03 |
| POST | /auth/register | Guest | create Carrier/Shipper 201, no auto-login | 01 |
| POST | /auth/login | Guest | establish session 200 UserView; rotate session | 02 |
| POST | /auth/logout | Member | invalidate session 204 | 02 |
| GET | /me | Member | current UserView | 03–04 |
| PATCH | /me | Member | edit name/phone, version check 200 | 04 |
| POST | /vehicles | Carrier | create vehicle 201 | 05,08 |
| GET | /vehicles | Carrier | own vehicles 200 list | 06 |
| GET | /vehicles/{id} | Carrier | own vehicle | 06 |
| PATCH | /vehicles/{id} | Carrier | edit own vehicle 200 | 07–08 |
| POST | /vehicles/{id}/deactivate | Carrier | deactivate if no blockers 200 | 07 |
| POST | /trips | Carrier | create OPEN 201 | 09,12 |
| GET | /trips | Carrier | own trip list | 10,13 |
| GET | /trips/{id} | Carrier | own trip | 10 |
| PATCH | /trips/{id} | Carrier | edit OPEN if no outstanding booking 200 | 11–12 |
| POST | /trips/{id}/cancel | Carrier | cancel eligible OPEN trip 200 | 11 |
| POST | /requests | Shipper | create OPEN 201 | 14,17 |
| GET | /requests | Shipper | own requests list | 15 |
| GET | /requests/{id} | Shipper | own request | 15 |
| PATCH | /requests/{id} | Shipper | edit OPEN and no outstanding booking 200 | 16–17 |
| POST | /requests/{id}/cancel | Shipper | cancel eligible OPEN request 200 | 16 |
| GET | /requests/{id}/matches?strategy=BALANCED | Shipper | evaluate eligible trips; ranked results | 18–24 |
| GET | /requests/{id}/matches/{tripId}/route?strategy=BALANCED | Shipper | re-evaluate exact candidate; route + quote; 409 if no longer eligible | 25–29 |
| POST | /bookings | Shipper | submit quote token, create PENDING 201 | 30 |
| GET | /bookings?status=PENDING | Carrier/Shipper | own accessible bookings (carrier incoming by status) | 31,38 |
| GET | /bookings/{id} | Carrier/Shipper | own booking | 31,38 |
| POST | /bookings/{id}/accept | Carrier owner | ACCEPTED + synchronized states | 32–34 |
| POST | /bookings/{id}/reject | Carrier owner | REJECTED from PENDING | 32 |
| POST | /bookings/{id}/cancel | Carrier/Shipper owner | legal cancellation | 35–36 |
| POST | /bookings/{id}/pickup | Carrier owner | PICKED_UP | 37,40 |
| POST | /bookings/{id}/start-delivery | Carrier owner | IN_TRANSIT | 37,40 |
| POST | /bookings/{id}/deliver | Carrier owner | DELIVERED | 37,40 |
| GET | /bookings/{id}/history | Carrier/Shipper | accessible history | 38–39 |
| GET | /impact/me?from=...&to=... | Carrier/Shipper | scoped summary | 41–46 |
| GET | /admin/users | Admin | account list | 47 |
| POST | /admin/users/{id}/suspend | Admin | guard no open work | 48 |
| POST | /admin/users/{id}/reactivate | Admin | account ACTIVE | 48 |
| GET | /admin/trips | Admin | monitored trips | 49 |
| GET | /admin/requests | Admin | monitored requests | 49 |
| GET | /admin/bookings | Admin | monitored bookings | 49 |
| GET | /admin/impact?from=...&to=... | Admin | system summary | 50 |
| GET | /health | All | minimal health, no details | NFR |

Landing page is public frontend route, not API. FR-13 expiry is automatic internal service, not a public mutation endpoint. No admin bypass of booking or edit operations. Session CSRF token may refresh after login/logout. Map tiles loaded with attribution by client; no separate map API needed.

## 3. DTO dictionary (required unless marked optional)
| DTO | Fields | Validation |
|---|---|---|
| RegisterInput | name,email,password,phone,role | name 1–120; email valid <=254 canonical lower; password >=8 and <=72 UTF-8 bytes (BCrypt); phone <=32 supported format; role CARRIER/SHIPPER |
| LoginInput | email,password | same normalization; generic invalid credentials |
| UserView | id,name,email,phone,role,status,rowVersion | only self or authorized admin; no hash |
| ProfilePatch | name?,phone?,rowVersion | at least one editable field; no email or role change |
| Location | label,latitude,longitude | nonblank <=255; decimals <=6 scale and range; Thailand only as declared scope; no claim geofence certified |
| Capacity | weightKg,volumeM3 | <=3 scale; positive inputs, remaining may be zero |
| VehicleInput | licensePlate,vehicleType,maximumCapacity,supportedCargo | enum PICKUP_TRUCK/TRUCK, categories unique GENERAL/AGRICULTURAL, nonempty; plate 1–32 |
| VehicleView | id,vehicleType,licensePlate,maximumCapacity,supportedCargo,active,rowVersion | owner only |
| TripInput | vehicleId,origin,destination,departureAt,latestArrivalAt,advertisedCapacity,maxDetourKm,basePriceThb,detourRateThbPerKm,originalLoad? | future departure, departure<latestArrival, distinct endpoints, <= real available, positive detour, nonnegative price/rate, optional original load each known component |
| TripView | id,vehicleId,origin,destination,departureAt,latestArrivalAt,advertisedCapacity,remainingCapacity,maxDetourKm,basePriceThb,detourRateThbPerKm,originalLoad?,status,rowVersion | owner only |
| CargoInput | name,category,capacity,requiresTemperatureControl,isHazardous | 1–120, category enum, positive, both flags false; declarations not certification |
| RequestInput | cargo,pickup,dropoff,earliestPickupAt,latestPickupAt,deliveryDeadlineAt,budgetThb,maxDetourKm | distinct coords, earliest<=latest<deadline; latest pickup not passed; positive budget/detour |
| RequestView | id, cargo,pickup,dropoff,earliestPickupAt,latestPickupAt,deliveryDeadlineAt,budgetThb,maxDetourKm,status,rowVersion | owner only |
| EditInput | subset of corresponding mutable input + rowVersion | at least one edit; no actor/status/capacity overrides; trip vehicle reassignment not supported in MVP (cancel/recreate); revalidate entire merged object |
| MatchResult | tripId,vehicleType,routeSummary,availableCapacity,score,strategy,scoreBreakdown,estimatedCostThb,detourKm,estimatedPickupAt,estimatedDeliveryAt,quoteToken,quoteExpiresAt | no unrelated phone/plate/precise carrier address; quote authoritative server-generated |
| ScoreBreakdown | distanceScore,costScore,capacityScore,weights,distanceDenominatorKm | factor 0–1, exact strategy denominator identified, weights sum 1; balanced shared max, distance-only request max |
| RouteView | tripId,originalDistanceKm,newDistanceKm,detourKm,originalGeometry,newGeometry,legDurationsSeconds,estimatedPickupAt,estimatedDeliveryAt,estimatedTripArrivalAt,estimatedCostThb,source,computedAt,quoteToken,quoteExpiresAt | generalized carrier endpoints/geometry until accepted (trim/redact private start/end segments, label visualization); route calculation uses actual coords server-side. Geometry GeoJSON LineString lon/lat, source LIVE/FIXTURE; route metrics authoritative for estimation only |
| BookingSubmit | requestId,tripId,quoteToken | signed, scoped, expires in 10 min; no client price/capacity/status |
| BookingView | id,tripId,requestId,status,quotedAmountThb,quotedAt,cargoCapacity,cargo,shipment,priceInformation,contacts,visibility,estimatedRouteSummary,createdAt,updatedAt,acceptedAt?,deliveredAt?,rowVersion,allowedActions | actions derived by actor/state and time, not authorization replacement; accepted parties see needed contact and location fields, pending parties redacted |
| StatusEventView | id,previousStatus?,nextStatus,actorKind,actorUserId? (authorized parties only),occurredAt,reasonCode? | ordered append-only |
| CommandInput | reasonCode? for reject/cancel, rowVersion? | controlled codes; no arbitrary status; server checks fresh state and optional supplied version |
| ImpactView | from,to,asOf,completedShipments,successfulMatches?,matchingCohortSize?,matchingSuccessRate?,weightUtilization?,volumeUtilization?,reservedWeightShare?,reservedVolumeShare?,estimatedCostSavingsThb?,estimatedCo2AvoidedKg?,benefitedShippers,metricCoverage,assumptions,sourceKinds | null means unavailable; scope and coverage required, never replace missing with zero; mixed fixture/live separate |

CSRF token response `{token,headerName}`; send header returned by API. State-changing commands use JSON body `{}` when no reason/version needed. `rowVersion` on edits required; outdated version 409 VERSION_CONFLICT. Server controls canonical rounding. Score factors may be numeric with full internal precision; client must not re-rank using rounded display score.

## 4. Example flows (synthetic)
### Create shipment request
POST /requests
```json
{"cargo":{"name":"Longan","category":"AGRICULTURAL","capacity":{"weightKg":"300.000","volumeM3":"1.200"},"requiresTemperatureControl":false,"isHazardous":false},"pickup":{"label":"Lamphun demo","latitude":"18.570000","longitude":"99.010000"},"dropoff":{"label":"Bangkok demo","latitude":"13.750000","longitude":"100.500000"},"earliestPickupAt":"2026-12-10T01:00:00Z","latestPickupAt":"2026-12-10T04:00:00Z","deliveryDeadlineAt":"2026-12-10T14:00:00Z","budgetThb":"2500.00","maxDetourKm":"50.000"}
```
Coordinates and dates are fixtures, not actual route verification; seed dates relative to injected Clock for repeatable future-valid tests.

### Match results
GET /requests/42/matches?strategy=BALANCED
Response envelope `{requestId:"42",strategy:"BALANCED",items:[MatchResult...],evaluatedCount:4,eligibleCount:3,routingUnavailableCount:0,partial:false,warnings:[],evaluatedAt:"...",sourceKinds:["FIXTURE"]}`. Match all eligible candidates (not paginated before scoring); can paginate after full ranking if needed, preserve deterministic ordering. Truck B (61.20), A (60.30), D (29.33 rounded; exact D ~29.3333), C filtered. Return actual per-candidate score and quote only if computed. Distance strategy score uses request max per DR-07; cost ranks lowest; Balanced uses shared limit. All route failures -> 503 ROUTING_UNAVAILABLE; some unavailable -> 200 partial=true with warning; none eligible and no unavailable -> empty list and clear empty state. No booking side effects.

### Submit and confirm
POST /bookings `{ "requestId":"42", "tripId":"101", "quoteToken":"<opaque signed token>" }` -> 201 BookingView with PENDING, no reserve. POST /bookings/501/accept `{}` -> 200 ACCEPTED, trip RESERVED, request BOOKED (can refetch). Competing pending rejected atomically. If stale quote -> 409 STALE_QUOTE, booking REJECTED if was pending and relevant material changed; if route temporary failure -> 503, pending remains when valid; if already accepted by another booking -> 409 BOOKING_CONFLICT. No client-controlled acceptance price. Reject/Cancel/Track commands enforce transition matrix in SDS and decision overlay. Repeated cancel -> 409 without additional release. 401/403/404 as appropriate. If expiry happens during command, commit expiry and report conflict, not rollback expiry.

## 5. Errors and acceptance mapping
| Error code | HTTP | Example | AC |
|---|---|---|---|
| VALIDATION_ERROR | 400 | negative capacity, invalid time | 08,13–18 |
| DUPLICATE_EMAIL | 409 | canonical email exists | 02 |
| UNAUTHENTICATED | 401 | bad login/no session/suspended session | 04,70 |
| FORBIDDEN | 403 | wrong role or CSRF | 06,69 |
| NOT_FOUND | 404 | unrelated resource | 09,22 |
| VEHICLE_UNAVAILABLE / TRIP_OVERLAP | 409 | conflict with active trip | 10,15 |
| INVALID_STATE / VERSION_CONFLICT | 409 | edit blocked, illegal transition | 19,60,64 |
| MATCH_NOT_ELIGIBLE | 409 | route no longer fits | 49 |
| STALE_QUOTE | 409 | quote changed/expired on submit; pending rejected on material change | 54 |
| BOOKING_CONFLICT | 409 | another accepted or duplicate request | 48,55,56 |
| ROUTING_UNAVAILABLE | 503 | no route data | 42 |
| ACCOUNT_HAS_OPEN_WORK | 409 | suspend blocked | 71 |
| RATE_LIMITED | 429 | expensive/abusive requests | NFR |

API catalogue maps all FR (including FR-13 internal expiry). Test exact request/response, HTTP status, CSRF/ownership, negative cases, rollback and audit. API design is Markdown contract; generate machine-readable OpenAPI from agreed DTOs in Phase 4 and verify against this document; not generated or validated here.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).

## Milestone 4.0 normative additions
Use 12-PHASE4-CONTRACTS.md sections 2–8 for exact arithmetic/ETA/phone/version/reason/error contracts and the actor/state privacy matrix. BookingView shipment/cargo/priceInformation fields are required privacy-filtered projections; contacts is null unless the matrix permits name/phone. Location projection has EXACT/APPROXIMATE discriminator; never include raw precise label/coordinates in approximate projections. Geometry can be null only for real unavailability/redaction with explicit visibility flags; no fabricated route. Route evidence JSON is private and cannot be directly returned.

All dates output UTC with six fractional digits. General lists remain paginated; booking/history ownership is enforced before projection. Error fieldErrors always exists (possibly []); X-Trace-Id matches traceId. No-store applies to operational/personal/quote/session responses. Profile/Trip/Vehicle/Request patch requires version string. Command version, if provided, is also string. Final accepted party details never grant access to the other user's raw owner-only resources. Phase 4 has no public matching or test-quote issuance endpoint; its Booking integration tests use internally signed fixture quotes.

## Phase 4 executable API contract

The implemented-only OpenAPI 3.1 contract is `../backend/src/main/resources/openapi/phase4.json`, exposed through authenticated `/v3/api-docs` by Phase4OpenApi. ApiContractHttpIT compares all 32 Phase 4 operation/path pairs with actual controller mappings and exports real synthetic HTTP responses for JSON Schema validation; no public quote/matching endpoint is introduced. History uses the common `{items,page,size,total}` envelope and ascending event ID. Optional fields serialize as explicit null when unavailable/redacted. Malformed HTTP methods/content types use the same safe error body with 405 METHOD_NOT_ALLOWED (Allow header) / 415 UNSUPPORTED_MEDIA_TYPE; these protocol errors do not change business requirements. Privacy matrix and cross-field equations still require domain/integration validation beyond structural schemas. See scripts/validate-contract-artifacts.py and milestone 4.8 actual report.


## Phase 5 implementation status (approved scope, no baseline field changes)

Current implemented contract extends the preserved Phase4 source as `../backend/src/main/resources/openapi/phase5.json`:42 operations, including approved matches/exact route, scoped Impact and Administrator endpoints. Existing32 Phase4 operation definitions/schemas are semantically preserved and regression checked. New nested projection details, units/null/source/geometry/rate-limit behavior and frontend integration examples are documented in `17-PHASE5-API-HANDOFF.md`; technical execution in `15-PHASE5-IMPLEMENTATION.md`. Public quotes are now issued only by matching/route APIs, not a test endpoint. Dates remain ISO UTC six fractional digits, decimal/ID/version strings unchanged. Pre-acceptance both route geometries are redacted null under the approved privacy overlay; Admin operational locations approximate and contacts/geometry null. Actual evidence belongs to milestone reports, not design assumptions.


## Authorized Phase 5 independent-review safety extension (2026-11-28)

POST `/api/v1/admin/users/{id}/suspend` additionally returns409 INVALID_STATE for self-suspension or suspension of the last ACTIVE Administrator, as explicitly authorized by the user after review of87b8f29. Actor, target and active Administrator count are re-read atomically inside the existing write guard; denial changes no account status/version/timestamps or audit. Existing business-work blockers, active-session checks, optional rowVersion and reactivation remain. No DTO field/ID representation or endpoint added. User-facing controls may explain these restrictions but server authorization remains authoritative. Remote CI proof for reviewed baseline: https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46020869218 ; new patch verification recorded separately.
