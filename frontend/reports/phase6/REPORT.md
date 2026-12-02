# Phase 6 checkpoint verification

- Baseline `2f42bf7def6490a4c8a113ccffccf4f511956878` เป็น ancestor ของ worktree `feature/frontend`.
- Type generation อ่าน OpenAPI Phase 5 ทั้ง 42 operations. การมี types ไม่ใช่หลักฐานว่ามี UI integration ครบ.
- `npm ci`, `npm run lint`, `npm run typecheck`, `npm run test`, `npm run build` รันผ่าน. Vitest 7 tests รวม 5 isolated CSRF tests.
- Playwright `test e2e/public.spec.ts --workers=1` ใช้ Chrome ที่ติดตั้งใน Windows. 4 tests ผ่านที่ 375, 768, 1280 และ 1440px. ตรวจภาพ landing desktop และ login mobile จาก screenshot ของ run.
- Vite proxy รายงาน `ECONNREFUSED 127.0.0.1:8081` สำหรับ current-user requests. ผล Playwright นี้เป็น public browser verification เท่านั้น.
- `npm audit` หลังปรับ versions รายงาน 0 vulnerabilities ในเวลาที่ตรวจ. Build มีคำเตือน annotations ของ Zod จาก Rollup และ build สำเร็จ.
- Java และ Docker ไม่อยู่ใน PATH ไม่มี service Docker และ WSL ยังไม่ติดตั้ง. Real demo, CSRF checks 11/12 และ protected feature gate รอ environment ที่รัน backend ได้.
- ไม่มีผลทดสอบ real-backend, FIXTURE/LIVE ผ่าน UI หรือ Phase 7–10 ใน checkpoint นี้.


## Frontend checkpoint

- [Landing 1440 px](landing-1440.png)
- [Login validation 375 px](login-375.png)

## ทดสอบซ้ำ Milestone 6.2 — 2026-12-01

Vitest ผ่าน 7 เทสต์ (CSRF จำลอง 5 เทสต์) และ TypeScript ผ่าน. Chrome ผ่าน Playwright public.spec.ts ทั้งสี่ viewport (375/768/1280/1440). GET /api/v1/health ที่ 127.0.0.1:8081 เชื่อมต่อไม่ได้ และ proxy /me รายงาน ECONNREFUSED. ไม่พบ java/docker ใน PATH และไม่มี .env.demo ใน worktree. การทดสอบ login/CSRF กับ backend จริงยังรอ demo runtime.

## สภาพแวดล้อมทดสอบจริง — 2026-12-01

เตรียม OpenJDK 21.0.13.1 และ MySQL Community 8.4.13 จาก ZIP ใน .local-tools ของ worktree. Maven Wrapper build และสร้าง runtime classpath ผ่าน. ใช้ MySQL native แยกที่ 127.0.0.1:13307 เป็นทางเลือกบน Windows แทน Compose ส่วน instance MySQL เดิมไม่ได้ใช้. Seed SyntheticDemoSeed สำเร็จและ Spring Boot profile synthetic-demo (FIXTURE) ตอบ GET /api/v1/health ที่ 127.0.0.1:8081 ด้วย HTTP 200. Credentials อยู่ใน ignored .env.demo ที่จำกัด Windows ACL.

รัน Playwright จริงใน Chrome ด้วย BACKHAUL_REAL_DEMO=1 และ --workers=1 ผ่าน 6/6 (4 public viewport + 2 real demo). ยืนยัน Carrier login และ profile edit/logout/guard; Shipper register, รหัสผ่านผิด 401 และ role redirect. คำขอ PATCH ที่ไม่มี CSRF และ token ผิดได้ 403 ทั้งคู่. Client ขอ CSRF รวมสองครั้ง (ก่อนและหลังล็อกอินอย่างละครั้ง) และ concurrent vehicle writes ได้ 201 ทั้งสองรายการโดยไม่ขอซ้ำ. TypeScript และ lint ผ่าน. การตรวจนี้ใช้ MySQL จริงและ FIXTURE profile แต่ไม่ได้เรียก matching หรือวัด LIVE routing.

สคริปต์ท้องถิ่นใน .local-tools คือ prepare-demo-db.py และ start-demo-backend.py. หลังรีสตาร์ตให้รันทั้งคู่ตามลำดับจาก worktree โดยเรียก start-demo-backend.py แบบไม่ระบุ --seed เพื่อใช้ข้อมูล demo เดิม. Test suite ที่เขียนข้อมูล demo ต้องเปิดด้วย BACKHAUL_REAL_DEMO=1 และใช้ proxy แยกไปยัง loopback เท่านั้น.
