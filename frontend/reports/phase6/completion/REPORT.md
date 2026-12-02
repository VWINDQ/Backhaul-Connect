# Phase 6 — Frontend completion and handoff

ตรวจรอบส่งมอบเมื่อ 2026-12-02 บน `feature/frontend` จาก Backend baseline `2f42bf7def6490a4c8a113ccffccf4f511956878`. ครอบคลุมหน้า MVP ทั้ง 17 หน้าและเส้นทางหลักกับ Spring Boot/MySQL demo ที่ใช้ routing FIXTURE. เหมาะสำหรับ code review และการรวมงานในขั้นถัดไปหลังตรวจ remote CI.

## สถาปัตยกรรมและดีไซน์

React Router แยก public routes และ workspace ตามบทบาท. TanStack Query อ่านและ refresh ข้อมูลตาม scope หลัง mutation. `openapi-fetch` ใช้ types จาก Phase 5, session cookies ผ่าน same-origin proxy และ CSRF แบบ single-flight. ID, rowVersion และทศนิยมคงเป็น string. Leaflet เปิดเมื่อผู้ใช้เรียกแผนที่และใช้ข้อมูลตามสิทธิ์จาก API. ธีมดำ–เหลืองและ Noto Sans Thai ตามแบบที่ผู้ใช้เลือก มีสถานะเป็นข้อความและโฟกัสที่เห็นได้.

| หน้า | การตรวจรอบส่งมอบใน Chrome |
|---|---|
| PG-01/02/03 | Landing, Login/Register, Profile และ keyboard focus |
| PG-04/05/06/07/08 | Carrier Dashboard, Vehicles, Trip Form, Trips, Incoming |
| PG-09/10/11 | Shipper Dashboard/Requests, Request Form, Matching ทั้งสาม strategy |
| PG-12/13/14 | Route Comparison, Booking list/detail, Tracking |
| PG-15/16/17 | Personal/System Impact, Admin Operations, Admin Users |

มี viewport assertions สำหรับทุก PG ที่ 375, 768 และ 1440 px. ตรวจภาพ [Route Comparison](route-comparison.png) และ [Tracking ที่ 375 px](tracking-mobile.png) จากรอบนี้. ดู [รายงาน 6.7](../responsive-accessibility/REPORT.md) สำหรับโฟกัส คีย์บอร์ด และเนื้อหาภาษาไทยยาว.

## หลักฐาน API และการทดสอบ

- เทียบ OpenAPI, method/path, operation ID ใน integration matrix และจุดเรียกใช้งานแล้วครบ 42/42. แอปใช้ typed client 41 รายการ ส่วน health เป็น probe ใน Playwright. Types ผ่านการตรวจด้วย `openapi-typescript --check`. การเทียบสัญญา API ครอบคลุม operation inventory และการทดสอบเดินตามเส้นทางผู้ใช้หลัก.
- เพิ่มการทดสอบยกเลิกการจองจาก UI ขณะ PENDING. Demo API ตอบ 200, UI แสดงสถานะยกเลิก, คำร้องกลับ OPEN และจองใหม่ได้ด้วย quote ใหม่. ตรวจหน้ารายการด้วยตัวกรอง DELIVERED และเดินกลับไปหน้าประวัติได้.
- Browser กับ Backend จริงตรวจ session, login/logout, role guard, rejection เมื่อ CSRF หายหรือไม่ถูกต้อง และ concurrent writes ที่มี CSRF ถูกต้อง. ชุด Vitest แยกตรวจ single-flight และ component. ชุด browser ยังตรวจ quote หมดอายุ/409, การปกปิดพิกัดและข้อมูลติดต่อ, tracking และการป้องกันการระงับ Admin คนสุดท้าย.
- FIXTURE ให้ค่าราคาและเวลาเดินทางผ่าน Backend จริงในชุด demo. Browser stubs ใช้เฉพาะ loading/partial/503 และการจำลองพื้นแผนที่ล้มเหลวจากจุดตรวจ 6.7. ผลนี้ไม่มีการตรวจ route geometry จาก LIVE.
- [API operation matrix](../../../../docs/ui/04-API-INTEGRATION.md) · [เส้นทาง 17 หน้า](../../../../docs/ui/03-PAGE-AND-ROUTE-MAP.md) · [Traceability](../../../../docs/ui/08-REQUIREMENT-TRACEABILITY.md)

| คำสั่งจาก `frontend/` | ผล |
|---|---|
| `npm run lint`, `npm run typecheck` | ผ่าน |
| `npm run test` | ผ่าน 7/7 ใน 2 ไฟล์ |
| `npm run build` | ผ่าน มีคำเตือน annotation จาก Zod |
| `node node_modules/@playwright/test/cli.js test --workers=1` | 11/11, 21.4 วินาทีบน Chrome กับ demo |
| `node node_modules/openapi-typescript/bin/cli.js ../backend/src/main/resources/openapi/phase5.json -o src/api/generated/phase5.ts --check` | ผ่าน |

Environment ที่ทดสอบ: Windows, Chrome 158.0.8127.89, Node 24.22.3, React 19.1.1, TypeScript 5.9.3, Vite 7.3.8, Tailwind CSS 4.1.13, Leaflet 1.9.4, Playwright 1.55.1. ใช้ Java 21 และ MySQL 8.4 สำหรับ demo.

## เปิดใช้งานในเครื่องและส่งมอบ

1. เตรียม Backend synthetic demo แยกตาม [คู่มือ](../../../../docs/18-SYNTHETIC-DEMO.md) แล้วตรวจว่า `http://127.0.0.1:8081/api/v1/health` ตอบ 200. เก็บ `.env.demo` ไว้ในเครื่อง.
2. ใน `frontend/` ใช้ `npm ci` และ `npm run dev` แล้วเปิด URL ที่ Vite แสดง. Proxy ไปที่พอร์ต 8081 โดยค่าเริ่มต้น.
3. ชุด public ใช้ `npm run test:e2e -- e2e/public.spec.ts`. สำหรับ demo ทั้งชุด ตั้ง `BACKHAUL_REAL_DEMO=1` และเลือก Chrome ด้วย `BACKHAUL_BROWSER_EXECUTABLE` หรือใช้ Playwright Chromium ที่ติดตั้งไว้.
4. งาน 6.7 อยู่ที่ `db1f72b`. ชุดส่งมอบเพิ่มกรณียกเลิกใน `frontend/e2e/real-demo-booking.spec.ts`, รายงาน/ภาพหน้าจอที่นี่ และปรับสถานะใน PROGRESS กับ docs/ui. ดูรายการ Phase 6 ทั้งหมดด้วย `git diff --stat 2f42bf7..feature/frontend`. Pull Request ใช้ `feature/frontend` → `main`. CI สาธารณะรัน lint, typecheck, tests, build และ public Playwright ส่วนหลักฐาน demo มาจากการรันในเครื่อง. รอบแรกของ GitHub CI หยุดที่ขั้นติดตั้ง Chromium เนื่องจาก ubuntu-latest ใช้ Ubuntu 26.04 ที่ Playwright 1.55.1 ไม่รองรับ จึงกำหนด Frontend runner เป็น Ubuntu 24.04.

## งานที่ยังต้องยืนยัน

- Phase 7: acceptance ทั้งระบบ, concurrency/rollback, ขอบเวลา, privacy/security review, Safari/Edge, screen reader, การซูม และทดสอบ LIVE routing ตามสิทธิ์ของผู้ให้บริการ. Browser รอบนี้ยังไม่ยืนยัน accepted cancellation ที่ต้องคืนความจุ. แจ้ง Backend เรื่องเอกสาร `ACCOUNT_HAS_OPEN_WORK` ต่างจาก `INVALID_STATE` ที่ใช้อยู่ตาม [รายงาน 6.6](../impact-admin/REPORT.md).
- Phase 8: ทำ performance baseline, วิเคราะห์กลยุทธ์ และทดสอบ usability ด้วยหลักฐานจริง.
- Phase 9: ทบทวน hosting และค่าใช้จ่าย ตั้งค่าความปลอดภัย สำรองข้อมูล และทดสอบหลัง deploy เมื่อได้รับอนุมัติ.
- Phase 10: รายงาน สไลด์ และซ้อม demo โดยใช้ผลที่ตรวจได้จาก Phases 7–9.
