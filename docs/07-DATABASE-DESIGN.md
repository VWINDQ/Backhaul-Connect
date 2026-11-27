# Backhaul Connect — Database Design
Phase 3 | v1.1 | Approved schema contract; no migration executed at milestone 4.0

MySQL 8.4 LTS, InnoDB, utf8mb4, UTC datetime(6). API timestamps ISO-8601 offsets; UI Asia/Bangkok. Long IDs BIGINT (positive), generated PKs; JSON API IDs decimal strings to avoid JS precision loss. All columns NOT NULL unless `?`; PK/FK names as below. Currency DECIMAL(14,2) THB, capacity DECIMAL(12,3) kg/m³, distance DECIMAL(12,3) km, detour rate DECIMAL(12,2), coords DECIMAL(9,6) latitude/longitude; decimal strings in API. Canonical rounding HALF_UP for money and distance (calculate price from canonical detour); validate input scale, reject overflow; score unrounded for sorting, display 2 decimals. Field lengths and precision follow approved DD-02/TC-02. Enum fields VARCHAR with CHECK; no public setters. created_at/updated_at UTC for mutable tables; row_version BIGINT >=0 for concurrent edit; content_revision BIGINT >=0 for quoted fields on vehicles/trips/requests. No deletion of operational history; cancellations/deactivation instead.

## ERD overview
See `uml/18-erd.puml`. Composition values flattened where 1:1 and lifecycle inseparable (Route, Location, Cargo, Capacity, PricePolicy, FreightQuote snapshot), not independent entities. User inheritance mapped using role discriminator; VehicleType enum. MatchResult ephemeral, no matches table. Tables below are 9 logical tables including transaction guard and optional baseline. Index notation UQ unique, IX nonunique.

## Data dictionary
### users
| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| name | VARCHAR(120) | nonblank |
| email | VARCHAR(254) | canonical trimmed lowercase, UQ |
| phone | VARCHAR(32) | validated supported format |
| password_hash | VARCHAR(255) | BCrypt, never exposed |
| role | VARCHAR(20) | CARRIER/SHIPPER/ADMINISTRATOR |
| status | VARCHAR(16) | ACTIVE/SUSPENDED |
| created_at, updated_at | DATETIME(6) | UTC |
| row_version | BIGINT | >=0 |

### vehicles
| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| owner_id | BIGINT | FK users.id, Carrier only |
| license_plate | VARCHAR(32) | nonblank; normalized owner-local label (no national uniqueness claim) |
| vehicle_type | VARCHAR(20) | PICKUP_TRUCK/TRUCK |
| max_weight_kg, max_volume_m3 | DECIMAL(12,3) | >0 |
| active | BOOLEAN | default true |
| row_version, content_revision | BIGINT | >=0 |
| created_at, updated_at | DATETIME(6) | UTC |
Index IX(owner_id,active). UQ(owner_id,license_plate) approved. Guard active trip/booking checks before change; no hard delete.

### vehicle_cargo_categories
| Column | Type | Constraints |
|---|---|---|
| vehicle_id | BIGINT | FK vehicles.id |
| category | VARCHAR(20) | GENERAL/AGRICULTURAL |
PK(vehicle_id,category). At least one supported category enforced by service. Category alone does not certify cargo safety; user declaration must fit MVP.

### backhaul_trips
| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| vehicle_id | BIGINT | FK vehicles.id |
| origin_label, destination_label | VARCHAR(255) | nonblank |
| origin_lat, origin_lon, destination_lat, destination_lon | DECIMAL(9,6) | lat [-90,90], lon [-180,180] |
| departure_at, latest_arrival_at | DATETIME(6) | departure < arrival |
| advertised_weight_kg, advertised_volume_m3 | DECIMAL(12,3) | >0; <= actual available and vehicle max |
| remaining_weight_kg, remaining_volume_m3 | DECIMAL(12,3) | 0..advertised |
| original_load_weight_kg?, original_load_volume_m3? | DECIMAL(12,3) | >=0; advertised+known load <= vehicle max |
| vehicle_max_weight_snapshot, vehicle_max_volume_snapshot | DECIMAL(12,3) | >0; immutable for history after booking |
| max_detour_km | DECIMAL(12,3) | >0 |
| base_price_thb | DECIMAL(14,2) | >=0 |
| detour_rate_thb_per_km | DECIMAL(12,2) | >=0 |
| status | VARCHAR(20) | OPEN/RESERVED/IN_PROGRESS/COMPLETED/CANCELLED/EXPIRED |
| row_version, content_revision | BIGINT | >=0 |
| created_at, updated_at | DATETIME(6) | UTC |
IX(vehicle_id,status,departure_at,latest_arrival_at), IX(status,departure_at). No overlap for same vehicle among OPEN/RESERVED/IN_PROGRESS/COMPLETED per DD-08: intervals half-open [departure,latest arrival), checked under guard. Also block new trip if existing active overdue trip makes vehicle unavailable; operational no-show workflow not supported. Available capacity user attestation, known load optional; if unknown don't infer. Pending prevents edits of important fields per BR-08. Vehicle max snapshot refreshed on permitted trip edit and protected by vehicle edit guard.

### shipment_requests
| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| shipper_id | BIGINT | FK users.id, Shipper only |
| cargo_name | VARCHAR(120) | nonblank |
| cargo_category | VARCHAR(20) | GENERAL/AGRICULTURAL |
| cargo_weight_kg, cargo_volume_m3 | DECIMAL(12,3) | >0 |
| pickup_label, dropoff_label | VARCHAR(255) | nonblank |
| pickup_lat, pickup_lon, dropoff_lat, dropoff_lon | DECIMAL(9,6) | range; coordinate pairs distinct |
| earliest_pickup_at, latest_pickup_at, delivery_deadline_at | DATETIME(6) | earliest <= latest < deadline |
| budget_thb | DECIMAL(14,2) | >0 |
| max_detour_km | DECIMAL(12,3) | >0 |
| status | VARCHAR(20) | OPEN/PENDING_BOOKING/BOOKED/IN_TRANSIT/COMPLETED/CANCELLED/EXPIRED |
| row_version, content_revision | BIGINT | >=0 |
| created_at, updated_at | DATETIME(6) | UTC |
IX(shipper_id,status,created_at), IX(status,latest_pickup_at). MATCHED not stored. Reject unsafe/temperature-controlled cargo via validation/declaration. Edits while pending/confirmed forbidden.

### bookings
| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| trip_id | BIGINT | FK backhaul_trips.id |
| request_id | BIGINT | FK shipment_requests.id |
| status | VARCHAR(20) | PENDING/ACCEPTED/REJECTED/PICKED_UP/IN_TRANSIT/DELIVERED/CANCELLED |
| quoted_amount_thb | DECIMAL(14,2) | >=0, immutable |
| quoted_at | DATETIME(6) | UTC |
| base_price_snapshot_thb | DECIMAL(14,2) | >=0; immutable quoted price policy |
| detour_rate_snapshot_thb_per_km | DECIMAL(12,2) | >=0; immutable quoted price policy |
| trip_content_revision, request_content_revision, vehicle_content_revision | BIGINT | quote snapshot |
| cargo_weight_snapshot_kg, cargo_volume_snapshot_m3 | DECIMAL(12,3) | >0; immutable reservation quantity |
| original_distance_km, new_distance_km, detour_km | DECIMAL(12,3) | >=0, detour=max(0,new-original) |
| route_metrics_json | JSON | immutable submitted evidence; contracts/route-metrics-v1.schema.json; TC-03 |
| accepted_route_metrics_json? | JSON | separate evidence captured on successful accept; same schema |
| accepted_at?, delivered_at? | DATETIME(6) | UTC; set on successful transitions |
| row_version | BIGINT | >=0 |
| created_at, updated_at | DATETIME(6) | UTC |
| active_request_key? | BIGINT generated STORED | request_id for PENDING/ACCEPTED/PICKED_UP/IN_TRANSIT, else NULL; UQ |
| active_trip_key? | BIGINT generated STORED | trip_id for ACCEPTED/PICKED_UP/IN_TRANSIT, else NULL; UQ |
IX(trip_id,status,created_at), IX(request_id,status,created_at), IX(status,delivered_at). MySQL permits multiple NULL in unique index; pending rows do not occupy active_trip_key. No second acceptance even if remaining capacity sufficient; status guards block a completed trip. Status and all capacity changes atomic. Immutable quote stored at submit; accept revalidates canonical material fields and may store accepted route evidence in additional optional JSON `accepted_route_metrics_json?` (no quote overwrite). Preserve source/revision and fixture flag for analytics. Ownership derived through trip.vehicle.owner and request.shipper; no duplicate owner columns.

### booking_status_events
| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| booking_id | BIGINT | FK bookings.id |
| previous_status? | VARCHAR(20) | NULL only creation |
| next_status | VARCHAR(20) | BookingStatus |
| actor_user_id? | BIGINT | FK users.id; null for SYSTEM |
| actor_kind | VARCHAR(10) | USER/SYSTEM, consistent with actor id |
| occurred_at | DATETIME(6) | UTC |
| reason_code? | VARCHAR(40) | controlled code e.g. STALE_QUOTE, TRIP_RESERVED, EXPIRED |
IX(booking_id,id). Append-only; creation event PENDING; all later events in same transaction as update. No free-form sensitive log.

### impact_baselines (optional Should analytics)
| Column | Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| booking_id | BIGINT | FK bookings.id, UQ |
| reference_cost_thb? | DECIMAL(14,2) | >=0 |
| avoided_separate_distance_km? | DECIMAL(12,3) | >=0 |
| original_factor?, separate_factor?, loaded_factor? | DECIMAL(12,6) | kg CO2/km, >0 if supplied |
| cost_source?, emission_source? | VARCHAR(500) | provenance for supplied metric |
| assumptions | TEXT | explicit baseline/model limitations |
| source_kind | VARCHAR(20) | SYNTHETIC/REFERENCED |
| created_at | DATETIME(6) | UTC |
No fake default factors. MVP baselines supplied from reviewed demo fixtures or referenced evidence during evaluation; no public editing endpoint; don't rewrite experiment outcomes. Missing metric -> null/N/A with reason. No need for baseline to count deliveries.

### business_write_guard
| Column | Type | Constraints |
|---|---|---|
| id | INT | PK, CHECK id=1; seeded singleton |
Lock row inside short transactions (see architecture), not a domain entity. No external HTTP within guard.

## Constraints and lifecycle
All FK RESTRICT for history; role and cross-table checks in service under guard. SQL checks nonnegative/positive quantities, ranges, enum values, timestamps, capacities and actor consistency. Cross-entity status mapping per SDS and DR-08–10. Request PENDING cannot create second booking; trip OPEN permits multiple pending; on accept reject competing pending and update their requests atomically. Cancel PENDING no capacity change, ACCEPTED release snapshot only once. After deliver, trip COMPLETED and cannot reopen. Trip COMPLETED at delivery is logical job completion (does not assert physical vehicle has reached final original destination). Overlap and availability guard still uses planned interval for historical completed trips when creating overlapping future trips as approved DD-08 policy; no actual GPS. No automatic delete or cascade from accounts.

## Normalization and indexes
Users/vehicles/trips/requests/bookings/events each represent distinct facts; supported cargo many-valued relation normalized. Flatten immutable value objects (not separate reusable addresses); quote/capacity snapshots intentional historical redundancy. Remaining capacity redundant by design for invariant enforcement; validate against advertised and active reservation in transactional tests. JSON geometry snapshot is opaque versioned provider data, not queryable business fields; core quantities relational. Query plan for matching uses OPEN/status/departure index then loads vehicle/category data in batches; don't prefilter with guessed distance. History and owner lists paginated; indexes above reviewed via EXPLAIN in Phase 7.

## Analytics definitions (approved DD-07)
Completed count = DELIVERED with delivered_at in [from,to). Match rate cohort = requests whose latest_pickup_at in [from,to) and <= asOf; count distinct request IDs with non-cancelled confirmed status (ACCEPTED/PICKED_UP/IN_TRANSIT/DELIVERED) as of snapshot, no pending; report denominator and asOf. MVP current snapshot only; don't claim historical as-of reconstruction unless using event history; require to<=asOf and asOf=current snapshot. Empty denominator -> null. Carrier has no global request denominator; carrier match rate N/A unless clearly scoped cohort approved. Shipper own cohort and admin global. Capacity utilization separate weight/volume using original load + cargo and max snapshot for completed bookings; if missing original load report reserved-share of advertised capacity (label separately). Aggregate averages per completed trip, counts/coverage; savings and emission sums only where baseline exists, preserve negatives and missing count. Empty trips avoided only where evidence of otherwise empty trip; not infer from advertised capacity. Use route snapshot new actual modeled distance (not clamped detour substitute if new<original), document baseline formula refinement DD-07. All estimates labeled. No experiment results yet.

## Migration plan (Phase 4)
V1 singleton guard plus core users/vehicles/categories/trips/requests; V2 bookings/events and active unique keys. The guard exists before any domain writes. Optional baseline migration belongs to Phase 5 analytics. Flyway migration versioned, no destructive auto-DDL in production. Test migration on clean MySQL and upgrade path. This document specifies design only; no DDL run, no database created.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).

TC-02/08/09/10: use canonical scales and arithmetic from 12; UTC microseconds; rowVersion/contentRevision JSON strings; explicit binary collation for canonical email and owner-local plate uniqueness. Scheduling includes COMPLETED planned intervals under DD-08. Validate evidence schema and cross-field equations before inserting JSON.

### Phase 4 immutable input snapshot

V3 adds nullable `bookings.booking_input_snapshot_json` (JSON object CHECK) without modifying applied V1/V2. The private canonical version 1.0.0 schema is `contracts/booking-input-v1.schema.json`. Every new application booking stores carrier/shipper IDs, vehicle type, immutable trip and shipment value objects at submit, excluding contacts/secrets. Historical projections never read later resource locations/cargo/pricing. Existing rows without a trustworthy snapshot remain null and return explicit unavailability only after ownership verification; do not backfill from mutable current values. Application adapter rejects changes to input/quote snapshots; accepted route evidence remains a separate column. Domain checks cross-field equations beyond structural schema. TC-04/TC-11 implementation detail, no new lifecycle or FR/BR/AC.

JDBC booking event persistence maps Instant -> LocalDateTime in UTC -> DATETIME(6), and reads LocalDateTime -> UTC Instant explicitly. It does not rely on JVM/default connection timezone conversion of java.sql.Timestamp. Exit regression compares raw DATE_FORMAT(occurred_at) against injected UTC Clock and asserts API history microseconds; Hibernate entities separately use hibernate.jdbc.time_zone=UTC.
