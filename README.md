# Backhaul Connect

Backend ของโครงการ University OOP ตาม Phase 0–3 approved baseline; Phase 4 milestones 4.0–4.8 ได้รับอนุมัติแล้ว สถานะและผลทดสอบจริงดู [PROGRESS.md](PROGRESS.md) และ [Phase 4 implementation](docs/14-PHASE4-IMPLEMENTATION.md) งาน Phase 5, React frontend, live OSRM และ deployment ต้องได้รับอนุมัติแยก

เริ่มอ่าน AGENTS.md, PLAN.md, PROGRESS.md และ docs/11-DECISIONS.md ก่อนแก้ไขโครงการ Original FR/NFR/BR/US/UC/AC ยังคงเป็น baseline; docs/12-PHASE4-CONTRACTS.md อธิบาย technical clarifications, privacy matrix และ transaction outcomes

## Local setup

ใช้ native Java 21, Python 3, Docker Desktop/Engine และ Docker Compose ไม่ต้องติดตั้ง Maven แยก เพราะมี Maven Wrapper พร้อม pinned distribution/checksum ใน backend/

```sh
python3 scripts/init-local-env.py
docker compose config --quiet
docker compose up -d --wait mysql
python3 scripts/backend.py clean verify
python3 scripts/validate-contract-artifacts.py
```

`init-local-env.py` สร้าง random database credentials และ quote secret ใน ignored `.env` ครั้งเดียวและไม่เขียนทับไฟล์เดิม `backend.py` อ่าน `.env` โดยไม่ shell-eval; ใช้ JAVA_HOME ที่กำหนดไว้ก่อน หรือ project-local Java 21 บนเครื่องนี้ Build enforces Java 21 และ Maven 3.10.2; dependency mirror ใช้ Maven Central พร้อม local caches ใน ignored `.local-tools/`

`validate-contract-artifacts.py` ใช้ Python `jsonschema` (local verification ใช้ 4.25.1) เพื่อตรวจ artifacts ที่ Maven tests สร้างจริง ไม่สร้างผลทดสอบขึ้นเอง หากยังไม่มี package ให้ติดตั้งใน project-local virtual environment; Python schema validation แยกจาก Maven build

MySQL development bind เฉพาะ localhost:13306; ใช้ image digest ที่ pin ไว้และ named volume คงข้อมูล Tests ใช้ isolated Testcontainers MySQL จริง ไม่ใช้ H2 ไม่ต้องลบ development volume เพื่อทดสอบ

## Run backend locally

```sh
python3 scripts/backend.py spring-boot:run
```

เรียก `GET /api/v1/auth/csrf` เพื่อรับ session cookie และ header/token; ส่ง CSRF header สำหรับ register/login/logout และทุก write command หลัง login ให้เรียก CSRF ใหม่ เพราะ token เดิมถูกยกเลิก Session cookie เป็น HttpOnly/SameSite=Lax; local HTTP ใช้ BACKHAUL_COOKIE_SECURE=false ส่วน HTTPS environment ต้องตั้ง true

Authenticated API documentation: `/v3/api-docs` และ `/swagger-ui/index.html` Contract source: [phase4.json](backend/src/main/resources/openapi/phase4.json) มีเฉพาะ implemented Phase 4 endpoints ไม่รวม matching/quote issuer ใน Phase 5

Production Phase 4 RoutingService adapter ตอบ ROUTING_UNAVAILABLE อย่างชัดเจน ยังไม่มี live routing และ public quote issuer จึงยังไม่ใช่ complete matching/booking product Test-only FIXTURE routing และ internal signed quote issuance ใช้ใน tests เท่านั้น ไม่มี public test endpoint หรือ synthetic fallback

Admin bootstrap เป็น opt-in ผ่าน BACKHAUL_ADMIN_EMAIL/PASSWORD/PHONE และ optional NAME ใน ignored environment ไม่อนุญาต public Admin registration, ไม่ promote existing member และไม่ reset/reactivate existing admin เมื่อ restart Admin management endpoints อยู่ Phase 5

## Project references

- docs/01–04: proposal, requirements, business rules, acceptance criteria
- docs/05–08: OOAD, architecture, database, API contracts
- docs/09–10: UI guidelines และ test plan
- docs/11–14: decisions, technical contracts, RTM, implementation/verification guide
- docs/uml: 18 PlantUML sources และ rendered SVGs
- .agents/skills: หก project-specific skills
- tests/reports: milestone reports และหลักฐานจากการรันจริง

ไม่มี credentials ใน source control; ไม่ commit `.env`, `.local-tools` หรือ backend/target ยังไม่มีการ push/deploy/รัน CI บน remote ผล local tests ไม่ใช่หลักฐาน production load, HTTPS หรือ live OSRM
