# Phase 6 readiness

ผู้ใช้อนุมัติ Phase 6 บน `feature/frontend` จาก backend baseline `2f42bf7def6490a4c8a113ccffccf4f511956878` ตรวจ `git merge-base --is-ancestor` แล้วสำเร็จ แยก worktree เพื่อรักษางาน UX/UI ที่ยังไม่ได้ commit และคัดลอกเอกสารต้นแบบเดิมโดยใช้เป็น design reference

ฝั่ง frontend ดูแล React, UI, client, frontend verification และเอกสาร ทีม backend ดูแล Java, MySQL และ API contract

1. 6.1 ตั้ง toolchain, design tokens และ responsive shell
2. 6.2 สร้าง typed client และ auth/CSRF ผ่าน gate ก่อน protected workflows
3. 6.3–6.6 ทำ Carrier, Shipper, maps/booking/tracking และ impact/admin ตามลำดับ
4. 6.7–6.8 ตรวจหน้าจอจริง, real backend journeys, accessibility, traceability, CI และ PR

ตรวจ project skills ทั้งหกชุดแล้ว และพบ Playwright CLI guidance ใน runtime Node ตรวจ Node 24.22.3, npm 11.6.2 แบบ local และ Python 3.13.7 พบว่า Java และ Docker ไม่อยู่ใน PATH ต้องเตรียม Java 21 และ Docker Compose ก่อน real-backend verification กับ isolated synthetic demo ตาม docs/18

Phase 6 ใช้ navy/teal ตามโจทย์ล่าสุด เก็บต้นแบบเหลืองดำเป็น design reference

อ้างอิง [operation matrix](04-API-INTEGRATION.md) สำหรับทั้ง 42 operations
