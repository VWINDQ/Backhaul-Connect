# Milestone 6.3 — Carrier workspace

บน branch feature/frontend จาก backend baseline 2f42bf7. ครอบคลุม PG-04–08 และเชื่อม scoped APIs ของ Carrier ภายใต้ session จริง.

- Dashboard อ่าน total จาก filtered API responses, แสดงเที่ยวล่าสุดและ impact 30 วัน
- Vehicles รองรับรายการ รายละเอียด เพิ่ม แก้ และปิดใช้งาน ใช้ rowVersion สำหรับ write commands
- Trips รองรับรายการ/ตัวกรอง/แบ่งหน้า รายละเอียด เพิ่ม แก้ และยกเลิก มี Leaflet point picker แบบ lazy พร้อมช่องพิกัดสำหรับคีย์บอร์ด แปลงเวลาไทยเป็น UTC
- Incoming ใช้ allowedActions สำหรับปุ่มรับและปฏิเสธ แสดงพื้นที่โดยประมาณจาก DTO และไม่แสดงยกเลิกใน Carrier PENDING

## ผลตรวจ

- npm run lint, npm run typecheck, npm run test และ npm run build ผ่าน. Vitest 7/7. Build เตือน annotation ของ Zod แต่สร้าง bundle สำเร็จ แยก Leaflet เป็น chunk
- BACKHAUL_REAL_DEMO=1 พร้อม Playwright test --workers=1 ใน Chrome ผ่าน 7/7 (public 4, real auth 2, Carrier 1)
- Playwright real-demo-carrier.spec.ts รันซ้ำหลังปรับแผนที่และ mobile navigation ผ่าน 1/1. ทดสอบเลือกพิกัดแล้วฟิลด์เปลี่ยน, เพิ่มและแก้รถ/เที่ยว, ปิดใช้งานรถที่มีเที่ยวเปิดถูกปฏิเสธ, ยกเลิกเที่ยวสำเร็จแล้วปิดใช้งานรถได้, เปิดคำขอจองและกดปฏิเสธ/รับคนละรายการกับเส้นทาง FIXTURE, ตรวจเมนูมือถือสูงไม่เกิน 72 px และ Dashboard ไม่มี horizontal overflow ที่ 375 px
- ใช้ Spring Boot และ MySQL synthetic demo บน loopback. สร้างข้อมูล QA แยกในฐาน demo เท่านั้น. ตรวจ screenshot ใน Chrome. ทดสอบ viewport 1280 และ 375 สำหรับ Carrier. Map tile availability, การทำงานกับ LIVE routing และการตรวจ accessibility ครบทุกหน้ารอการตรวจแยก.
- Backend source และ migration เทียบกับ baseline แล้วไม่มี diff.

ภาพจาก Chrome: [Dashboard desktop](carrier-dashboard.png), [Dashboard mobile](carrier-dashboard-mobile.png), [Vehicle mobile](carrier-vehicle-mobile.png), [Trip form](carrier-trip-form.png), [Incoming mobile](carrier-incoming-mobile.png).
