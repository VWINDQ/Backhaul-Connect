# Milestone 6.6 — Impact and Admin

- PG-15: ผู้ขนส่งและผู้ส่งสินค้าเปิด Impact ของตนจาก Dashboard ส่วน Admin เปิด System Impact จากเมนูหรือหน้า Operations. เลือกช่วงเวลาตามเวลาไทยและส่ง ISO timestamp ให้ Backend. Backend ตรวจช่วงเวลาเทียบกับนาฬิกาเซิร์ฟเวอร์. UI แสดง N/A แยกจาก 0 คงค่าติดลบ และแยกตัวชี้วัดและรายละเอียดที่มาตามกลุ่ม LIVE/FIXTURE.
- PG-16: Admin ตรวจรายการเที่ยวรถ คำร้อง และการจองจาก DTO สำหรับผู้ดูแลโดยตรง รองรับตัวกรองสถานะและแบ่งหน้าตามผล API. แสดงกรอบพิกัดโดยประมาณ.
- PG-17: Admin ยืนยันก่อนระงับหรือเปิดบัญชีกลับ ส่ง rowVersion เดิมเพื่อให้เซิร์ฟเวอร์ตรวจการแก้ไขพร้อมกัน และอ่านสถานะอีกครั้งหลังส่งคำสั่ง.

## หลักฐาน 2026-12-02

- Lint, TypeScript, Vitest 7/7 และ production build ผ่าน. Playwright Chrome 11/11 บน Spring Boot/MySQL demo.
- Chrome ตรวจขอบเขต CARRIER, SHIPPER และ SYSTEM, การแปลงเวลาไทยเป็น UTC, การปฏิเสธช่วงเวลากลับด้าน, N/A และ 0, หน้าว่าง และ FIXTURE provenance label. ผู้ขนส่งเข้า Admin ไม่ได้.
- Chrome ตรวจรายการ Admin ทั้งสามประเภท ตัวกรองสถานะ DTO การจองที่ปกปิด geometry และข้อมูลติดต่อ การยกเลิกก่อนส่งคำสั่ง การระงับและเปิดบัญชีทดสอบกลับ และ HTTP 409 เมื่อพยายามระงับ Admin บัญชีเดียวใน demo.
- ชุดทดสอบรอบนี้ใช้ FIXTURE. ภาพ Chrome ที่ 375px ยืนยันว่าค่าประมาณ CO₂ ติดลบยังแสดงเครื่องหมายลบ. ยังไม่ได้ทดสอบการแสดงผลเมื่อมี LIVE และ FIXTURE พร้อมกัน.
- จุดประสาน Backend: เอกสาร API ระบุ `ACCOUNT_HAS_OPEN_WORK` สำหรับการระงับบัญชีที่มีงานค้าง แต่ `SuspensionPolicy` ใน baseline ส่ง `INVALID_STATE` พร้อมข้อความเฉพาะ. Frontend รองรับทั้งสองรูปแบบโดยคง API เดิม.

[Operations บน desktop](operations.png) · [System Impact ที่ 375px](impact-mobile.png)
