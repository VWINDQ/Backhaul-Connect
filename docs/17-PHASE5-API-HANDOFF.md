# Phase 5 API handoff สำหรับ frontend developer

Contract ตาม approved docs08/12 และ Phase5 authorization อยู่ `backend/src/main/resources/openapi/phase5.json` และ authenticated `/v3/api-docs`; Phase4 fields/paths เดิมคงเดิมทั้งหมด มี42 operations ใน backend. Published reviewed baseline คือ `87b8f29ea8b33cff97b3ca562161dcfbdc66f09e` บน `feature/matching-engine` พร้อม remote CI46020869218 success. Independent-review fixes ใหม่ต้องยึด commit/CI หลัง owner push แยกกัน; ยังไม่ merge main. ไม่มีการแก้ frontend implementation ในงานนี้

Current independent-review head คือ3214d0e98effeb1b4b6015fa797a7ac5f36a9e4f/PR#1: Push46158313903ผ่าน แต่ PR46158688938พบ CSRF initialization race ใน concurrent test; ดู incident report และ initialization requirements ด้านล่าง. รอ exact-new-head remote checks ของ fix ก่อน merge; historical successful run ไม่ได้ยืนยัน PR head นี้

## เริ่มเชื่อมต่อ

Same-origin session + CSRF เดิม: GET `/api/v1/auth/csrf` แล้วส่ง headerName/token กับ register/login/write commands; หลัง login ขอ CSRF ใหม่; logout ยกเลิก session/token ให้ขอ CSRF ของ session ใหม่ก่อน login/register รอบถัดไป. Session cookie HttpOnly. ทุก operational/session/quote response เป็น no-store. IDs, rowVersion และ decimals เป็น JSON strings; counts/page/size เป็น numbers. UTC timestamp มี6 fractional digits. ห้าม re-rank ด้วย displayed score สองทศนิยม

### CSRF initialization และ concurrent writes (CI incident 2026-11-28)

ให้ API client มี single-flight CSRF initialization: รอ login สำเร็จ → ล้าง token เก่าใน memory → await GET `/api/v1/auth/csrf` เพียงหนึ่ง request ของ authenticated session → จึงปล่อย write commands ที่รออยู่ โดยใช้ returned headerName/token เดียวกัน. Shared promise ต้องสร้างก่อน dispatch GET เพื่อให้หลาย component รอ initialization เดียวกัน; อย่าให้แต่ละ worker ขอ first token พร้อมกัน. เก็บ token ใน memory ของ session ปัจจุบัน ไม่ log หรือ persist ลง URL/analytics. หลัง logout/session expiry ให้ทิ้ง token และ pending initialization; อย่าให้ late response ของ session เก่ามาทับ token ของ session ใหม่ หรือทำ login/logout ซ้อนกับ pending writes

Login ล้าง repository token เดิมตาม security design. พบและ reproduce ด้วย real Tomcat ว่า first-time GET สองรายการอาจต่างอ่าน token ว่างแล้วสร้างคนละ raw token; POST ที่ใช้ token ถูกทับจะ403 `InvalidCsrfTokenException` ก่อน mutation. เมื่อ initialize เสร็จแล้ว concurrent writes ทำได้ตามปกติ; masked token ที่ GET ส่งกลับอาจต่างกันเพราะ BREACH protection แม้ underlying session token เดียวกัน จึงห้ามใช้ string inequality เป็นหลักฐานว่า token stale. 403 ยังคงเป็น failure: generic FORBIDDEN envelope ไม่แยก CSRF กับ authorization ให้ client เชื่อถือได้ ห้าม blind retry mutation; แสดง traceId และให้ตรวจ session/สิทธิ์หรือเริ่ม initialization ตาม flow ที่ควบคุมไว้

ยังไม่เพิ่ม production repository synchronization: approved same-origin session flow รองรับ awaited initialization นี้ และ regression ยืนยัน real filters/session/write guard โดยไม่เปลี่ยน architecture. ถ้าภายหลังต้องรองรับ arbitrary clients ที่ bootstrap session เดียวกันพร้อมกัน ให้ทบทวน atomic repository initialization พร้อม tests และ deployment/session-store topology แยกต่างหาก; ไม่อ้างว่าปัญหานี้จำกัดอยู่แค่ MockHttpSession. หลักฐานและข้อจำกัด: `tests/reports/phase5-csrf-ci-incident/REPORT.md`. ไม่มี frontend source change ใน patch นี้

| Endpoint | ผู้มีสิทธิ์ | ข้อมูล/พฤติกรรม |
|---|---|---|
| GET `/api/v1/requests/{id}/matches?strategy=BALANCED` | เจ้าของ Shipper request ที่ OPEN/ไม่หมดอายุ | full ranked cohort, counts/warnings, breakdown, signed quote |
| GET `/api/v1/requests/{id}/matches/{tripId}/route?strategy=BALANCED` | เจ้าของ request | fresh exact comparison, distance/ETA/source, signed quote; no longer eligible409 |
| GET `/api/v1/impact/me?from=...&to=...` | Carrier/Shipper | scoped current snapshot estimates + coverage/provenance |
| GET `/api/v1/admin/users` | Administrator | paginated UserView, authorized email/phone, no credentials |
| POST `/api/v1/admin/users/{id}/suspend` / `reactivate` | Administrator | `{}` หรือ optional rowVersion string; BR54 guards |
| GET `/api/v1/admin/trips`, `/requests`, `/bookings` | Administrator | dedicated safe monitoring DTOs; paginated/status-filtered |
| GET `/api/v1/admin/impact?from=...&to=...` | Administrator | system current snapshot |

General lists default page0,size20,max100, stable createdAt DESC,id DESC; optional status enum. Matching ทำครบก่อน ranking ไม่มี candidate pagination/truncation. Strategies `DISTANCE`, `COST`, `BALANCED` default. Rate limit matching+route รวม12/actor/minute ต่อ API instance;429 ใช้ safe error envelope เดิม

## Matching/route fields และ UI states

Envelope: `requestId,strategy,items,evaluatedCount,eligibleCount,routingUnavailableCount,partial,warnings,evaluatedAt,sourceKinds`. evaluatedCount คือ available cohort ก่อน cargo filtering; eligibleCount คือผลที่ผ่านและยัง current หลัง route evaluation. ผลลัพธ์เก็บ server order เดิม: calculation-precision score DESC → canonical detour ASC → numeric Trip ID ASC (เช่น2ก่อน10); ห้าม sort จาก displayed score หรือ string ID

Item: `tripId,vehicleType,routeSummary,availableCapacity,score,strategy,scoreBreakdown,estimatedCostThb,detourKm,estimatedPickupAt,estimatedDeliveryAt,quoteToken,quoteExpiresAt`. routeSummary มี origin/destination แบบ GeneralizedLocation เดิม; availableCapacity มี weightKg/volumeM3. scoreBreakdown: distanceScore/costScore/capacityScore เป็น DECIMAL128 decimal strings; weights มี distance/cost/capacity; distanceDenominatorKm ระบุตัวหารจริง. สูตร `100*(wd*Sd+wc*Sc+wu*Su)` โดย `Sd=1-detour/denominator`, `Sc=1-cost/budget`, `Su=mean(cargoWeight/remainingWeight,cargoVolume/remainingVolume)`. Distance ใช้ request max; Balanced ใช้ shared minimum และ weights0.45/0.35/0.20. ใช้ breakdown อธิบาย ไม่เพิ่ม/เปลี่ยน field เอง

RouteView: `tripId,originalDistanceKm,newDistanceKm,detourKm,originalGeometry,newGeometry,legDurationsSeconds,estimatedPickupAt,estimatedDeliveryAt,estimatedTripArrivalAt,estimatedCostThb,source,computedAt,quoteToken,quoteExpiresAt`. legs มี3ค่า seconds เป็น string. source มี kind LIVE/FIXTURE,provider,profile,datasetVersion nullable,fixtureId (FIXTURE required/LIVE null). ไม่มี raw provider URL/evidence

- 200 items=[] และ partial=false: ไม่มีรถผ่าน constraint แสดง empty state
- 200 partial=true: แสดงคำเตือน routingUnavailableCount/warnings; อาจได้ items=[] หากรถที่เหลือไม่ผ่าน constraint
- 503 ROUTING_UNAVAILABLE: attempted routes ทั้งหมดไม่พร้อม ให้ retry อย่างมีขอบเขต; อย่าสรุปว่าไม่มีรถ
- 409 INVALID_STATE/STALE_QUOTE/BOOKING_CONFLICT: refresh/rematch ตามบริบท; ไม่ blind retry mutation
- 401/403/404/400/429: ใช้ safe `{code,message,fieldErrors,traceId}` และ X-Trace-Id;404 ไม่เปิดเผย unrelated request

ก่อน accepted ทั้ง geometry เป็น null ตาม privacy contract เพราะตัด private Carrier endpoints อย่างปลอดภัยไม่ได้. แสดงคำว่า route geometry ถูก redact; ใช้ generalized gridCell/label “Approximate area” เท่านั้น ห้ามสร้างเส้นทางถนนสมมติหรือเปิด Carrier precise label/contact/plate. หลัง acceptance ใช้ existing authorized BookingView ตาม actor/state privacy matrix สำหรับ geometry/contact ที่อนุญาต; geometry ยังอาจ null หาก provider ไม่มีข้อมูลจริง เช่น finite FIXTURE ห้ามวาด road route สมมติ. Admin operational DTO ไม่เปิด exact locations/contact/geometry แม้งาน accepted/delivered. Admin UserView email/phone เป็นสิทธิ์จัดการบัญชีเฉพาะ ไม่ใช่ contact field ใน operational DTO

## Booking flow เดิม + public quote

Create Request → matches → exact route → POST `/api/v1/bookings` ด้วย requestId/tripId/quoteToken → Carrier accept → pickup → start-delivery → deliver/history. quote เป็น opaque HMAC อายุ10นาทีผูก actor/request/trip/revisions; ใช้ returned quoteExpiresAt และ server clock โดย now>=expiry ถูกปฏิเสธ ต้อง rematch ไม่ยืด expiry ฝั่ง client; ห้าม log/persist ใน analytics/URL หรือส่ง client price. Server revalidate ตอน submit/accept; quote replay ไม่ใช่ single-use แต่ active-request uniqueness/current state/signature/expiry/revisions ยังบังคับ. หลัง terminal booking อาจใช้ token เดิมได้เฉพาะยัง unexpired/current/reopened; UI ควร rematch ตามข้อมูลล่าสุด

PENDING: Carrier allowedActions ACCEPT/REJECT, Shipper CANCEL; ACCEPTED ทั้งสองฝ่าย CANCEL ได้ก่อน pickup. allowedActions เป็นข้อมูลแนะนำ ทุก command ตรวจสิทธิ์ใหม่. Admin ไม่ได้รับ booking actions

## Impact/Admin

Require from<to<=current asOf; [from,to) half-open. asOf เป็น current snapshot เท่านั้น ไม่มี historical reconstruction. completedShipments มาจาก deliveredAt; matching cohort มาจาก latestPickupAt และ current confirmed noncancelled status, Pending ไม่ใช่ success. Carrier matchingCohortSize/successfulMatches/rate เป็น null. Rates/utilization/shares หน่วย percent สองทศนิยม; savings THB สองทศนิยม, CO2 kg หกทศนิยม เป็น strings และติดลบได้. null=N/A ไม่ใช่0; 0/"0.00" เป็นผลที่คำนวณ/นับได้จริง เช่น known equal-cost savings หรือ empty completed count ต้องไม่แปลง missing baseline/rate เป็น0

metricCoverage ระบุ scope/aggregation/units/covered/missing/cohortSuccessesBySource/bySource/provenance/reasons. Full utilization ต้องมี known original load component+immutable maximum; reserved shares ใช้ cargo/advertised แยกกัน. ใช้ accepted actual new distance ใน emissions model. Mixed LIVE/FIXTURE: top-level estimates/rate null ให้แสดง bySource แยก; population counts ไม่ใช่ measured benefits. Baseline provenance อาจ SYNTHETIC แม้ route เป็น LIVE; ต้องแสดง assumptions/coverage ไม่อ้างผลลด CO2 ที่พิสูจน์แล้ว. ไม่มี baseline editing API

Authorized review extension2026-11-28: suspend ตัวเองหรือ last ACTIVE Administrator ได้409 INVALID_STATE โดยตรวจ actor/target/count ใน write guard เดียวกัน; field/endpoint เดิมไม่เปลี่ยน. Suspend จะ409 หากมี Pending/Active Booking หรือ persisted OPEN Trip อย่างใดอย่างหนึ่ง. OPEN Shipper Request อย่างเดียวไม่ block ตาม DR11 แต่ผู้ใช้ suspended ทำ protected actions/login ไม่ได้ และ session เดิมถูก invalidated. Reactivate ไม่เปลี่ยน/ข้าม lifecycle งาน; re-login ใหม่

Contract correction2026-12-04 (AC-71/BR-54/DR-11): work blocker ต้องส่ง **409 ACCOUNT_HAS_OPEN_WORK** ตาม approved docs08; implementation เดิมส่ง INVALID_STATE ผิดและได้รับการแก้ให้ตรง contract แล้ว. Self-suspension/last ACTIVE Administrator ยังคง **409 INVALID_STATE**. Frontend รองรับ legacy INVALID_STATE แบบ generic fallback ชั่วคราวได้ แต่ห้ามจัดทุก INVALID_STATE เป็นงานค้างหรือผูก logic กับ English message; ไม่ต้องเปลี่ยน shared fields/HTTP status. OPEN Shipper Request อย่างเดียวไม่ใช่ work blocker

## Routing/demo และหลักฐาน

Default DISABLED ให้503; เลือก FIXTURE หรือ LIVE ผ่าน server env ชัดเจน ไม่มี fallback. Fixture เป็น finite tuples ใน `routing/phase5-demo.json`; ใช้ future-valid synthetic date windows. LIVE ต้องมี reviewed provider URL/policy; generic driving/car ไม่รับรอง truck height/weight/hazmat suitability. UI attribution: OSRM, OpenStreetMap contributors, ODbL และ fix-map link ตาม provider policy. Reference: https://routing.openstreetmap.de/about.html และ https://www.openstreetmap.org/copyright

Actual synthetic HTTP examples อยู่ tests/reports/milestone-5.5/matching-examples.json, milestone-5.7/impact-examples.json และ milestone-5.8/admin-examples.json; signed tokens ในไฟล์เป็น redacted placeholder ใช้ submit ไม่ได้. ขอโทเคนใหม่จาก API จริง. Final evidence ใน milestone-5.9 แยก MySQL, controlled HTTP, finite FIXTURE และ permitted LIVE. ยังไม่ทดสอบ browser/frontend/production HTTPS/performance study และไม่มีการ deploy


ยืนยันครบ6 handoff points: redacted before acceptance; authorized (อาจ genuinely unavailable) after acceptance; explicit LIVE/FIXTURE without fallback; null vs true zero; server quote expiry+CSRF refresh; calculation-score/detour/numeric-ID server ordering. Full-search latency/provider capacity เป็นงาน Phase7–8 ไม่ใช่ performance claim ของ Phase5. Demo setup: docs/18-SYNTHETIC-DEMO.md
