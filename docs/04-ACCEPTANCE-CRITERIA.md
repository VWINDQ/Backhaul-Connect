# Backhaul Connect — Acceptance Criteria & Traceability

> Owner-approved MVP exception2026-12-05: only NFR-20 human usability is WAIVED for MVP, not PASS. Original rows/targets below remain for historical traceability. NFR-18/19/21, functional/security/browser tests and all other criteria remain unchanged. See [waiver decision](11-DECISIONS.md) and [MVP scope overlay](../experiments/design/MVP-WAIVER.md).


**Phase 1 | Approved | Version 1.0 | 76 Acceptance Criteria**

Given–When–Then criteria จาก Phase 1 ที่ได้รับอนุมัติ. เป็น expected behaviors สำหรับทดสอบในอนาคต ไม่ใช่ผลการทดสอบที่ผ่านแล้ว. ใช้คู่กับ FR/NFR/US ใน `02-REQUIREMENTS.md` และ BR ใน `03-BUSINESS-RULES.md`. ตัวเลขทั้งหมดใน fixtures เป็นข้อมูลสมมติ.

## 1. User & Vehicle Management
| ID | Given | When | Then |
|---|---|---|---|
| AC-01 | ไม่มี Email นี้ในระบบ | สมัครด้วยข้อมูลถูกต้อง | สร้างบัญชีสำเร็จ |
| AC-02 | Email ถูกใช้งานแล้ว | สมัครด้วย Email เดิม | ปฏิเสธการสมัคร |
| AC-03 | บัญชีใช้งานได้ | Login ถูกต้อง | เข้าสู่ระบบตาม Role |
| AC-04 | Password ไม่ถูกต้อง | Login | ปฏิเสธการเข้าสู่ระบบ |
| AC-05 | ผู้ใช้ Login แล้ว | Logout | ยุติสิทธิ์ Session/Token ตามกลไกที่เลือก |
| AC-06 | Role Shipper | เรียก API สร้างเที่ยวรถ | HTTP 403 |
| AC-07 | Carrier | เพิ่มรถด้วยข้อมูลถูกต้อง | บันทึก Vehicle สำเร็จ |
| AC-08 | Maximum Weight = -500 kg | เพิ่มหรือแก้ไขรถ | ปฏิเสธข้อมูล |
| AC-09 | Carrier A เป็นเจ้าของรถ | Carrier B แก้ไข | ปฏิเสธ |
| AC-10 | รถมีเที่ยวหรือ Booking ที่กำลังใช้งาน | ปิดใช้งานรถ | ปฏิเสธและแจ้งเหตุผล |
| AC-11 | ผู้ใช้มี Profile ตนเอง | แก้ข้อมูลถูกต้อง | บันทึกและแสดงข้อมูลใหม่ |

## 2. Backhaul Trip & Shipment Request
| ID | Given | When | Then |
|---|---|---|---|
| AC-12 | รถพร้อมใช้งานและข้อมูลถูกต้อง | สร้าง Trip | สร้างสถานะ OPEN |
| AC-13 | รถรองรับ 1000 kg | ประกาศ Available Weight 1200 kg | ปฏิเสธ |
| AC-14 | Departure ในอดีต | สร้าง Trip | ปฏิเสธ |
| AC-15 | รถมีเที่ยวที่ใช้งานอยู่ | สร้างเที่ยวเวลาทับซ้อน | ปฏิเสธ |
| AC-16 | Shipper มีข้อมูลสินค้าถูกต้อง | สร้าง Request | สร้างสถานะ OPEN |
| AC-17 | น้ำหนักหรือปริมาตร = 0 | สร้าง Request | ปฏิเสธ |
| AC-18 | สินค้านอก MVP | สร้าง Request | แจ้งไม่รองรับสินค้า |
| AC-19 | Request มี Active Booking | แก้น้ำหนักหรือปลายทาง | ปฏิเสธ |
| AC-20 | Trip OPEN ไม่มี Booking ค้าง | เจ้าของแก้หรือยกเลิก | บันทึกสำเร็จ |
| AC-21 | Trip/Request หมดเวลารับงานและไม่มี Active Booking | ค้นหาหรือเรียกดู | EXPIRED และไม่ถูกนำมาจับคู่ |
| AC-22 | ผู้ใช้มีหลายรายการ | เปิดจัดการรถ/เที่ยว/คำร้อง | แสดงเฉพาะรายการที่มีสิทธิ์ |
| AC-23 | Request OPEN ไม่มี Booking ค้าง | เจ้าของแก้หรือยกเลิก | บันทึกสำเร็จ |

## 3. Smart Matching Engine
| ID | Given | When | Then |
|---|---|---|---|
| AC-24 | Cargo 300 kg, remaining 600 kg | Matching | ผ่าน Weight Constraint |
| AC-25 | Cargo 700 kg, remaining 600 kg | Matching | ตัดรถออก |
| AC-26 | Cargo 3 m³, remaining 2 m³ | Matching | ตัดรถออก |
| AC-27 | รถไม่รองรับประเภทสินค้า | Matching | ตัดรถออก |
| AC-28 | รับส่งไม่ทันเวลา | Matching | ตัดรถออก |
| AC-29 | Detour 60 km, max 50 km | Matching | ตัดรถออก |
| AC-30 | Cost 3000 THB, budget 2500 THB | Matching | ตัดรถออก |
| AC-31 | ผ่านทุก Hard Constraint | Matching | Score 0–100 |
| AC-32 | รถหลายคันผ่านเงื่อนไข | Distance Strategy | รถที่ detour น้อยที่สุดอยู่ลำดับแรก |
| AC-33 | รถหลายคันผ่านเงื่อนไข | Cost Strategy | รถราคาต่ำที่สุดอยู่ลำดับแรก |
| AC-34 | Balanced Strategy | คำนวณ Score | คะแนนตรงสูตรที่กำหนด |
| AC-35 | รถสองคันคะแนนเท่ากัน | จัดอันดับ | Tie-breaker detour แล้ว Trip ID |
| AC-36 | ไม่มีรถผ่าน constraint | Matching | No Matching Results ไม่เกิด Error |
| AC-37 | มี Matching Results | เปิดรายละเอียด | แสดง score breakdown และข้อมูลประกอบ |
| AC-38 | รถไม่ผ่าน constraint | เปลี่ยน strategy | รถยังถูกตัดออก |

AC-32 conflict: สูตร Phase 1 ใช้ shared max detour ซึ่งอาจต่างกันระหว่าง candidates. DR-07 จาก Phase 2 เป็น approved resolution ตาม 11-DECISIONS.md. ห้ามเปลี่ยน expected outcome ของ AC-32 โดยไม่แจ้ง.

## 4. Route Comparison
| ID | Given | When | Then |
|---|---|---|---|
| AC-39 | Original/New route ครบ | เปิด Route Comparison | แสดงทั้งสองเส้นทาง |
| AC-40 | Original 700 km, New 720 km | คำนวณ detour | 20 km |
| AC-41 | Base 1700 THB, detour 5 km, rate 20 THB/km | คำนวณราคา | 1800 THB |
| AC-42 | Routing Service ไม่ตอบสนอง | Matching | แจ้งข้อมูลเส้นทางไม่พร้อม ไม่สร้างระยะทางเอง |
| AC-43 | Route duration/time window ถูกต้อง | เปิดรายละเอียด | แสดงระยะทาง เวลา ราคา พร้อมคำอธิบาย |

## 5. Booking & Concurrency
| ID | Given | When | Then |
|---|---|---|---|
| AC-44 | Shipper เป็นเจ้าของคำร้องและรถผ่าน constraints | Submit | สร้าง PENDING |
| AC-45 | Booking PENDING | ตรวจความจุ | ความจุไม่ถูกหัก |
| AC-46 | รถเหลือ 600 kg / 2.4 m³ | Accept สินค้า 300 kg / 1.2 m³ | เหลือ 300 kg / 1.2 m³ |
| AC-47 | Pending Booking | Carrier reject | REJECTED |
| AC-48 | คำขอจองสองรายการสำหรับรถคันเดียวกัน | Accept พร้อมกัน | สำเร็จเพียงหนึ่ง |
| AC-49 | รถถูกจองหลัง Matching | Submit คำขอเดิม | ปฏิเสธหรือแจ้ง rematch |
| AC-50 | ACCEPTED ยังไม่ pickup | Cancel | คืนความจุและ CANCELLED |
| AC-51 | CANCELLED แล้ว | Cancel ซ้ำ | ไม่เพิ่มความจุซ้ำ |
| AC-52 | อัปเดตล้มเหลวระหว่าง Accept | Transaction ไม่สำเร็จ | Rollback ทั้งหมด |
| AC-53 | Carrier มี Pending ของเที่ยวตน | เปิดรายการ | แสดงข้อมูลที่จำเป็นต่อการตัดสินใจ |
| AC-54 | ราคา/ข้อมูลสำคัญเปลี่ยนหลัง Submit | Carrier accept | ไม่ยืนยันด้วยข้อมูลใหม่โดยพลการ |
| AC-55 | Request มี Pending/Active Booking | Submit ใหม่ | ปฏิเสธการสร้าง Booking ซ้ำ |
| AC-56 | Booking หนึ่งได้รับการยืนยัน | มี Pending อื่นในเที่ยวเดียวกัน | Reject รายการที่เหลือและปรับ Request ตามกฎ |

## 6. Shipment Tracking
| ID | Given | When | Then |
|---|---|---|---|
| AC-57 | ACCEPTED | Carrier confirm pickup | PICKED_UP |
| AC-58 | PICKED_UP | Start delivery | IN_TRANSIT |
| AC-59 | IN_TRANSIT | Confirm delivery | DELIVERED |
| AC-60 | PENDING | เปลี่ยนเป็น DELIVERED | ปฏิเสธ |
| AC-61 | IN_TRANSIT | Shipper cancel | ปฏิเสธ |
| AC-62 | เปลี่ยนสถานะสำเร็จ | ดูประวัติ | มีเวลา ผู้ดำเนินการ และสถานะที่เปลี่ยน |
| AC-63 | Shipper เป็นเจ้าของ Booking | เปิด tracking | แสดงสถานะล่าสุดและประวัติ |
| AC-64 | DELIVERED | แก้สถานะย้อนหลัง | ปฏิเสธ |

## 7. Impact Dashboard & Administration
| ID | Given | When | Then |
|---|---|---|---|
| AC-65 | 10 Bookings, 6 DELIVERED | เปิด dashboard | Completed Shipments = 6 |
| AC-66 | Baseline 3500 THB, Backhaul 1800 THB | คำนวณ savings | 1700 THB |
| AC-67 | ไม่มี Baseline หรือ Emission Factor | คำนวณ CO₂ | แจ้งข้อมูลไม่พอ ไม่แสดง 0 โดยพลการ |
| AC-68 | Baseline emissions น้อยกว่า Backhaul | คำนวณ CO₂ avoided | แสดงค่าติดลบได้ |
| AC-69 | ผู้ใช้ไม่ใช่ Admin | เรียก Admin API | ปฏิเสธสิทธิ์ |
| AC-70 | บัญชีถูกระงับ | Login | ปฏิเสธ |
| AC-71 | บัญชีมีงานขนส่งไม่เสร็จ | Admin suspend | แจ้งให้จัดการงานค้างก่อน |
| AC-72 | Admin login | เปิดหน้าจัดการ | ดูผู้ใช้ Trip Request Booking Impact Analytics ได้ |
| AC-73 | คำร้องจบการประเมิน 30 รายการ จัดสรรรถสำเร็จ 24 | คำนวณ success rate | 80% |
| AC-74 | ความจุสูงสุด 1000 kg น้ำหนักรวมที่ทราบ 700 kg | คำนวณ utilization | 70% |
| AC-75 | Dashboard แสดง estimate | เปิดรายละเอียด | มี Baseline, assumptions, units, time period |
| AC-76 | บัญชี suspended และ Admin มีสิทธิ์ | Reactivate | Login ได้ตามปกติ |

## 8. Requirement Traceability Matrix (Phase 1 module-level)
| Module | FR | US | BR | AC |
|---|---|---|---|---|
| User Management | FR-01–04 | US-01–03 | BR-01–03 | AC-01–06, 11 |
| Vehicle | FR-05–08 | US-04 | BR-03–08 | AC-07–10, 22 |
| Backhaul Trip | FR-09–13 | US-05 | BR-05–10, 15 | AC-12–15, 20–22 |
| Shipment Request | FR-14–17 | US-11 | BR-11–16 | AC-16–19, 21–23 |
| Matching Engine | FR-18–24 | US-12–14 | BR-17–29 | AC-24–38 |
| Route Comparison | FR-25–29 | US-15 | BR-20–22 | AC-39–43 |
| Booking | FR-30–36 | US-06–08, 16–17 | BR-30–42 | AC-44–56 |
| Tracking | FR-37–40 | US-09, 18 | BR-43–48 | AC-57–64 |
| Impact | FR-41–46 | US-10, 19 | BR-49–52 | AC-65–68, 73–75 |
| Admin | FR-47–50 | US-20–22 | BR-53–54 | AC-69–72, 76 |

Phase 2 Use Case/Diagram traceability อยู่ใน `05-OOAD-DESIGN.md`. ตารางนี้เป็น module-level ไม่ได้อ้างว่ามี one-to-one coverage ครบทุก branch.

## 9. NFR Verification Plan
| NFR | Verification |
|---|---|
| NFR-01–05 | API load test, route-ready algorithm benchmark, concurrent user test, dataset scale |
| NFR-06–12 | Authentication, authorization, validation, password storage, privacy and HTTPS verification |
| NFR-13–17 | Integration, concurrent acceptance, transaction rollback, routing failure simulation, audit history |
| NFR-18–21 | Responsive/browser/keyboard testing and usability study |
| NFR-22–24 | Architecture review, code review, add new Strategy without changing engine |
| NFR-25 | Domain/matching line coverage (e.g. JaCoCo) |
| NFR-26 | Documentation review and setup from README |

## 10. Planned testing & approval gate
- Unit tests: constraints, normalization, all strategies, price, time, capacity, valid/invalid lifecycle transitions.
- Integration tests: registration/login/role/ownership, repository persistence, simultaneous accepts, rollback and repeated cancellation, status history, routing error.
- End-to-end tests: Carrier creates trip → Shipper creates request → matching → route comparison → booking → accept → tracking → impact; include negative journeys and responsive views.
- Proposed additional boundary cases from Phase 2 review (not additional approved AC IDs): exact weight/volume/budget/detour limits; equal score tie; different per-trip max detour; expiry vs accept; pickup vs cancel; price/revision change; duplicate submit; routing unavailable for all candidates.
- Phase 8 evaluation must compare First Feasible, Distance, Cost and Balanced with the same dataset and constraints, and distinguish synthetic vs real-user results. Do not claim results before running tests.

Phase 0–3, DR-07–12 and DD-01–09 are approved. Phase 4 is authorized from milestone 4.0; UML validation is recorded separately. Phase 5 remains gated. Test cases/IDs, executable tests, test commands and actual results are future deliverables; no test has been run for this package.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).
