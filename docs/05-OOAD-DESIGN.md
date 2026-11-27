# Backhaul Connect — Software Design Specification

**Phase 2 | Version 1.1 | Approved baseline; milestone 4.0 technical alignment**

เอกสารนี้อ้างอิง Phase 1 ในบทสนทนา: FR-01–50, NFR-01–26, BR-01–54, US-01–22, AC-01–76, AS-01–10 และ RD-01–10. เป็นแบบออกแบบ OOAD เท่านั้น ไม่ใช่ Java implementation, SQL schema, API contract หรือผลการทดสอบจริง. DR-07–12 อนุมัติแล้วและใช้ร่วมกับ DD-01–09; ไม่เปลี่ยน baseline IDs. เอกสาร Phase 0–1 อยู่ใน docs/01–04.

## 1. Scope and design principles

- Carrier ลงทะเบียนรถและเที่ยวรถ; Shipper สร้างคำร้อง ค้นหา จอง และติดตาม; Administrator จัดการบัญชี ตรวจสอบและดู analytics; Guest สมัคร/เข้าสู่ระบบ; Routing Service และ Map Tile Provider เป็น supporting actors.
- MVP: 1 จุดรับ 1 จุดส่ง; หนึ่งเที่ยวมี confirmed booking ที่ใช้งานได้เพียงหนึ่ง; สินค้าทั่วไป/เกษตรที่ไม่ต้องควบคุมอุณหภูมิ; 3 strategies; manual tracking; ราคากับ CO₂ เป็นประมาณการ.
- ไม่รวม live GPS, payment, multi-shipper cargo, multi-stop optimization, AI, ประกันภัย และ cold chain.
- Domain objects รักษากฎในตัวเอง; application services ประสานกฎข้าม object และ authorization; ไม่ให้ UI หรือ Controller เปลี่ยน status/remaining capacity โดยตรง.
- แผนภาพเป็น logical design; ชื่อ method และ type คือสัญญาเชิงแนวคิด ไม่ได้กำหนด endpoint, transaction technology, persistence mapping หรือ dependency versions.

## 2. Use Case Diagram และ Specification

ไฟล์ `uml/01-use-case.puml` แสดง system boundary, actor generalization, association, include และ extend. Authenticated User เป็น abstract actor เพื่อรวบพฤติกรรมร่วม ไม่ใช่ Role ที่สมัครได้. `include` หมายถึง behavior ที่เป็นส่วนหนึ่งของ use case เมื่อเข้าสู่ขั้นตอนนั้น; `extend` คือพฤติกรรมเสริมตามเงื่อนไข. การ login เป็น precondition ของ protected use cases ไม่ต้อง include login ทุกครั้ง. การเลือก strategy เป็น optional extension ของ matching; default คือ Balanced. การหาเส้นทางอาจไม่ถูกเรียกหากไม่ผ่าน basic constraints; map tile provider ใช้ในการแสดง route ไม่ใช่ผู้ให้ distance. System expiry คือ internal event ไม่ใช่ external actor.

ทุก use case ด้านล่างใช้เงื่อนไขร่วม: protected operations ต้องมีบัญชี ACTIVE, Role และ resource ownership ถูกต้อง; invalid input ต้องไม่ทำให้ข้อมูลเปลี่ยนแปลง; ข้อผิดพลาดห้ามเปิดเผย secret/stack trace. การอ่านข้อมูลต้องไม่เปิดเผยข้อมูลบุคคลที่ไม่เกี่ยวข้อง.

| UC | Goal / Actor | Preconditions | Main success flow | Alternative / exception | Postcondition | Trace |
|---|---|---|---|---|---|---|
| UC-01 | Browse/Register — Guest | ไม่ได้เข้าสู่ระบบ | เปิดหน้า landing → เลือก Carrier/Shipper → กรอกข้อมูล → validate → hash password → สร้างบัญชี | Email ซ้ำ, role Admin, ข้อมูลไม่ครบ → ปฏิเสธ | สร้าง ACTIVE account; ไม่สร้างถ้าผิด | FR-01; BR-01–02; US-01; AC-01–02 |
| UC-02 | Login/Logout — Guest/member | Login: มีบัญชี ACTIVE; logout: authenticated | รับ credentials → ตรวจ hash และสถานะ → ยืนยันตัวตน → เข้าหน้าตาม role; logout ยุติสิทธิ์ | credential ผิด/บัญชีระงับ → ปฏิเสธ; request หลัง logout ไม่ได้รับสิทธิ์ตามกลไกที่เลือก | authenticated หรือสิทธิ์สิ้นสุด | FR-02–03; US-02; AC-03–06,70 |
| UC-03 | Manage profile — member | own account | อ่าน profile → แก้ไข field ที่อนุญาต → validate → บันทึก | พยายามแก้ role, เจ้าของคนอื่น, invalid input → ปฏิเสธ | profile ที่อนุญาตถูกอัปเดต | FR-04; US-03; AC-11 |
| UC-04 | Manage vehicles — Carrier | active Carrier | เพิ่ม/ดู/แก้รถพร้อมความจุ ประเภทสินค้า และสถานะ → validate ownership และ capacity → บันทึก | ค่าติดลบ, รถคนอื่น, รถที่มีงานค้าง → ปฏิเสธการแก้ข้อมูลสำคัญหรือปิดรถ | รถพร้อมประกาศหรือ inactive ตามกฎ | FR-05–08; BR-03–08; US-04; AC-07–10,22 |
| UC-05 | Manage trips — Carrier | รถเป็นของตนและ active | ระบุ route, time, capacity, detour, price → validate ข้อจำกัด/overlap → OPEN → ดูหรือแก้/ยกเลิกเมื่อไม่มีงานค้าง | departure อดีต, arrival ไม่ถูกต้อง, ความจุเกิน, overlap, booking ค้าง → reject; หมดเวลาจะ EXPIRED | Trip ถูกสร้าง/แก้/ยกเลิกตามกฎ | FR-09–13; BR-05–10,15; US-05; AC-12–15,20–22 |
| UC-06 | Manage requests — Shipper | active Shipper | กรอก cargo, pickup, dropoff, time, budget, detour → validate → OPEN → ดู/แก้/ยกเลิก | cargo ไม่รองรับ, เวลา/หน่วยไม่ถูกต้อง, active/pending booking → reject; หมดเวลา EXPIRED | Request ที่ถูกต้องอยู่ในระบบ | FR-14–17; BR-11–16; US-11; AC-16–19,21–23 |
| UC-07 | Find matches — Shipper | own OPEN request, pickup window valid | โหลดเที่ยวที่เปิดรับ → กรอง basic constraints → routing → ETA, detour, quote → กรอง route/cost → score → rank → แสดง breakdown | ไม่มีรถผ่าน: empty state; routing ไม่พร้อม: แยก unavailable ออกจาก incompatible; unauthorized/expired: reject | MatchResult ชั่วคราว ไม่เปลี่ยนความจุหรือสถานะ request | FR-18–20,22–24; BR-17–29; US-12–14; AC-24–38,42 |
| UC-08 | Change strategy — Shipper | UC-07 พร้อมเริ่ม/มีผลค้นหา | เลือก Distance/Cost/Balanced → เรียก matching ด้วย strategy ที่เลือก → จัดอันดับใหม่ | strategy ไม่รองรับ → แจ้งข้อผิดพลาด; candidate stale → revalidate | strategy ของการค้นหาครั้งนั้นเปลี่ยน; ไม่แก้ global singleton | FR-21–22; BR-24–29; US-13; AC-32–35,38 |
| UC-09 | Compare routes — Shipper | authorized match result | แสดง original และ new route, distance/detour, duration, quote, assumptions | ไม่มี geometry/metrics หรือหมดอายุ → แจ้งข้อมูลไม่พร้อมและให้ rematch; ไม่สร้างระยะทาง | ผู้ใช้เห็นข้อมูลประกอบการตัดสินใจ | FR-25–29; BR-20–22; US-15; AC-39–43 |
| UC-10 | Submit booking — Shipper | own OPEN request, eligible OPEN trip, displayed quote | ตรวจ owner, current eligibility และ quote → ตรวจ exclusivity/revisions อีกครั้งใน atomic boundary → สร้าง PENDING + history → request PENDING_BOOKING | รถถูกจอง/ราคาเปลี่ยน/คำร้องมีงานอยู่แล้ว/หมดเวลา → reject และ rematch | Pending หนึ่งรายการต่อ request; capacity ไม่เปลี่ยน | FR-30,33; BR-30–35; US-16; AC-44–45,49,54–55 |
| UC-11 | View booking requests — Carrier | owns trip | โหลด pending/history ของเที่ยวตน → แสดง cargo, price, pickup/dropoff ที่จำเป็น | ไม่มีรายการ → empty; unauthorized → reject | ไม่มี state change | FR-31; BR-03; US-06; AC-53 |
| UC-12 | Accept booking — Carrier | owns trip; PENDING | revalidate constraints/quote/time → atomic recheck revisions, capacity และ exclusivity → ACCEPTED/RESERVED/BOOKED → หัก capacity → reject pending อื่นและปรับ request → บันทึก history | ข้อมูล stale, routing failure, competing winner → ไม่ accept; failure → rollback; price changed: DR-09 | อัปเดตทุก entity หรือไม่มีการเปลี่ยนแปลง; active confirmed booking ไม่เกินหนึ่ง | FR-32–34; BR-34–38; US-07; AC-46,48–49,52,54,56 |
| UC-13 | Reject booking — Carrier | own PENDING booking | reject + reason/history → request OPEN หรือ EXPIRED ตามเวลา | ไม่ใช่ PENDING หรือไม่ใช่เจ้าของ → reject action | Booking REJECTED; ไม่หัก/คืน capacity | FR-32; BR-33,42; US-07; AC-47 |
| UC-14 | Cancel booking — Shipper / Carrier | PENDING (Shipper เท่านั้น) หรือ ACCEPTED ก่อน pickup (ทั้งสองฝ่ายที่เป็นเจ้าของ) | validate transition → CANCELLED + history → release เฉพาะถ้าเคย ACCEPTED → reopen/expire request; trip เปิดใหม่เฉพาะพร้อมและยังไม่ออกเดินทาง | terminal/หลัง pickup/ผู้ใช้ไม่เกี่ยวข้อง → reject; repeated cancel ไม่คืนซ้ำ | สถานะและ capacity สอดคล้องกัน | FR-35–36; BR-39–42,45–47; US-08,17; AC-50–51,61 |
| UC-15 | Update shipment status — Carrier | own accepted/in-progress booking | confirm pickup → start delivery → confirm delivery; ตรวจ transition ทีละขั้น, audit, synchronize trip/request | skip state, non-owner, terminal → reject | trip/request เป็น IN_PROGRESS/IN_TRANSIT หลัง pickup และ COMPLETED เมื่อ delivered | FR-37,39–40; BR-43–48; US-09; AC-57–62,64 |
| UC-16 | Track shipment/history — Carrier/Shipper | party of booking | โหลด latest state และ ordered events → แสดง timeline | booking คนอื่นหรือไม่พบ → reject | ไม่มี state change | FR-38–39; BR-47; US-18; AC-62–63 |
| UC-17 | View own impact — Carrier/Shipper | member | โหลดข้อมูลตนเอง → count delivered → คำนวณ metrics ที่มีข้อมูลครบ → แสดงช่วงเวลา/หน่วย/baseline | ไม่มี baseline/factor/denominator → N/A; negative savings/emissions allowed | Summary ไม่เปลี่ยน booking | FR-41–46; BR-49–52; US-10,19; AC-65–68,73–75 |
| UC-18 | Manage accounts — Admin | active Admin | ดู accounts → เลือก suspend/reactivate → ตรวจงานค้าง → บันทึกสถานะ | non-admin, pending/active booking หรือ open trip → reject suspend (DR-11 ชี้แจง) | account status เปลี่ยนเมื่อผ่านกฎ | FR-47–48; BR-53–54; US-20; AC-69–71,76 |
| UC-19 | Monitor operations — Admin | active Admin | อ่าน trip/request/booking และข้อมูลที่จำเป็น | ไม่มีสิทธิ์ → reject; ไม่อนุญาต accept แทน Carrier | read-only operation | FR-49; BR-53; US-21; AC-69,72 |
| UC-20 | System impact — Admin | active Admin | โหลด aggregate metrics → คำนวณและแสดง assumptions/baseline | ข้อมูลไม่ครบ N/A; ห้ามแก้ผลทดลองโดยพลการ | read-only system analytics | FR-50; BR-49–53; US-22; AC-65–68,72–75 |

### Internal expiry behavior (ไม่เพิ่ม Actor)

FR-13/AC-21: เมื่อถึง departure ของ OPEN trip ให้ EXPIRED; pending bookings ต้อง REJECTED และ request ที่เกี่ยวข้อง reopen หรือ expire ตามเวลารับสินค้า. Request ที่ OPEN และเลย latest pickup ให้ EXPIRED. สำหรับ PENDING_BOOKING ที่หมดเวลา pickup แต่ trip ยัง OPEN เป็น approved DR-08. ไม่ expire RESERVED/BOOKED เพียงเพราะถึง departure หรือ pickup deadline; กรณีผิดนัดหลังยืนยันยังไม่มี workflow recovery เต็มรูปแบบ. การตรวจ expiry ต้องทำ ณ เวลาที่ใช้งาน ไม่พึ่ง background scheduler อย่างเดียว.

## 3. Domain Model

ไฟล์ `uml/02-domain-model.puml` เป็น conceptual model ไม่ใส่รายละเอียด service/DB. User มี subtype Carrier, Shipper, Administrator (หนึ่งบัญชีหนึ่ง Role). Carrier owns Vehicle; Vehicle มี Trip หลายรายการในประวัติ แต่เวลาเที่ยวที่ active ต้องไม่ทับกัน. Shipper creates ShipmentRequest. Route, Cargo, FreightQuote และ BookingStatusEvent เป็นข้อมูลประกอบที่มีความหมายร่วมกับเจ้าของ. MatchResult เป็น derived/transient object; ไม่ใช่ Booking หรือ persisted MATCHED state. ImpactBaseline เป็นข้อมูลอ้างอิง optional ที่ต้องมี provenance/assumptions. ไม่เพิ่ม Shipment entity แยกใน MVP เพราะ Booking lifecycle ทำหน้าที่ติดตามสินค้าแล้ว; request และ booking ยังคงแยกกัน.

### Relationships and multiplicities

| Relationship | Multiplicity | เหตุผล |
|---|---|---|
| User ← Carrier/Shipper/Administrator | Generalization | subtype ใช้พฤติกรรมบัญชีร่วมและแตกต่างด้านสิทธิ์ |
| Carrier — Vehicle | 1 : 0..* | รถมีเจ้าของหนึ่งราย; Carrier อาจยังไม่มีรถ; class model ใช้ shared aggregation เป็นการจัดกลุ่ม ไม่ลบรถ/ประวัติอัตโนมัติ |
| Vehicle — BackhaulTrip | 1 : 0..* | เที่ยวรถหนึ่งรายการใช้รถหนึ่งคัน; รถมีเที่ยวในประวัติหลายรายการ |
| BackhaulTrip ◆— Route | 1 : 1 | original route เป็น value ของเที่ยวรถ |
| Route → Location | origin 1, destination 1 | ตำแหน่งเป็น value object; ไม่จำเป็นต้องมี identity ร่วมใน DB |
| Shipper — ShipmentRequest | 1 : 0..* | คำร้องหนึ่งรายการเป็นของผู้ส่งคนเดียว |
| ShipmentRequest ◆— Cargo | 1 : 1 | ข้อมูลสินค้าขึ้นกับคำร้อง; แก้ไขได้เฉพาะเมื่อกฎอนุญาต |
| ShipmentRequest → Location | pickup 1, dropoff 1 | จุดรับและส่งแยกกัน |
| Booking → BackhaulTrip | 0..* : 1 | หลาย pending/ประวัติได้ แต่ confirmed ที่ active ได้เพียงหนึ่ง |
| Booking → ShipmentRequest | 0..* : 1 | คำร้องจองใหม่ได้เมื่อรายการเก่าสิ้นสุด แต่มี pending/active ได้เพียงหนึ่ง |
| Booking ◆— FreightQuote | 1 : 1 | ราคาและ revision snapshot ที่ผู้ส่งรับทราบ |
| Booking ◆— BookingStatusEvent | 1 : 1..* | เก็บประวัติตั้งแต่สร้าง PENDING; append-only |
| BookingStatusEvent → User | 0..1 | system action ใช้ SYSTEM identity; ไม่ปลอมเป็นผู้ใช้ |
| ShipmentRequest — MatchResult | 1 : 0..* | ผลค้นหาชั่วคราว ไม่ reserve capacity |
| MatchResult → BackhaulTrip | 0..* : 1 | ผลหนึ่งรายการอ้างถึงเที่ยวหนึ่ง |
| Booking — ImpactBaseline | 1 : 0..1 | อาจไม่มี baseline จึงรายงาน N/A |

## 4. Design Class Diagrams

แยก 3 ภาพเพื่อลดความหนาแน่น: `03-domain-class.puml`, `04-matching-class.puml`, `05-application-class.puml`. ชื่อที่ปรากฏซ้ำหมายถึง class/interface เดียวกัน. `+` public, `-` private; inheritance เป็นเส้นทึบหัวสามเหลี่ยม; realization เป็นเส้นประหัวสามเหลี่ยม; composition เป็นเพชรทึบ; aggregation เป็นเพชรโปร่ง; association เส้นทึบ; dependency เส้นประลูกศร. Type ในภาพเป็น conceptual Java-like types ไม่ใช่ source code.

| Class / Group | Responsibility | Invariants / dependencies |
|---|---|---|
| User + subtypes | identity, account status, profile | Role fixed; hash only; authorization ตรวจที่ services |
| Vehicle | max capacity, supported cargo, activity | >0 max capacities; owner only; deactivation checks งานค้างข้าม entity |
| Capacity | value of kg/m³; compare/add/subtract | ไม่ติดลบ; immutable concept; reserve ต้องไม่เกิน remaining |
| BackhaulTrip | schedule, original route, price policy, reservation lifecycle | remaining ไม่เกิน advertised; status OPEN เท่านั้นที่ reserve ได้; no setters for invariants |
| ShipmentRequest | cargo, pickup/dropoff, windows, budget, lifecycle | weight/volume/budget >0; valid time; only one pending/active booking enforced by service |
| Booking | current state, quote and transition history | private transition; valid transition only; cross-entity atomicity outside entity |
| FreightQuote | agreed amount, route metrics and revision snapshot | เปรียบเทียบราคากับข้อมูลสำคัญ; ไม่ยืนยันราคาที่เปลี่ยนโดยพลการ |
| Route / Location / PricePolicy | value objects | valid locations, fixed ordering; base/rate nonnegative (DR-12) |
| MatchingEngine | orchestrate filtering and scoring, rank | no mutation of shared strategy; use same constraints for all strategies |
| MatchingStrategy + concrete strategies | compute score | input only eligible metrics; output 0–100; DR-07 approved |
| EligibilityPolicy + TimeWindowEvaluator | basic and route/cost eligibility | used at search and booking; validate time with leg durations, waiting and handling |
| RoutingService | route metrics contract | provider-independent; unavailable must not invent distance |
| CostCalculator | estimate freight quote | uses carrier price policy, detour, canonical amount |
| BookingService / TrackingService | authorize and coordinate booking lifecycle | all-or-nothing; revalidate versions and clock; no DB lock mechanism specified here |
| Account/Vehicle/Trip/Request services | user goals and validation across entities | enforce ownership and Role, maintain consistency |
| ExpiryService | enforce time-based expiry | no active reservation expired automatically; DR-08 approved pending expiry |
| ImpactService / ImpactCalculator | own/system analytics and optional metric calculation | separate planned vs actual; baseline provenance; never fabricate |
| AdminService | account controls / read-only operational view | cannot act as carrier; guard against orphaned jobs |
| Repository interfaces / PasswordHasher / AuthenticationContext | abstract persistence/security capabilities | dependency inversion; implementation deferred |

**OOP:** Encapsulation: `BackhaulTrip.reserve/release`, `Booking.transition`; Abstraction: `MatchingStrategy`, `RoutingService`; Inheritance: User subtypes; Polymorphism: `calculateScore` dispatched by chosen strategy; Association: Booking to Trip and Request; Aggregation: Carrier–Vehicle; Composition: Booking–Quote/StatusEvent and Request–Cargo. VehicleType uses enum rather than empty subclasses; see DR-12. SRP separates eligibility, route, quote, scoring and impact. OCP adds strategy without engine modifications; LSP concrete strategies obey eligible-input and score-range contract; ISP narrowly focused interfaces; DIP depends on abstractions. Repository interfaces are conceptual only; no database mapping here. State Pattern is not required: enum and guarded transitions suffice for MVP. No Factory/Observer unless justified later.

### Matching contract

Basic filtering: trip OPEN/not departed, active vehicle and carrier, cargo weight/volume/type. Then obtain route metrics using consistent profile; route order origin→pickup→dropoff→destination. Estimate time including 15 min loading and unloading (RD-06), waiting until earliest pickup if needed, pickup within window, delivery by deadline, trip end by latest arrival. Validate detour <= min(carrierMax, shipperMax) and quote <= budget. If routing unavailable, exclude as unavailable, not incompatible. Score only eligible candidates; all weights nonnegative and sum 1. `detour=max(0,new-original)`, `quote=base+detour*rate`, `Sd=1-detour/sharedMax`, `Sc=1-quote/budget`, `Su=(cargoWeight/remainingWeight+cargoVolume/remainingVolume)/2`. Balanced score = 100*(.45*Sd+.35*Sc+.20*Su). Cost score = 100*Sc. Distance-only score approved DR-07 = 100*(1-detour/requestMax) to satisfy AC-32 for variable shared limits; approved per decision log. Sort full precision score descending, detour ascending, trip ID ascending. Round only for display (approved DR-12). Quote freshness must not be inferred from displayed score.

### Concurrent booking contract

At submit verify ownership and eligibility, then enforce one pending/active booking per request in atomic boundary. At accept obtain fresh route/quote outside critical write section when possible; recheck current revisions, time windows, status, exclusivity and capacity inside atomic boundary. If inputs changed, reject/retry rather than commit stale validation. Persist accepted booking, reserved trip, booked request, history and rejection of competing pending bookings together. No storage-specific lock or SQL design selected. Cancel releases exactly once only from ACCEPTED. Pickup versus cancel and expiry versus accept are mutually exclusive atomic outcomes. A request's OPEN state does not imply its historical bookings are deleted.

## 5. Behavioral diagrams

| File | Scenario | Important alternatives |
|---|---|---|
| 06-seq-matching | UC-07/08 | ownership, basic rejection, route unavailable, no results |
| 07-seq-submit-booking | UC-10 | stale quote, duplicate request, concurrent modification |
| 08-seq-accept-booking | UC-12 | current constraints, concurrent winner, rollback, competing pending rejected |
| 09-seq-cancel-booking | UC-14 | pending no release, accepted release once, terminal/invalid |
| 10-seq-tracking | UC-15/16 | transition order, authorization, history |
| 11-activity-matching | UC-07/08 | candidate loop, all guards and ranking |
| 12-activity-booking | UC-10–15 | accept/reject, conflict, cancel before pickup, tracking |
| 13-state-booking | Booking | pending/accepted/transport/terminal guards |
| 14-state-trip | Trip | reserve/expiry/reopen, completion |
| 15-state-request | Request | open/pending/booked/in transit/completed; reopen/expire |

Sequence notation: actor → boundary → control/service → entities/ports; `alt` mutually exclusive outcomes; `loop` repetition; `group` logical atomic boundary (not a concrete DB transaction implementation). Calls to repository in diagrams represent logical loading/persistence of state changes, not a repository mutating domain invariants itself. Activity diagrams show process flow and decision guards, not a DB transaction or an algorithm implementation. State diagrams show valid states/events and guards; terminal states have no outgoing business transitions.

### Cross-entity consistency

| Event | Booking | Trip | Request | Capacity |
|---|---|---|---|---|
| create request | — | — | OPEN | unchanged |
| submit | PENDING | OPEN | PENDING_BOOKING | unchanged |
| accept | ACCEPTED | RESERVED | BOOKED | minus cargo once |
| competing reject | REJECTED | RESERVED | OPEN/EXPIRED | unchanged |
| reject pending | REJECTED | unchanged | OPEN/EXPIRED | unchanged |
| cancel pending | CANCELLED | unchanged | OPEN/EXPIRED | unchanged |
| cancel accepted | CANCELLED | OPEN/EXPIRED or DR-10 | OPEN/EXPIRED | plus cargo once |
| pickup | PICKED_UP | IN_PROGRESS | IN_TRANSIT | unchanged reservation accounting |
| delivery starts | IN_TRANSIT | IN_PROGRESS | IN_TRANSIT | unchanged |
| delivered | DELIVERED | COMPLETED | COMPLETED | retain historical reserved amount; not available for new booking |
| expire open trip | pending REJECTED if any | EXPIRED | OPEN/EXPIRED | unchanged |
| expire pending request (DR-08) | REJECTED | unchanged | EXPIRED | unchanged |

A completed trip is not reopened even though the physical cargo is unloaded. Remaining capacity is a trip-specific reservation accounting field, not real-time sensor data.

## 6. Traceability and verification

| Module | FR | US | BR | AC | Diagram files |
|---|---|---|---|---|---|
| Accounts | 01–04 | 01–03 | 01–03 | 01–06,11 | 01,02,03,05 |
| Vehicle | 05–08 | 04 | 03–08 | 07–10,22 | 01,02,03,05 |
| Trips | 09–13 | 05 | 05–10,15 | 12–15,20–22 | 01,02,03,05,14 |
| Requests | 14–17 | 11 | 11–16 | 16–19,21–23 | 01,02,03,05,15 |
| Matching | 18–24 | 12–14 | 17–29 | 24–38 | 01,04,06,11 |
| Route | 25–29 | 15 | 20–22 | 39–43 | 01,04,06,11 |
| Booking | 30–36 | 06–08,16–17 | 30–42 | 44–56 | 01,03,05,07–09,12–15 |
| Tracking | 37–40 | 09,18 | 43–48 | 57–64 | 01,03,05,10,12–15 |
| Impact | 41–46 | 10,19 | 49–52 | 65–68,73–75 | 01,02,05 |
| Admin | 47–50 | 20–22 | 53–54 | 69–72,76 | 01,03,05 |

| NFR | Design response | Later verification |
|---|---|---|
| 01–05 | filter before expensive route calls, stateless strategy, measurable boundaries | API p95, 500-route-ready benchmark, E2E response, 20 users, 1000/2000 dataset |
| 06–12 | hash port, authentication context, owner/role checks, input validation, privacy | security tests, inspect storage and deployment HTTPS; query safety in Phase 3+ |
| 13–17 | atomic cross-entity updates, revalidation, history, routing failure handling | transaction failure and concurrency tests, audit review |
| 18–21 | user goals, empty/error states, role-specific views | 375/768/1440px, browser test, keyboard/labels, usability >=80% |
| 22–24 | domain, services, interfaces, narrow responsibilities | code review, add strategy without engine change |
| 25–26 | traceability and explicit invariants | coverage >=80% in agreed domain/matching scope, documentation review |

Review scenarios (design walkthrough, not executed tests): AC-25/26/27/28/29/30 each rejects candidate; AC-32 variable shared maximum counterexample must be reconciled; AC-48 concurrent accepts yield one winner; AC-52 rollback no partial states; AC-51 repeated cancellation no double release; AC-60 invalid transition rejected; AC-67 missing baseline N/A; AC-71 no suspended account with outstanding work. Boundary cases to add: exactly capacity/detour/budget limits; equal score tie-break; price/revision change; expiry vs accept; pickup vs cancel; duplicate submit; routing unavailable across all candidates.

## 7. Decision log / open issues

| ID | Decision / clarification | Status |
|---|---|---|
| DR-01 | Booking multiplicity historical vs active cardinality enforced as business invariant | inherited BR-31–34 |
| DR-02 | revalidate at accept + atomic revision/time/exclusivity check | inherited BR-35–38; mechanism deferred |
| DR-03 | MATCHED transient, no persisted status | inherited RD-08 |
| DR-04 | separate capacity-fit score vs utilization | inherited Phase 1 metric definitions |
| DR-05 | routing unavailable is not synthetic distance | inherited AC-42 |
| DR-06 | cancel releases only from ACCEPTED once | inherited BR-39–40 |
| DR-07 | Distance-only normalized by request max, not candidate-specific shared max; balanced unchanged | approved resolution; AC-32 preserved |
| DR-08 | pending request expires after latest pickup; system rejects pending booking and records reason | approved clarification |
| DR-09 | changed price/material quote makes pending booking unusable; propose reject with STALE_QUOTE, reopen/expire request, user rematches; transient route failure leaves PENDING if not expired | approved; preserves AC-54 |
| DR-10 | after cancel accepted, trip not eligible to reopen before departure (e.g. vehicle unavailable) becomes CANCELLED; after departure EXPIRED; pending cancellation leaves trip unchanged | approved clarification of BR-41 |
| DR-11 | suspend guard treats any pending/active booking OR open trip as blocking; suspended shipper requests not matchable until reactivated | approved clarification of BR-54 |
| DR-12 | use VehicleType enum instead of Truck/Pickup subclasses (no unique behavior currently); immutable value objects, BigDecimal for monetary/decimal quantities; nonnegative prices/rates; round for display, compare canonical money at consistent precision; no new schema | approved; precision defined by DD-02 and TC-02 |

DR-09/10 alternatives in diagrams deliberately marked by this decision log; diagrams show approved DR-09/10 behavior; milestone 4.0 aligns transaction outcomes. Additional unresolved real-world limitations: shipment failure after pickup, booking no-show, verification of claimed vehicle load, actual truck route restrictions, verified emission factors, and concrete impact denominator/cohort policy. These are not claimed solved. NFR targets remain untested. Admin suspend, field lengths and canonical precision follow approved DD/TC contracts.

## 8. Phase 2 review and exit

- Deliverables: 20 use case specifications, conceptual domain model, 3 class diagram views, 5 sequence diagrams, 2 activity diagrams, 3 state machine diagrams, module-level RTM and decision log.
- Proposed division for 2 members: one domain/matching/class design; one use cases/booking behavior/RTM. For 3: one actors/use cases/domain, one class/matching, one booking/state/QA. For 4: one actors/use cases, one domain/class, one matching/sequence/activity, one booking/state/traceability review. All review shared rules.
- Exit criteria: stakeholder approves decision log; all MVP requirements mapped; diagram names and multiplicities consistent; every terminal/illegal state and concurrency scenario reviewed; diagram rendering/syntax validation completed in local PlantUML; no unapproved feature added.
- Current status: Phase 0–3 approved; Phase 4 authorized from 4.0. Actual diagram/tool/application verification is recorded in PROGRESS.md and milestone reports, not implied by design approval.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).
