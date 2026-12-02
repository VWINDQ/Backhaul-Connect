# Milestone 6.5 — Route review, bookings and tracking

PG-12 ใช้ fresh route quote, countdown และยืนยันราคาใหม่ก่อน retry พร้อมแผนที่ที่แสดงเฉพาะข้อมูลพิกัด/geometry ที่ได้รับอนุญาต. PG-13 รองรับรายการ/ตัวกรอง/รายละเอียดและคำสั่งตาม allowedActions. PG-14 ใช้ server history และรองรับคำสั่ง Pickup, Start delivery, Deliver เฉพาะ Carrier. มุมมองติดตามอ่าน booking snapshot แยกจาก cache รายละเอียดเมื่อเปลี่ยนหน้า.

## หลักฐาน 2026-12-02
- Lint, typecheck, Vitest 7/7, build ผ่าน. Playwright Chrome 9/9 โดยเปิด BACKHAUL_REAL_DEMO=1 และ workers=1 บน Spring Boot/MySQL demo.
- แยก session และบัญชีทดสอบ Shipper เพื่อไม่แชร์เพดาน matching. พบ 429 ใน regression ก่อนแก้และตรวจว่า UI แสดงคำเตือนภาษาไทยโดยไม่แสดงผล cache ที่ล้าสมัย. พบ stale contacts ขณะนำทางก่อนปรับ query key และ rerun ผ่าน.
- Test ยืนยันก่อนจองมีเฉพาะสองหมุดของคำร้อง. จำลองเฉพาะนาฬิกา browser เพื่อยืนยันปุ่มหมดอายุ. แก้ราคาเที่ยวรถผ่าน API จริงแล้วได้ 409 เมื่อใช้ quote เก่า หลังขอราคาใหม่และยืนยันจองได้จริง.
- Carrier รับงาน แล้วอัปเดต PICKED_UP, IN_TRANSIT, DELIVERED. ทั้งสอง role อ่านประวัติจาก API ตรงกัน. ผู้ส่งแก้สถานะไม่ได้. ตรวจข้อมูลติดต่อซ่อนก่อนยืนยันและหลังส่งมอบ.
- ตรวจภาพ desktop และ 375px. FIXTURE ใช้ระยะ/ETA จริงจาก service ตามชุดทดสอบ แต่ไม่มี road geometry. ยังไม่ได้ทดสอบ LIVE lines และคำสั่ง cancel จาก UI ใน milestone นี้. แหล่งภาพแผนที่คือ OpenStreetMap พร้อม attribution.

[Route comparison Chrome](route-comparison.png) · [Tracking mobile Chrome](tracking-mobile.png)
