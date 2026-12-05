# Backhaul Connect — Software Requirements Specification (SRS)

> MVP scope exception approved2026-12-05: **NFR-20 WAIVED for MVP**, per owner “อนุมัติยกเว้น NFR-20 สำหรับ MVP”. Original requirement row/ID/target below remain unchanged for traceability; no human usability PASS is claimed. See [Decision Log](11-DECISIONS.md) and [waiver](../experiments/design/MVP-WAIVER.md). All other requirements remain applicable.


**Phase 1 | Approved | Version 1.0 | MVP requirements baseline**

ถอดและจัดระเบียบจาก Phase 1 ที่ได้รับอนุมัติ: 50 FR, 26 NFR, 22 US, 6 actors, 17 page requirements. Business Rules และ Acceptance Criteria แยกไว้ใน `03-BUSINESS-RULES.md` และ `04-ACCEPTANCE-CRITERIA.md`. Phase 2 DR-07–12 และ Phase 3 DD-01–09 อนุมัติแล้ว; ดู 11-DECISIONS.md และ technical clarifications ใน 12-PHASE4-CONTRACTS.md. ไม่ใช่ implementation หรือผลทดสอบ.

## 1. Overview & scope
Web application จับคู่เที่ยวรถกลับกับคำร้องขนส่ง โดยใช้ rule-based filtering + multi-criteria scoring. Stack ที่เสนอ: Java/Spring Boot, React/TypeScript/Tailwind, MySQL, Leaflet/OSM, OSRM. OOP, OOAD, SOLID, Strategy Pattern เป็นหลัก. MoSCoW: Must จำเป็นต่อ core; Should ควรมีแต่ไม่ขัดขวาง core demo; Could เสริม; Won't นอก scope.

| ID | Assumption |
|---|---|
| AS-01 | ขนส่งทางถนนภายในประเทศไทย |
| AS-02 | รถกระบะและรถบรรทุกทั่วไป |
| AS-03 | สินค้าทั่วไปที่ไม่ต้องควบคุมอุณหภูมิ |
| AS-04 | เที่ยวรถมีต้นทางและปลายทางหลักอย่างละหนึ่งจุด |
| AS-05 | เพิ่มจุดรับหนึ่งจุดและส่งหนึ่งจุด |
| AS-06 | หนึ่งเที่ยวมี confirmed active booking ได้เพียงหนึ่ง |
| AS-07 | Carrier อัปเดต tracking ด้วยตนเอง |
| AS-08 | ราคาและ CO₂ เป็นค่าประมาณ |
| AS-09 | ใช้ข้อมูลจำลองทดสอบเบื้องต้น |
| AS-10 | หน่วย kg, m³, km, THB; เวลา Asia/Bangkok |

Out of scope: payment, real-time GPS, multi-shipper cargo, multi-stop optimization, AI/ML, cold chain/dangerous cargo, insurance, native mobile, dynamic pricing/auction. Capacity/Eco-Friendly strategies ไม่อยู่ใน MVP.

## 2. Actors
| ID | Actor | Responsibilities |
|---|---|---|
| ACT-01 | Carrier | จัดการรถ/เที่ยวรถ ยืนยันหรือปฏิเสธการจอง อัปเดตสถานะ |
| ACT-02 | Shipper | สร้างคำร้อง เลือก strategy เปรียบเทียบรถ จอง ติดตาม |
| ACT-03 | Administrator | ดูผู้ใช้ ระงับ/เปิดบัญชี ตรวจรายการ ดู system impact |
| ACT-04 | Guest | Landing Page, สมัครและเข้าสู่ระบบ |
| ACT-05 | External Routing Service | คำนวณเส้นทาง ระยะทาง เวลา |
| ACT-06 | Map Tile Provider | แผนที่สำหรับแสดงผล |

Matching Engine และ Database เป็นองค์ประกอบภายใน ไม่ใช่ External Actors.

### Role permission matrix
| Function | Guest | Carrier | Shipper | Admin |
|---|---|---|---|---|
| Landing Page | Yes | Yes | Yes | Yes |
| Register | Yes | No | No | No |
| Login | Yes | No | No | No |
| Own profile/logout | No | Yes | Yes | Yes |
| Register/manage vehicle & trip | No | Yes | No | No |
| Create/manage shipment request | No | No | Yes | No |
| Find matches/change strategy/compare routes | No | No | Yes | No |
| Submit booking | No | No | Yes | No |
| Accept/reject booking | No | Yes | No | No |
| Cancel booking subject to rules | No | Yes | Yes | No |
| Update shipment status | No | Yes | No | No |
| Own history | No | Yes | Yes | Yes |
| Own impact | No | Yes | Yes | No |
| System impact/manage users/monitor operations | No | No | No | Yes |

Role and resource ownership must be enforced server-side, not only through UI.

## 3. Functional Requirements

### M01 — User Management
| ID | Requirement | Priority |
|---|---|---|
| FR-01 | สมัครสมาชิกเป็น Carrier หรือ Shipper | Must |
| FR-02 | เข้าสู่ระบบและออกจากระบบ | Must |
| FR-03 | ตรวจสอบสิทธิ์ตาม Role | Must |
| FR-04 | ดูและแก้ไข Profile ตนเอง | Should |

Input: full name nonblank; email valid and unique; password at least 8 characters; phone supported format; role CARRIER/SHIPPER. Admin ไม่เปิดให้สมัครเอง.

### M02 — Vehicle Management
| ID | Requirement | Priority |
|---|---|---|
| FR-05 | Carrier เพิ่มยานพาหนะ | Must |
| FR-06 | Carrier ดูรายการรถตนเอง | Must |
| FR-07 | Carrier แก้ไขหรือปิดใช้งานรถตามเงื่อนไข | Should |
| FR-08 | ตรวจสอบ maximum weight, volume และ cargo compatibility | Must |

Vehicle information: ID (Long), license plate (String), vehicle type (Enum), max weight (Decimal kg), max volume (Decimal m³), supported cargo categories (Collection), status (Enum). ตัวอย่าง ID 1001, PICKUP_TRUCK, 1000 kg, 5 m³, GENERAL/AGRICULTURAL, ACTIVE.

### M03 — Backhaul Trip Management
| ID | Requirement | Priority |
|---|---|---|
| FR-09 | Carrier ประกาศเที่ยวรถกลับ | Must |
| FR-10 | Carrier ดูรายการเที่ยวรถตนเอง | Must |
| FR-11 | Carrier แก้ไขหรือยกเลิกเที่ยวรถตามเงื่อนไข | Must |
| FR-12 | ตรวจสอบความจุ วันเวลา และความพร้อมของรถ | Must |
| FR-13 | ปิดเที่ยวรถที่หมดเวลาหรือไม่เปิดรับสินค้าแล้ว | Must |

Trip fields: vehicle, origin, destination, departure, latest arrival, available weight/volume, max detour, base freight price, detour rate, status. ตัวอย่างสมมติ เชียงใหม่ → กรุงเทพฯ, 10 Dec 2026 08:00–22:00, 600 kg / 2.4 m³, 50 km, 1700 THB + 20 THB/km, OPEN. ความจุประกาศต้องไม่เกินพื้นที่ที่มีอยู่จริง ไม่ใช้ max vehicle capacity โดยอัตโนมัติ.

### M04 — Shipment Request
| ID | Requirement | Priority |
|---|---|---|
| FR-14 | Shipper สร้างคำร้องขนส่งสินค้า | Must |
| FR-15 | Shipper ดูรายการคำร้องตนเอง | Must |
| FR-16 | Shipper แก้ไขหรือยกเลิกคำร้องตามเงื่อนไข | Must |
| FR-17 | ตรวจสอบประเภทสินค้า น้ำหนัก ปริมาตร งบประมาณ และเวลา | Must |

Request fields: cargo name/category/weight/volume, pickup/drop-off, earliest/latest pickup, delivery deadline, budget, max detour. ตัวอย่างสมมติ ลำไย AGRICULTURAL 300 kg / 1.2 m³, ลำพูน → กรุงเทพฯ, pickup 10 Dec 2026 08:00–11:00, delivery deadline 21:00, 2500 THB, 50 km. Reject สินค้านอก scope.

### M05 — Smart Matching Engine
| ID | Requirement | Priority |
|---|---|---|
| FR-18 | ค้นหาเที่ยวรถที่พร้อมรับสินค้า | Must |
| FR-19 | กรองเที่ยวรถด้วย Hard Constraints | Must |
| FR-20 | คำนวณ Matching Score 0–100 | Must |
| FR-21 | Shipper เลือก Matching Strategy | Must |
| FR-22 | จัดอันดับรถตาม Matching Score | Must |
| FR-23 | แสดงรายละเอียดและเหตุผลของคะแนน | Must |
| FR-24 | แสดงข้อความเมื่อไม่พบรถเหมาะสม | Must |

### M06 — Route Comparison
| ID | Requirement | Priority |
|---|---|---|
| FR-25 | แสดงเส้นทางเดิมของเที่ยวรถ | Must |
| FR-26 | แสดงเส้นทางหลังเพิ่มจุดรับและส่ง | Must |
| FR-27 | คำนวณ Original Distance, New Distance, Detour | Must |
| FR-28 | แสดงเวลาและราคาประมาณการ | Must |
| FR-29 | แจ้งข้อผิดพลาดเมื่อ Routing Service ไม่ทำงาน | Must |

Fixed waypoint order: Origin → Pickup → Drop-off → Trip Destination. ไม่ต้องสร้าง full VRP solver.

### M07 — Booking Management
| ID | Requirement | Priority |
|---|---|---|
| FR-30 | Shipper ส่งคำขอจองจาก Matching Results | Must |
| FR-31 | Carrier ดูคำขอจองที่เข้ามา | Must |
| FR-32 | Carrier ยืนยันหรือปฏิเสธคำขอจอง | Must |
| FR-33 | ตรวจสอบข้อจำกัดและความจุซ้ำก่อนยืนยัน | Must |
| FR-34 | ปรับความจุและสถานะเที่ยวรถเมื่อยืนยันสำเร็จ | Must |
| FR-35 | Carrier/Shipper ยกเลิกการจองตามกฎ | Must |
| FR-36 | คืนความจุที่จองเมื่อยกเลิกก่อนรับสินค้า | Must |

### M08 — Shipment Tracking
| ID | Requirement | Priority |
|---|---|---|
| FR-37 | Carrier อัปเดตสถานะขนส่งตนเอง | Must |
| FR-38 | Shipper ติดตามสถานะสินค้าตนเอง | Must |
| FR-39 | บันทึกวันเวลาและประวัติการเปลี่ยนสถานะ | Must |
| FR-40 | ปฏิเสธการเปลี่ยนสถานะที่ไม่ถูกต้อง | Must |

### M09 — Impact Dashboard
| ID | Requirement | Priority |
|---|---|---|
| FR-41 | แสดงจำนวนรายการขนส่งสำเร็จ | Must |
| FR-42 | คำนวณ Matching Success Rate ตามนิยาม | Should |
| FR-43 | คำนวณ Vehicle Capacity Utilization | Should |
| FR-44 | คำนวณ Estimated Cost Savings เมื่อมี Baseline | Should |
| FR-45 | คำนวณ Estimated CO₂ Avoided เมื่อมีข้อมูลเพียงพอ | Should |
| FR-46 | แสดงสมมติฐานและ Baseline | Must |

### M10 — Administrator Management
| ID | Requirement | Priority |
|---|---|---|
| FR-47 | Admin ดูรายการผู้ใช้งาน | Should |
| FR-48 | Admin ระงับ/เปิดบัญชีตามเงื่อนไข | Should |
| FR-49 | Admin ตรวจสอบเที่ยวรถ คำร้อง และ Booking | Should |
| FR-50 | Admin ดู System Impact Analytics | Should |

Total: 40 Must, 10 Should.

## 4. Non-Functional Requirements
Targets proposed and approved as requirements, not measured outcomes. Record hardware, dataset, test conditions and versions when testing.

| ID | Quality | Acceptance target |
|---|---|---|
| NFR-01 | API response | p95 ≤ 1 s for general REST APIs |
| NFR-02 | Matching computation | p95 ≤ 2 s for 500 trips with route metrics ready |
| NFR-03 | Matching results E2E | p95 ≤ 10 s on defined test set when routing service responds normally |
| NFR-04 | Concurrent users | 20 concurrent users without data errors or load-related failures |
| NFR-05 | Dataset scale | Test 1,000 trips and 2,000 requests |
| NFR-06 | Password security | BCrypt hash; no plaintext |
| NFR-07 | Authentication | Protected APIs reject unauthenticated users |
| NFR-08 | RBAC | Reject access outside role permissions |
| NFR-09 | Input validation | Frontend and backend validation |
| NFR-10 | Database security | Parameterized queries or ORM binding |
| NFR-11 | Privacy | Restrict phone/address/shipment details by permissions |
| NFR-12 | Communication | HTTPS on internet deployment |
| NFR-13 | Transaction integrity | Booking acceptance and capacity changes commit or rollback together |
| NFR-14 | Concurrency | No overbooking during simultaneous acceptance |
| NFR-15 | Error handling | No stack trace/secrets exposed |
| NFR-16 | External failures | Routing failures must not corrupt booking data |
| NFR-17 | Auditability | Trace state history and event timestamps |
| NFR-18 | Responsive | Usable at 375, 768, 1440 px |
| NFR-19 | Compatibility | Chrome, Safari, Edge versions used in tests |
| NFR-20 | Usability | ≥80% testers complete defined core tasks |
| NFR-21 | Accessibility | Form labels, keyboard navigation, not color-only statuses |
| NFR-22 | Separation of concerns | Business logic outside controllers/UI |
| NFR-23 | Extensibility | Add strategy without changing MatchingEngine |
| NFR-24 | Code quality | Appropriate encapsulation, interfaces, SOLID |
| NFR-25 | Coverage | ≥80% line coverage for domain and matching logic |
| NFR-26 | Documentation | README, API docs, setup instructions, UML consistent with actual system |

## 5. User Stories
All stories use Actor–Goal–Benefit structure. FR references retained from Phase 1.

| ID | Actor | Story | FR |
|---|---|---|---|
| US-01 | Guest | สมัครตามประเภทผู้ใช้เพื่อใช้บริการตามบทบาท | FR-01 |
| US-02 | Member | เข้าสู่ระบบอย่างปลอดภัยเพื่อเข้าถึงข้อมูลและฟังก์ชันตนเอง | FR-02–03 |
| US-03 | Member | แก้ไข Profile เพื่อให้ข้อมูลติดต่อปัจจุบัน | FR-04 |
| US-04 | Carrier | ลงทะเบียนและจัดการรถเพื่อประกาศพื้นที่เหลือ | FR-05–08 |
| US-05 | Carrier | สร้างเที่ยวกลับเพื่อให้ผู้ส่งสินค้าค้นหารถได้ | FR-09–13 |
| US-06 | Carrier | ดูคำขอจองเพื่อพิจารณารับสินค้า | FR-31 |
| US-07 | Carrier | ยืนยัน/ปฏิเสธการจองเพื่อควบคุมงาน | FR-32–34 |
| US-08 | Carrier | ยกเลิกก่อนรับสินค้าเมื่อจำเป็นเพื่อให้ผู้ส่งหารถใหม่ | FR-35–36 |
| US-09 | Carrier | อัปเดตสถานะเพื่อแจ้งความคืบหน้า | FR-37–40 |
| US-10 | Carrier | ดูสถิติตนเองเพื่อประเมินประโยชน์จากรถเที่ยวกลับ | FR-41–46 |
| US-11 | Shipper | สร้างคำร้องเพื่อระบุสินค้าและเส้นทาง | FR-14–17 |
| US-12 | Shipper | ค้นหารถอัตโนมัติเพื่อไม่ต้องติดต่อทีละราย | FR-18–20 |
| US-13 | Shipper | เปลี่ยน strategy เพื่อให้คำแนะนำตรงความต้องการ | FR-21–22 |
| US-14 | Shipper | ดูเหตุผลและคะแนนเพื่อช่วยตัดสินใจก่อนจอง | FR-23–24 |
| US-15 | Shipper | เปรียบเทียบ route, distance, price เพื่อเลือกรถคุ้มค่า | FR-25–29 |
| US-16 | Shipper | ส่งคำขอจองเพื่อให้ Carrier พิจารณารับสินค้า | FR-30 |
| US-17 | Shipper | ยกเลิกก่อนรับสินค้าเพื่อเปลี่ยนแผน | FR-35–36 |
| US-18 | Shipper | ติดตามสถานะเพื่อทราบความคืบหน้า | FR-38–40 |
| US-19 | Shipper | ดูค่าใช้จ่ายที่อาจประหยัดเพื่อประเมินความคุ้มค่า | FR-41–46 |
| US-20 | Admin | ดูและจัดการผู้ใช้เพื่อควบคุมความเรียบร้อย | FR-47–48 |
| US-21 | Admin | ตรวจเที่ยวรถและ Booking เพื่อดูภาพรวม | FR-49 |
| US-22 | Admin | ดู Impact Analytics เพื่อประเมินการใช้งาน | FR-50 |

## 6. Page requirements (not wireframes)
| ID | Page | Actor | Priority |
|---|---|---|---|
| PG-01 | Landing Page | Everyone | Must |
| PG-02 | Login/Register | Guest | Must |
| PG-03 | User Profile | Members | Should |
| PG-04 | Carrier Dashboard | Carrier | Must |
| PG-05 | Vehicle Management | Carrier | Must |
| PG-06 | Create/Edit Backhaul Trip | Carrier | Must |
| PG-07 | My Backhaul Trips | Carrier | Must |
| PG-08 | Incoming Booking Requests | Carrier | Must |
| PG-09 | Shipper Dashboard | Shipper | Must |
| PG-10 | Create/Edit Shipment Request | Shipper | Must |
| PG-11 | Smart Matching Results | Shipper | Must |
| PG-12 | Route Comparison | Shipper | Must |
| PG-13 | My Bookings | Carrier/Shipper | Must |
| PG-14 | Shipment Tracking | Carrier/Shipper | Must |
| PG-15 | Impact Analytics | Members | Should* |
| PG-16 | Admin Dashboard | Admin | Should |
| PG-17 | User Management | Admin | Should |

* FR-41/46 completed shipments และสมมติฐานต้องแสดงใน dashboard พื้นฐานแม้ลดหน้ารายงานเต็ม.

## 7. Requirement decisions (approved with Phase 1)
| ID | Decision |
|---|---|
| RD-01 | หนึ่งบัญชีหนึ่ง Role |
| RD-02 | หนึ่งคำร้องมี Pending หรือ Active Booking ครั้งละหนึ่ง |
| RD-03 | Pending Booking ไม่หักความจุ |
| RD-04 | Accept แล้ว reject pending อื่นของเที่ยวเดียวกัน |
| RD-05 | Carrier กำหนด Base Price และ Detour Rate |
| RD-06 | Handling time รับและส่งอย่างละ 15 นาทีเป็นค่าเริ่มต้น |
| RD-07 | Balanced weights 45/35/20 |
| RD-08 | MATCHED เป็น derived search result ไม่ใช่ persisted state |
| RD-09 | Manual tracking |
| RD-10 | Admin ไม่ข้ามกฎ Booking |

## 8. Development priorities & scope reduction
Foundation FR-01–08 → core data FR-09–17 → matching FR-18–24 → routing FR-25–29 → booking/tracking FR-30–40 → analytics/admin FR-41–50. Test matching with explicit fixture route metrics before integrating routing. Scope reduction proposals if time insufficient: reduce advanced analytics, admin UI, profile, map complexity and animations; no removal of core matching, Strategy, booking validation or tracking. Any change to approved scope requires approval. Requirement Review, Scenario Walkthrough, Boundary Case Analysis are Phase 1 validation methods. 2 members split business rules vs user/quality requirements; 3 members split system, algorithm, validation; 4 members split system, algorithm, process, QA. No tests executed.

## 9. Open issues carried forward from Phase 2
See decision log in `05-OOAD-DESIGN.md`; DR-07–12 are approved clarifications recorded in 11-DECISIONS.md. Specifically AC-32 conflicts with candidate-specific max detour normalization when limits differ. Use the approved DR-07 resolution. Pending expiry, stale quote response, trip reopening, account suspend conditions and numeric precision follow approved DR/DD and milestone 4.0 contracts. Truck routing suitability, verified emission factors, failure after pickup and real-world performance remain unverified. Phase 3 is approved; Phase 4 is authorized sequentially from milestone 4.0.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).
