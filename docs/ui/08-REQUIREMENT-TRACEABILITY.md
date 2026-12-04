# Requirement traceability

สถานะปัจจุบัน PG-01 ผ่าน public browser checks. PG-02 FR-01–03 AC-01–06 มี UI, client และ mock verification บางส่วน. PG-03 FR-04 AC-11 มี UI และ versioned PATCH client แต่ยังไม่ verify. PG-15–17 เชื่อมต่อ Backend และผ่านการทดสอบ Chrome กับ demo ดู [Impact/Admin checkpoint](../../frontend/reports/phase6/impact-admin/REPORT.md). Phase 7/8 ยังไม่ยืนยัน

## หลักฐาน Carrier Milestone 6.3

| Page | FR / AC | ตรวจกับ Backend จริง |
|---|---|---|
| PG-04 | FR-10/31/41/46, AC-22/65 | Dashboard ใช้ pagination totals และ scoped impact |
| PG-05 | FR-05–08, AC-07/10/22 | เพิ่ม ดู แก้ และปิดใช้งานรถ รวมกรณี Backend ปฏิเสธเมื่อมีเที่ยวเปิด |
| PG-06/07 | FR-09–13, AC-12/20/22 | เลือกพิกัดใน Leaflet สร้าง ดู แก้ ยกเลิก และแสดงความจุ |
| PG-08 | FR-31–34, AC-46/47/53 | เปิดจากรายการจริง ตรวจพื้นที่โดยประมาณ กดรับและปฏิเสธคนละรายการ |

ยังไม่ได้ตรวจทุก AC ของแต่ละหน้า เช่น booking race และ expiry boundary ระดับระบบ. ดูข้อจำกัดในรายงาน milestone.

## หลักฐาน Shipper Milestone 6.4

| Page | FR / AC | ตรวจใน Chrome กับ Backend จริง |
|---|---|---|
| PG-09 | FR-15/38/41/46, AC-22/65 | เปิด Dashboard จากบัญชี Shipper ใช้ยอดรวมจาก API |
| PG-10 | FR-14–17, AC-16/18/23 | สร้าง แก้ ดู และยกเลิกคำร้อง ป้องกันสินค้าที่ไม่รองรับก่อนส่ง |
| PG-11 | FR-18–24, AC-32–38 | สลับสามกลยุทธ์ เทียบลำดับหน้าจอกับ API ตรวจ score explanation และ empty result |

ยังไม่ยืนยัน LIVE routing, partial, rate limit และ conflict ผ่าน browser ทุกกรณี. Exact route, quote submission และ tracking อยู่ใน 6.5.

## หลักฐาน Booking Milestone 6.5

| Page | FR / AC | Browser verification |
|---|---|---|
| PG-12 | FR-25–30, AC-39–44/49/54 | FIXTURE quote, redacted road geometry, clickable map, local countdown expiry, 409 on stale quote, refresh/reconfirm |
| PG-13 | FR-30–36, AC-44–47/49/53/54 | Create PENDING, Carrier accepts, permission-based contacts, no Carrier cancel in PENDING; cancel command wired but not exercised in browser |
| PG-14 | FR-37–40, AC-57–64 | Carrier pickup/start/deliver, real ordered history visible in both sessions, Shipper cannot act |

เส้น geometry แบบ LIVE, เงื่อนไข race/rollback ทั้งหมด และ full system acceptance ยังรอ Phase 7.

## หลักฐาน Milestone 6.7

PG-01–17 ตรวจ responsive ที่ 375/768/1440 px. FE-AC-14 / NFR-18,21 มีหลักฐาน Chrome เรื่องการข้ามเมนู โฟกัส ข้อผิดพลาดฟอร์ม และการเปิดแผนที่ด้วยคีย์บอร์ด. FE-AC-07/15 มีหลักฐาน empty จาก demo, fallback/partial แบบจำลอง และการปกปิดข้อมูลก่อนยืนยันจาก demo. ดู [รายงานและข้อจำกัด](../../frontend/reports/phase6/responsive-accessibility/REPORT.md).

## หลักฐาน Milestone 6.8

ตรวจ PG-01–17 ใน Chrome และตรวจ inventory OpenAPI 42 operations. PG-13 / FE-AC-10 / AC-50–51: ตรวจยกเลิก PENDING ผ่าน UI แล้วคำร้องกลับ OPEN. กรณีคืนความจุเมื่อยกเลิกหลังรับงานยังรอหลักฐาน browser. ดู [รายงานส่งมอบ](../../frontend/reports/phase6/completion/REPORT.md).
