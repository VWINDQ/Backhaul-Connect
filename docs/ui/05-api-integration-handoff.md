# API Integration Handoff and Backend Review Register

Snapshot 2026-11-28: inspected `backend/src/main/resources/openapi/phase4.json` มี **32 operation/path pairs** นี่คือ static contract inspection ไม่ใช่ live server test ใช้ docs/08 ร่วม normative docs/12; แผน API Phase 5 ยังไม่ใช่ implemented API

## Page/API dependency matrix

ทุก path ด้านล่างต่อจาก `/api/v1`

| Pages | Required methods/paths | Snapshot status |
|---|---|---|
| PG-01 | none | public frontend |
| PG-02/03 | GET auth/csrf, POST auth/register/login/logout; GET/PATCH me | in Phase4 OpenAPI |
| PG-04/05 | GET/POST vehicles; GET/PATCH vehicles/{id}; POST deactivate | in Phase4; dashboard impact pending |
| PG-04/06/07 | GET/POST trips; GET/PATCH trips/{id}; POST cancel | in Phase4 |
| PG-09/10 | GET/POST requests; GET/PATCH requests/{id}; POST cancel | in Phase4 |
| PG-11 | GET requests/{id}/matches?strategy=... | planned Phase5 only |
| PG-12 | GET requests/{id}/matches/{tripId}/route?strategy=... | planned Phase5 only |
| PG-08/13 | GET bookings/status, GET bookings/{id}; POST bookings, accept/reject/cancel | in Phase4; public submit flow blocked by missing public quote issuance |
| PG-14 | GET bookings/{id}/history; POST pickup/start-delivery/deliver | in Phase4 |
| PG-04/09/15 | GET impact/me?from&to | planned Phase5 |
| PG-16/17 | GET admin/users/trips/requests/bookings; POST users/{id}/suspend/reactivate; GET admin/impact | planned Phase5 |

Resource commands ใช้ full path เช่น `/vehicles/{id}/deactivate`, `/trips/{id}/cancel`, `/requests/{id}/cancel`; booking commands `/bookings/{id}/{command}` ไม่สร้าง inferred generic endpoint

## Transport and data handling

- Same-origin session cookies + CSRF; fetch credentials same-origin. GET `/auth/csrf` ก่อน unsafe requests, ใช้ returned headerName/token รวม register/login/logout; refresh หลัง login/logout rotation. ไม่ใส่ session/auth token ใน JS storage
- Protected bootstrap GET `/me`; cache keys scoped session/actor/role/resource/filter/page/strategy. Clear on auth changes; cancel obsolete match calls/ignore responses ที่ request/strategy ไม่ตรง current selection
- Generate/check types จาก implemented OpenAPI ใน Phase6; separate planned DTOs ที่ยังรอ confirmed schema ไม่อ้างว่า generated client ครบ Phase5 แล้ว
- IDs/versions decimal strings; write decimals plain strings ไม่มี exponent; timestamp explicit offset/UTC, output microseconds. UI ไม่ round inputs ให้ผ่าน validation ไม่ trust client price
- PATCH top-level merge; nested value replacement ต้องส่ง mandatory membersครบ; `originalLoad:null` clear optional quantities. Required edit rowVersion; command version optional; explicit command bodies `{}` allowed
- Lists `{items,page,size,total}`, page0/size20/max100; history ascending event ID; matches ใช้ dedicated envelope ไม่ใช้ list pagination ก่อน ranking
- Error `{code,message,fieldErrors,traceId}`; X-Trace-Id สำหรับ support, no raw server HTML/stack. 405/415 ใช้ safe envelope; personal/quote/operational responses no-store
- No automatic write retry แม้ network timeout; refetch current resource/list แล้วให้ผู้ใช้ตัดสินใจ mutation response ล้มเหลวหลัง server commit เป็นไปได้
- Mutation invalidations: vehicle→vehicles + relevant trip forms; trip→trips/dashboard/matches; request→requests/dashboard/matches/quote; booking→booking/history/trips/requests/incoming/bookings/dashboard/impact; admin account status→users/current auth และ affected authorized operational lists

## Backend review register — prepared handoff, not sent

| ID | Observation / question | Impact / evidence | Required resolution / owner |
|---|---|---|---|
| API-FE-01 | matches/route absent from Phase4 schema ตาม scope | PG-11/12, end-to-end submit blocked; docs/08 vs phase4.json ต่าง maturity ไม่ใช่ confirmed defect | Member1 publish Phase5 OpenAPI + HTTP examples for rank/partial/source/quote/visibility before integration |
| API-FE-02 | impact/admin absent from Phase4 | PG-04/09 completed metrics, PG-15–17 depend Phase5 | Member1 confirm implemented availability and exact DTO/query schemas; no fabricated summary |
| API-FE-03 | dashboard status counts need reliable filtered totals | generic optional status in docs/08 แต่ต้องยืนยันรองรับทุก intended query; page length ≠ total | Member1 confirm GET trips/requests/bookings filters and total semantics; FE render only confirmed counts, no new dashboard endpoint assumed |
| API-FE-04 | RouteView docs/08 geometry required-looking fields vs normative null/privacy union TC-03/04 | PG-12 must distinguish missing/redacted while metrics usable | Member1 reconcile planned OpenAPI nullable geometry + visibility/generalized endpoints; no privacy relaxation |
| API-FE-05 | MatchResult quote and route re-evaluation can replace quote | selected rank/strategy/request must stay bound to current quote | Member1 confirm route response token is authoritative for submit; sample stale/expired response including safe resource where supported |
| API-FE-06 | pending quote token expiry differs from pending booking expiry | no expired countdown auto-cancel after valid submit | Member1 confirm acceptance examples token expiry irrelevant; material revisions/amount/detour trigger stale; test TC-11 |
| API-FE-07 | admin operational projection must be approximate with no contacts | not reuse owner TripView/RequestView/raw BookingView across admin APIs | Member1 publish privacy-specific schemas/examples per TC-04 |
| API-FE-08 | impact ranges/cohort/coverage need exact public schema | DD-07 says current snapshot cohort, not historical as-of; wrong labels mislead | Member1 specify from/to boundary/timezone/asOf/null/coverage/known-load/source separation fields and example negative/N/A |
| API-FE-09 | pagination/filter needs for incoming and admin not fully executable yet | no unsupported search/sort controls | Member1 confirm status/actor filters and stable page order; FE scope controls accordingly |
| API-FE-10 | auth/command failure recovery details | 403 CSRF vs permission uses FORBIDDEN; cannot infer replay safety; 409 may represent committed stale rejection | jointly review generic recovery + refetch, no new error codes requested by FE |

ไม่มีการแก้ API specification หรือส่ง issue/message หา backend developer โดยอัตโนมัติ Register นี้พร้อมให้ทีม review; entries เป็น questions/dependencies จนมีหลักฐาน conflict จริง ไม่ประกาศว่า backend ผิด

## Non-API integration dependencies

React/TypeScript/Vite/Tailwind/Leaflet/Vitest/Playwright ตาม approved architecture แต่ version selection/pinning รอ environment/compatibility check; ในเครื่องพบ node/python, npm ไม่อยู่ใน PATH จากการตรวจครั้งนี้ ไม่ติดตั้ง tools ใน design task ต้องเตรียม same-origin dev proxy, real backend+MySQL test environment, fixture provider แบบ explicit, deterministic Clock และ test-account seed ที่แยกจาก production ไม่มี public test-quote endpoint

OSM tiles/attribution, OSRM profile suitability/terms, font license และ target Safari device/browser versions ต้องตรวจใน implementation/deployment phase; generic routing ไม่อ้างว่า certified truck route
