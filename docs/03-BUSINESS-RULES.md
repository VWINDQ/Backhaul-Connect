# Backhaul Connect — Business Rules

**Phase 1 | Approved | Version 1.0 | 54 Business Rules**

เอกสารนี้แยกกฎจาก Phase 1 ที่ได้รับอนุมัติ เพื่อให้ Codex ตรวจสอบ business logic และ domain invariants. ใช้ร่วมกับ `02-REQUIREMENTS.md` และ `04-ACCEPTANCE-CRITERIA.md`. Phase 2 DR-07–12 อนุมัติแล้วตาม 11-DECISIONS.md. กฎต้อง enforce ที่ backend แม้ผู้ใช้เรียก API โดยตรง.

## 1. User & Vehicle Rules
| ID | Rule |
|---|---|
| BR-01 | Email ต้องไม่ซ้ำกัน |
| BR-02 | ผู้ใช้ทั่วไปเลือก Role ได้เฉพาะ Carrier หรือ Shipper |
| BR-03 | เฉพาะ Carrier เจ้าของรถจัดการรถและเที่ยวรถนั้นได้ |
| BR-04 | Maximum Weight และ Maximum Volume ต้องมากกว่า 0 |
| BR-05 | ความจุที่ประกาศรับเพิ่มต้องไม่เกินความจุสูงสุดและพื้นที่ที่ใช้ได้จริง |
| BR-06 | รถที่ปิดใช้งานสร้างเที่ยวรถใหม่ไม่ได้ |
| BR-07 | รถเดียวกันห้ามมีเที่ยวที่ใช้งานอยู่และช่วงเวลาเดินทางทับซ้อนกัน |
| BR-08 | รถหรือเที่ยวรถที่มี Booking ค้างอยู่ห้ามแก้ข้อมูลสำคัญหรือปิดใช้งานโดยข้ามการจัดการ Booking |

## 2. Trip & Shipment Rules
| ID | Rule |
|---|---|
| BR-09 | เวลาออกเดินทางต้องอยู่ในอนาคตเมื่อสร้างประกาศ |
| BR-10 | Latest arrival ต้องมากกว่า departure |
| BR-11 | น้ำหนัก ปริมาตร และงบประมาณของ Shipment Request ต้องมากกว่า 0 |
| BR-12 | Earliest Pickup ≤ Latest Pickup < Delivery Deadline |
| BR-13 | จุดรับและจุดส่งสินค้าต้องแตกต่างกัน |
| BR-14 | รับเฉพาะประเภทสินค้าที่ MVP รองรับ |
| BR-15 | เที่ยวไม่ OPEN หรือออกเดินทางแล้วต้องไม่อยู่ใน Matching Results |
| BR-16 | คำร้องที่มี Pending หรือ Confirmed Booking ห้ามแก้ข้อมูลสำคัญจนกว่าจะจัดการ Booking เรียบร้อย |

## 3. Matching Rules
| ID | Rule |
|---|---|
| BR-17 | Cargo Weight ≤ Remaining Weight |
| BR-18 | Cargo Volume ≤ Remaining Volume |
| BR-19 | ประเภทสินค้าอยู่ในประเภทที่รถรองรับ |
| BR-20 | เวลารับส่งสอดคล้องกับช่วงเวลาของเที่ยวรถ |
| BR-21 | Detour ไม่เกินค่าทั้ง Carrier และ Shipper ยอมรับ |
| BR-22 | Estimated Transportation Cost ≤ budget |
| BR-23 | ผ่านทุก Hard Constraint ก่อนคำนวณคะแนน |
| BR-24 | Matching Score อยู่ในช่วง 0–100 |
| BR-25 | Balanced default weights 0.45, 0.35, 0.20 |
| BR-26 | ทุก weight ไม่ติดลบและผลรวมเท่ากับ 1 |
| BR-27 | เรียงคะแนนจากมากไปน้อย |
| BR-28 | คะแนนเท่ากันให้เรียง detour น้อยกว่า แล้วตาม Trip ID เพื่อ reproducibility |
| BR-29 | เปลี่ยน Strategy แล้วรถที่ไม่ผ่าน Hard Constraints ต้องไม่กลับเข้าผลลัพธ์ |

## 4. Booking Rules
| ID | Rule |
|---|---|
| BR-30 | Shipper ต้องเป็นเจ้าของ Shipment Request ที่ใช้ส่งคำขอจอง |
| BR-31 | หนึ่ง Shipment Request มี Pending หรือ Active Booking ได้เพียงหนึ่งรายการ |
| BR-32 | หนึ่ง Backhaul Trip รับ Pending Booking จากหลาย Shipper ได้ |
| BR-33 | Pending Booking ยังไม่หักความจุ |
| BR-34 | หนึ่ง Trip มี Active Confirmed Booking สูงสุดหนึ่ง |
| BR-35 | Accept ต้องตรวจข้อจำกัดทั้งหมดซ้ำรวมราคาและเวลา |
| BR-36 | Accept สำเร็จหัก Remaining Weight/Volume และเปลี่ยน Trip เป็น RESERVED |
| BR-37 | Accept ดำเนินการแบบ Atomic Transaction |
| BR-38 | เมื่อ Accept หนึ่งรายการ Pending อื่นของ Trip เดียวกันถูก reject เพราะรถถูกจองแล้ว |
| BR-39 | ยกเลิก Accepted ได้ก่อน Picked Up เท่านั้น |
| BR-40 | ยกเลิก Accepted ก่อนรับสินค้าต้องคืนความจุเพียงครั้งเดียว |
| BR-41 | Trip กลับ OPEN ได้เฉพาะยังไม่ออกเดินทางและพร้อมรับงาน |
| BR-42 | คำร้องจาก Booking ที่ถูก reject/cancel ค้นหารถใหม่ได้หากยังไม่หมดเวลารับสินค้า |

## 5. Shipment Tracking Rules
| ID | Rule |
|---|---|
| BR-43 | เฉพาะ Carrier เจ้าของเที่ยวรถอัปเดตสถานะขนส่งได้ |
| BR-44 | เปลี่ยนสถานะตามลำดับที่อนุญาต |
| BR-45 | ไม่สามารถยกเลิกตามขั้นตอนปกติหลังรับสินค้าแล้ว |
| BR-46 | DELIVERED, REJECTED, CANCELLED เป็น Terminal Status |
| BR-47 | ทุกการเปลี่ยนสถานะบันทึก Timestamp และผู้ดำเนินการ |
| BR-48 | ส่งสินค้าเสร็จต้องปิด Booking และเปลี่ยน Trip เป็น COMPLETED |

Failure/recovery หลัง pickup (รถเสีย, ส่งไม่ได้, no-show) ยังไม่รองรับ workflow เต็มรูปแบบ. ห้ามข้ามไป CANCELLED โดยพลการ.

## 6. Impact & Administration Rules
| ID | Rule |
|---|---|
| BR-49 | นับขนส่งสำเร็จเฉพาะ Booking DELIVERED |
| BR-50 | Estimated Cost Savings ต้องมีต้นทุนอ้างอิงพร้อมที่มาหรือสมมติฐาน |
| BR-51 | Estimated CO₂ ต้องใช้ Emission Factors และ Baseline ที่ระบุชัดเจน |
| BR-52 | ห้ามแสดงค่าประมาณการเป็นผลประหยัดที่พิสูจน์แล้ว |
| BR-53 | Admin ห้ามยืนยัน Booking แทน Carrier หรือแก้ผลทดลองโดยพลการ |
| BR-54 | ระงับบัญชีแล้วต้องไม่ทิ้ง Booking ที่กำลังดำเนินงานโดยไม่มีผู้รับผิดชอบ |

Phase 1 เสนอปฏิเสธการระงับบัญชีที่ยังมี Pending/Active Booking และเที่ยว OPEN จนจัดการแล้ว. DR-11 เสนอชี้แจงว่าเงื่อนไขใดเงื่อนไขหนึ่ง (OR) ก็ต้อง block; อนุมัติแล้วตาม DR-11. ห้ามตีความความกำกวมเป็นสิทธิ์ข้าม BR-54.

## 7. Matching specification (Phase 1 baseline)
Inputs: Shipment Request, available trips, vehicle information, selected strategy, route metrics. Process: กรอง basic constraints → ขอ route metrics → ตรวจ time/detour/cost → normalize → score → rank. Output: ranked results, score breakdown, route comparison, estimated cost. Matching ไม่เปลี่ยนความจุหรือสร้าง Booking.

### 7.1 Route and price
- Original route: Origin → Destination.
- New route: Origin → Pickup → Drop-off → Destination.
- Do = original distance; Dn = new distance; Da = max(0, Dn − Do). ใช้ routing profile/เงื่อนไขเดียวกัน.
- Dmax = min(Carrier maximum detour, Shipper maximum detour). ทั้งสองค่าเป็นบวกใน Phase 1.
- Cestimated = Cbase + Da × Rkm (Carrier กำหนด base price และ detour rate).
- หากราคาเปลี่ยนหลัง submit ห้าม accept ราคาใหม่โดยอัตโนมัติ; ให้ Shipper rematch และยืนยันใหม่.
- Routing ไม่พร้อมต้องแสดง error/unavailable ไม่สร้างระยะทางขึ้นเอง (AC-42). Fixture/mock สำหรับ Demo ต้องระบุให้ชัด.

### 7.2 Time compatibility
คำนวณ ETA ที่ pickup, drop-off และปลายทางเดิม โดยอนุญาตให้รอถึง Earliest Pickup ได้ถ้ายังทันเงื่อนไข; handling time default 15 นาทีที่ pickup และ 15 นาทีที่ drop-off (RD-06). Pickup อยู่ในช่วง Earliest–Latest Pickup; delivery ไม่เกิน deadline; original destination ไม่เกิน latest arrival. ตัวอย่างสมมติ trip 08:00–22:00, pickup window 08:00–11:00, actual plan pickup 09:00/delivery 19:00, delivery deadline 21:00; ยังต้องตรวจปลายทางเดิม.

### 7.3 Score
- Sd = 1 − Da/Dmax
- Sc = 1 − Cestimated/Cbudget
- Su = 0.5 × (Wcargo/Wremaining + Vcargo/Vremaining)
- Score = 100 × (wd × Sd + wc × Sc + wu × Su)

ตัวหารทุกตัวต้องมากกว่า 0. ประเมิน score เฉพาะรถที่ผ่าน constraint; Su เป็นการใช้สัดส่วนความจุที่เหลือ ไม่ใช่ utilization ทั้งคัน. Score ไม่ใช่ probability.

| Strategy | wd | wc | wu |
|---|---:|---:|---:|
| Distance | 1 | 0 | 0 |
| Cost | 0 | 1 | 0 |
| Balanced (default) | 0.45 | 0.35 | 0.20 |

**Historical conflict resolved by approved DR-07:** Dmax ใน Sd ตาม Phase 1 อาจต่างกันระหว่างรถ จึงอาจทำให้ Distance Strategy ไม่เรียง detour จริงตาม AC-32 เช่น A detour 5/max 10 → 0.5, B detour 10/max 50 → 0.8. Phase 2 DR-07 เสนอใช้ Shipper maximum detour เป็นตัวหารร่วมสำหรับ Distance-only, ใช้ shared max สำหรับ hard filter และ Balanced เหมือนเดิม. ใช้ approved DR-07 และคง BR/AC identifiers กับ expected outcomes เดิม.

### 7.4 Matching fixture (synthetic)
Request: 300 kg, 1.2 m³, budget 2500 THB, shared max 50 km. สมมติทุกคันผ่านเวลาและประเภทสินค้า.
| Truck | Remaining kg | Remaining m³ | Detour km | Cost THB |
|---|---:|---:|---:|---:|
| A | 600 | 2.4 | 5 | 1800 |
| B | 375 | 1.5 | 20 | 1200 |
| C | 200 | 1.8 | 8 | 950 |
| D | 900 | 4 | 40 | 1500 |

Expected rankings: Distance A,B,D; Cost B,D,A; Balanced B,A,D. C rejected every time due to weight. Example price 1700 + 5×20 = 1800 THB. These are expected fixture results, not executed tests.

## 8. Lifecycle requirements
### TripStatus
OPEN (รับคำขอ), RESERVED (confirmed booking), IN_PROGRESS (ดำเนินการ), COMPLETED (เสร็จ), CANCELLED (ยกเลิก), EXPIRED (หมดเวลารับคำขอ).

### RequestStatus
OPEN, PENDING_BOOKING, BOOKED, IN_TRANSIT, COMPLETED, CANCELLED, EXPIRED. MATCHED เป็น derived/transient result (RD-08), ไม่ใช่ persisted status.

### BookingStatus & allowed transitions
| From | Action | To | Actor |
|---|---|---|---|
| None | Create booking | PENDING | Shipper |
| PENDING | Accept | ACCEPTED | Carrier |
| PENDING | Reject | REJECTED | Carrier |
| PENDING | Trip reserved/expired | REJECTED | System |
| PENDING | Cancel | CANCELLED | Shipper |
| ACCEPTED | Confirm pickup | PICKED_UP | Carrier |
| ACCEPTED | Cancel before pickup | CANCELLED | Carrier/Shipper |
| PICKED_UP | Start delivery | IN_TRANSIT | Carrier |
| IN_TRANSIT | Confirm delivery | DELIVERED | Carrier |
| DELIVERED | None | Terminal | None |
| REJECTED | None | Terminal | None |
| CANCELLED | None | Terminal | None |

### Cross-entity consistency
| Event | Booking | Trip | Request |
|---|---|---|---|
| Create request | None | — | OPEN |
| Submit | PENDING | OPEN | PENDING_BOOKING |
| Accept | ACCEPTED | RESERVED | BOOKED |
| Pickup | PICKED_UP | IN_PROGRESS | IN_TRANSIT |
| Start delivery | IN_TRANSIT | IN_PROGRESS | IN_TRANSIT |
| Delivered | DELIVERED | COMPLETED | COMPLETED |
| Reject | REJECTED | Unchanged | OPEN or EXPIRED |
| Cancel before pickup | CANCELLED | OPEN or EXPIRED (subject to BR-41) | OPEN or EXPIRED |

สอดคล้องทุก entity ใน transaction เดียวกันเมื่อจำเป็น. Pending ไม่หักความจุ; accept หักครั้งเดียว; cancel accepted คืนครั้งเดียว. Rejected/terminal ห้ามแก้สถานะย้อนกลับ. การยกเลิก Pending ไม่คืนความจุที่ไม่เคยถูกจอง. หลัง DELIVERED ห้ามนำเที่ยวเดิมมารับงานอีกแม้มี capacity เหลือ.

## 9. Impact measurement definitions
| Metric | Definition |
|---|---|
| Successful Match | คำร้องที่มี confirmed booking และไม่ถูกยกเลิกภายในช่วงประเมิน |
| Completed Shipment | Booking DELIVERED |
| Matching Success Rate | คำร้องจัดสรรรถสำเร็จ / คำร้องทั้งหมดในชุดประเมินที่สิ้นสุด × 100% |
| Capacity Utilization | น้ำหนัก/ปริมาตรที่บรรทุกจริงหรือที่วางแผนไว้ ÷ ความจุสูงสุด × 100%; ระบุประเภท |
| Estimated Cost Savings | Reference cost − Backhaul cost |
| Estimated CO₂ Avoided | Baseline emissions − Backhaul emissions |
| Benefited Shippers | จำนวน Shipper ไม่ซ้ำที่มี delivered booking |

หากไม่ทราบสินค้าที่มีอยู่เดิม ให้รายงานเฉพาะสัดส่วนความจุที่ประกาศว่างซึ่งถูกนำมาใช้. CO₂ แบบจำลอง: Ebaseline = Doriginal × Foriginal + Dseparate × Fseparate; Ebackhaul = (Doriginal + Dadditional) × Floaded; Eavoided = Ebaseline − Ebackhaul. Factors หน่วย kg CO₂/km, ต้องมีแหล่งข้อมูลและสมมติฐาน; separate distance ต้องเป็นระยะที่หลีกเลี่ยงได้จริงรวมส่วนที่เกี่ยวข้อง. ค่าเฉลี่ยคงที่เป็นข้อสมมติของแบบจำลอง ไม่ใช่การวัดจริง. ผลต่างติดลบได้; ข้อมูลไม่พอแสดง N/A ไม่ใช่ 0. ยังต้องตกลงนิยาม cohort/time window และแหล่ง factor ที่ตรวจสอบได้ก่อน implementation.

## 10. Phase 2 decision register — APPROVED
| ID | Proposal |
|---|---|
| DR-07 | Distance-only denominator ใช้ Shipper maximum detour ร่วมกัน; Balanced ไม่เปลี่ยน |
| DR-08 | Pending request หมด pickup window → system rejects pending booking; request EXPIRED |
| DR-09 | Changed quote → reject STALE_QUOTE, rematch; transient routing failure retry ถ้ายังไม่หมดอายุ |
| DR-10 | Trip ที่ cancel accepted แล้วไม่พร้อม reopen ให้ CANCELLED (ก่อน departure) หรือ EXPIRED (หลัง departure); cancel pending ไม่แก้ Trip |
| DR-11 | Block suspend หากมี pending/active booking OR open trip; suspended shipper requests ไม่ match จน reactivate |
| DR-12 | VehicleType enum แทน subclass ที่ไม่มีพฤติกรรมต่างกัน; BigDecimal สำหรับเงิน/decimal quantities และ precision contract ต้องตกลง |

DR-01–06 เป็นคำอธิบายกฎเดิม; DR-07–12 อนุมัติแล้วตาม 11-DECISIONS.md. คง baseline IDs และใช้ 12-PHASE4-CONTRACTS.md สำหรับ precision/time/quote/privacy contracts.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).
