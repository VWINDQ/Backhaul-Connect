# Phase 4 requirement traceability

Phase 4 targets FR-01–17/30–40 and AC-01–23/44–64. This records executed Phase 4 backend verification; each PASS is scoped to its named evidence and excludes deferred Phase 5/user-interface/provider work. Original acceptance wording remains authoritative in 04. Original BR/AC wording is unchanged. Detailed executable test names and infrastructure boundaries are recorded in milestone reports.

| AC | FR scope | BR scope | Milestone | Planned evidence | Actual status |
|---|---|---|---|---|---|
| AC-01 | FR-01–04 | BR-01–03 | 4.3 | domain/security integration | PASS — AccountHttpIT + AccountDomainTest; real MySQL/Spring Security (cookie also real HTTP) |
| AC-02 | FR-01–04 | BR-01–03 | 4.3 | domain/security integration | PASS — AccountHttpIT + AccountDomainTest; real MySQL/Spring Security (cookie also real HTTP) |
| AC-03 | FR-01–04 | BR-01–03 | 4.3 | domain/security integration | PASS — AccountHttpIT + AccountDomainTest; real MySQL/Spring Security (cookie also real HTTP) |
| AC-04 | FR-01–04 | BR-01–03 | 4.3 | domain/security integration | PASS — AccountHttpIT + AccountDomainTest; real MySQL/Spring Security (cookie also real HTTP) |
| AC-05 | FR-01–04 | BR-01–03 | 4.3 | domain/security integration | PASS — AccountHttpIT + AccountDomainTest; real MySQL/Spring Security (cookie also real HTTP) |
| AC-06 | FR-01–04 | BR-01–03 | 4.3 | domain/security integration | PASS — AccountHttpIT + AccountDomainTest; real MySQL/Spring Security (cookie also real HTTP) |
| AC-07 | FR-05–08 | BR-03–08 | 4.4 | domain + MySQL integration | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-08 | FR-05–08 | BR-03–08 | 4.4 | domain + MySQL integration | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-09 | FR-05–08 | BR-03–08 | 4.4 | domain + MySQL integration | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-10 | FR-05–08 | BR-03–08 | 4.4 | domain + MySQL integration | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-11 | FR-01–04 | BR-01–03 | 4.3 | domain/security integration | PASS — AccountHttpIT + AccountDomainTest; real MySQL/Spring Security (cookie also real HTTP) |
| AC-12 | FR-09–13 | BR-05–10/15 | 4.4 | domain + MySQL scheduling/ownership | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-13 | FR-09–13 | BR-05–10/15 | 4.4 | domain + MySQL scheduling/ownership | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-14 | FR-09–13 | BR-05–10/15 | 4.4 | domain + MySQL scheduling/ownership | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-15 | FR-09–13 | BR-05–10/15 | 4.4 | domain + MySQL scheduling/ownership | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-16 | FR-14–17; cross-module reads/expiry | BR-11–16 | 4.4/4.7 | domain + MySQL + HTTP projection | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-17 | FR-14–17; cross-module reads/expiry | BR-11–16 | 4.4/4.7 | domain + MySQL + HTTP projection | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-18 | FR-14–17; cross-module reads/expiry | BR-11–16 | 4.4/4.7 | domain + MySQL + HTTP projection | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-19 | FR-14–17; cross-module reads/expiry | BR-11–16 | 4.4/4.7 | domain + MySQL + HTTP projection | PASS — CoreHttpIT state guard + BookingHttpIT actual Pending edit lockout |
| AC-20 | FR-09–13 | BR-05–10/15 | 4.4 | domain + MySQL scheduling/ownership | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-21 | FR-13/17 | BR-15/16; DR-08 | 4.4/4.7 | domain + MySQL + HTTP projection | PASS Phase 4 backend read/filter + command/worker expiry — CoreHttpIT/TrackingExpiryHttpIT; public matching exclusion Phase 5 |
| AC-22 | FR-06/10/15 | BR-03/30; server ownership | 4.4/4.7 | domain + MySQL + HTTP projection | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-23 | FR-14–17; cross-module reads/expiry | BR-11–16 | 4.4/4.7 | domain + MySQL + HTTP projection | PASS — CoreHttpIT/CoreDomainTest; real MySQL + Spring Security; see 4.4 report |
| AC-44 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-45 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-46 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-47 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-48 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double; independent-transaction concurrency/rollback | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-49 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-50 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-51 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double; independent-transaction concurrency/rollback | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-52 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double; independent-transaction concurrency/rollback | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-53 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-54 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-55 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double; independent-transaction concurrency/rollback | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-56 | FR-30–36 | BR-30–42 | 4.5/4.6 | MySQL + HTTP; explicit route double; independent-transaction concurrency/rollback | PASS — BookingHttpIT; real MySQL/Spring Security + explicit FIXTURE routing; 4.6 report |
| AC-57 | FR-37–40 | BR-43–48 | 4.7 | domain + MySQL + HTTP history | PASS — TrackingExpiryHttpIT; real MySQL/Spring Security + explicit FIXTURE routing setup; 4.7 report |
| AC-58 | FR-37–40 | BR-43–48 | 4.7 | domain + MySQL + HTTP history | PASS — TrackingExpiryHttpIT; real MySQL/Spring Security + explicit FIXTURE routing setup; 4.7 report |
| AC-59 | FR-37–40 | BR-43–48 | 4.7 | domain + MySQL + HTTP history | PASS — TrackingExpiryHttpIT; real MySQL/Spring Security + explicit FIXTURE routing setup; 4.7 report |
| AC-60 | FR-37–40 | BR-43–48 | 4.7 | domain + MySQL + HTTP history | PASS — TrackingExpiryHttpIT; real MySQL/Spring Security + explicit FIXTURE routing setup; 4.7 report |
| AC-61 | FR-37–40 | BR-43–48 | 4.7 | domain + MySQL + HTTP history | PASS — TrackingExpiryHttpIT; real MySQL/Spring Security + explicit FIXTURE routing setup; 4.7 report |
| AC-62 | FR-37–40 | BR-43–48 | 4.7 | domain + MySQL + HTTP history | PASS — TrackingExpiryHttpIT; real MySQL/Spring Security + explicit FIXTURE routing setup; 4.7 report |
| AC-63 | FR-37–40 | BR-43–48 | 4.7 | domain + MySQL + HTTP history | PASS — TrackingExpiryHttpIT; real MySQL/Spring Security + explicit FIXTURE routing setup; 4.7 report |
| AC-64 | FR-37–40 | BR-43–48 | 4.7 | domain + MySQL + HTTP history | PASS — TrackingExpiryHttpIT; real MySQL/Spring Security + explicit FIXTURE routing setup; 4.7 report |

## Technical contract regression mapping

| Contract | Required regression evidence | Existing AC/DT | Actual status |
|---|---|---|---|
| TC-02 | original/new rounding before detour; canonical price/sign/persistence equality; overflow | AC-41/54; DT-11/14 | PASS — BookingValidationTest canonical counterexample; BookingHttpIT/MySQL snapshot equations and immutable price/evidence |
| TC-03 | strict schema LIVE/FIXTURE, missing geometry, illegal fields/units/source | AC-42/54; DT-11 | PASS — Java codec/domain + actual Java-generated JSON Schema + MySQL persistence; LIVE structural example only, no provider verification |
| TC-04 | every privacy matrix cell including forbidden nested fields and terminal contacts | AC-22/53/63; DT-17 | PASS Phase 4 — BookingHttpIT/TrackingExpiryHttpIT/ApiContractHttpIT cover party state matrix, non-null geometry redaction, history and Admin/guest denial; Admin operational projection deferred Phase 5 |
| TC-05 | committed stale/expiry 409; valid Pending route timeout; rollback vs intentional commit | AC-21/49/52/54; DT-02/03/04/08 | PASS — BookingHttpIT/TrackingExpiryHttpIT real MySQL committed stale/expiry 409, routing503, rollback and races |
| TC-06 | completed planned overlap; adjacent intervals; overdue active vehicle; concurrent creates | AC-15; DT-06 | PASS — CoreHttpIT DD08 and concurrent overlapping create; real MySQL |
| TC-07 | role capability polymorphism; domain independent of Spring/JPA/web; no module cycles | AC-06; NFR-08/22–24 | PASS — AccountDomainTest capability matrix and ArchitectureTest |
| TC-08/09/10 | phone normalization; strict version/time/decimal; waiting/handling; equality expiry boundaries | AC-01–23; DT-08/14 | PASS — AccountDomainTest/CoreDomainTest/BookingValidationTest plus actual HTTP/MySQL canonical/version/time and expiry boundaries |
| TC-11 | quote signature/actor/purpose/expiry/replay; immutable policy snapshot; user/system reason allowlists | AC-44–56/62; DT-07/14/15/16 | PASS — quote tamper/actor/purpose/types/expiry unit tests; real MySQL replay/exclusivity/immutable snapshots and reason events |
| TC-12 | current account status, ownership before disclosure, errors/no-store, trace IDs | AC-06/09/22/60/64; DT-18 | PASS — actual security/ownership/status/role/error/no-store tests; HTTPS/load deferred |

Phase 5 owns AC-24–43 public matching/route integration and later impact/admin work. Phase 4 cost/route policy tests may reference AC-41/42 without claiming that user-facing Phase 5 features are delivered. Test-double routing never counts as real OSRM verification. Backend/MySQL reports, test summaries, coverage, API schema artifacts and UML evidence are recorded in tests/reports/milestone-4.8; later phases require separate approval.
