# Milestone 6.4 — Shipper workspace

- PG-09 Dashboard แสดงยอดรวมจาก scoped APIs, การจองที่ยังดำเนินการอยู่, คำร้องเปิดรับรถ และผลกระทบ 30 วัน
- PG-10 สร้าง อ่าน แก้ กรอง แบ่งหน้า และยกเลิกคำร้อง ใช้ rowVersion, ช่องเวลา Bangkok และ Leaflet picker ร่วมกับ Carrier
- PG-11 รองรับ Balanced (default), Distance, Cost ใช้ผลตามลำดับ Backend และแสดงคะแนน ราคา ระยะอ้อม เวลา ความจุ พื้นที่ประมาณ และ score breakdown. ไม่เก็บ quoteToken จากผลค้นหาใน query cache.

## Verification — 2026-12-02

- lint, typecheck, Vitest 7/7 และ production build ผ่าน
- Playwright Chrome กับ demo Backend/MySQL จริงผ่าน 8/8 (public 4, real auth 2, Carrier 1, Shipper 1). Shipper journey ทดสอบการสร้าง ดู แก้ และยกเลิกคำร้อง รวม validation สำหรับสินค้าอันตราย เปรียบเทียบลำดับทั้งสามกลยุทธ์กับ response จริง และตรวจ empty state เมื่อสินค้าหนักเกินความจุ
- ตรวจภาพ Dashboard ที่ 1280 px และ Matching ที่ 375 px. เทสต์ยืนยัน Matching ที่ 375 px ไม่มี horizontal overflow. คะแนนย่อยจัดรูปแบบเฉพาะเพื่อแสดงผล ไม่ใช้จัดอันดับใหม่
- Backend เดิมไม่มี source diff. ใช้ routing FIXTURE จาก deterministic demo. Partial, rate limit, และ routing unavailable มีสถานะ UI แต่ยังไม่ได้ทดสอบกรณีเหล่านั้นแยกใน browser. Route comparison, quote submission, booking/tracking เป็น Milestone 6.5.

ภาพจาก Chrome: [Dashboard](shipper-dashboard.png), [Request form](shipper-request-form.png), [Matching mobile](shipper-matching-mobile.png).
