# Milestone 6.7 — Responsive and accessibility refinement

ตรวจใน Chrome 158.0.8127.89 บน Windows build 26300 กับ Spring Boot/MySQL demo และข้อมูลเส้นทาง FIXTURE.

| หน้า | หน้าที่ตรวจใน Chrome ที่ 375, 768 และ 1440 px |
|---|---|
| PG-01–03 | Landing, Login/Register และ Profile |
| PG-04–08 | Carrier Dashboard, Vehicles, Trip Form, Trips และ Incoming |
| PG-09–11 | Shipper Dashboard/Requests, Request Form และ Matching |
| PG-12–14 | Route Comparison, Booking detail และ Tracking |
| PG-15–17 | Impact ส่วนตัวและทั้งระบบ, Admin Operations และ Users |

- FE-AC-14 / NFR-18,21: ตรวจความกว้างเอกสารและหัวข้อหลักของแต่ละหน้าข้างต้น ปรับ grid และฟอร์มให้ย่อได้ เมนูมือถือขึ้นบรรทัดใหม่ได้เมื่อพื้นที่ไม่พอ ทดสอบชื่อสินค้าไทยยาวด้วยการบันทึกจริงและเปิดหน้าผลจับคู่.
- ใช้ Tab และ Enter เปิดหน้า Login จาก Landing ผ่านลิงก์ข้ามเมนู ตรวจโฟกัสของเนื้อหาหลังเปลี่ยนหน้าและ accessible description ของช่องผิดพลาด. เปิดตัวเลือกแผนที่ด้วยคีย์บอร์ดและคงช่องกรอกพิกัดเป็นทางเลือก. ตรวจภาพโฟกัส สี และการจัดวางแยกจากการตรวจ overflow.
- FE-AC-07: ตรวจ empty กับ API จริง. ตรวจ loading, routing 503, ปุ่มลองใหม่ และ partial ด้วย browser response stubs. กรณี partial แสดงคำเตือนแยกจาก empty. ตรวจหน้า functional เพื่อหาลิงก์หรือปุ่ม placeholder.
- FE-AC-15: ตรวจว่าหน้า Route Comparison ก่อนยืนยันแสดงเฉพาะหมุดรับ/ส่งที่ได้รับอนุญาตและมีเครดิต OpenStreetMap. ตรวจ fallback ของแผนที่เลือกพิกัดด้วยการจำลอง tile โหลดล้มเหลว และตรวจข้อมูลติดต่อก่อนยืนยัน ระหว่างงาน และหลังส่งมอบใน demo.
- ผลจริง: Playwright Chrome 11/11, Vitest 7/7, lint, TypeScript และ production build ผ่าน. Build มีคำเตือน annotation จาก Zod. คำสั่งจาก frontend คือ npm run lint, npm run typecheck, npm run test, npm run build และ node node_modules/@playwright/test/cli.js test --workers=1 พร้อม BACKHAUL_REAL_DEMO=1 และ BACKHAUL_BROWSER_EXECUTABLE ชี้ Chrome.
- การยืนยันรอบนี้ครอบคลุม Chrome และ keyboard smoke ที่ระบุ ยังไม่มีผล Safari/Edge, screen reader, zoom 200% หรือ partial จาก provider LIVE. Phase 6.8 ยังไม่เริ่ม.

[Login ที่ 375 px](login-375.png) · [ฟอร์มคำร้องที่มีข้อความไทยยาว](shipper-request-form.png)
