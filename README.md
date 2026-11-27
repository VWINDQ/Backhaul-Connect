# Backhaul Connect

Backend ของโครงการ University OOP ตาม Phase 0–3 approved baseline; Phase 4 milestones 4.0–4.8 ได้รับอนุมัติแล้ว สถานะและผลทดสอบจริงดู [PROGRESS.md](PROGRESS.md) และ [Phase 4 implementation](docs/14-PHASE4-IMPLEMENTATION.md) Phase 5 ได้รับอนุมัติแล้วบน feature/matching-engine โดยเริ่มจาก 5.0 review fixes; React frontend เป็นงานของ teammate ส่วน deployment ต้องได้รับอนุมัติแยก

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

Authenticated API documentation: `/v3/api-docs` และ `/swagger-ui/index.html` Contract source: [phase5.json](backend/src/main/resources/openapi/phase5.json) รวม42 implemented backend operations; [phase4.json](backend/src/main/resources/openapi/phase4.json) เก็บเป็น compatibility baseline ดู [frontend handoff](docs/17-PHASE5-API-HANDOFF.md)

Routing modes: `BACKHAUL_ROUTING_MODE=DISABLED` (default503), `FIXTURE` (finite synthetic dataset) หรือ `LIVE` พร้อม server-configured `BACKHAUL_ROUTING_BASE_URL` ไม่มี fallback ตั้งค่า profile ผ่าน BACKHAUL_ROUTING_PROFILE (default driving) Public matching/quote APIs ทำแล้วใน milestone5.5–5.6; ไม่มี public test endpoint ดู bounds/usage policy/fixture coordinates ใน docs/15-PHASE5-IMPLEMENTATION.md LIVE Berlin smoke ผ่านจริงใน5.2 แต่ generic car routing ไม่รับรอง truck suitability หรือ production performance

Admin bootstrap เป็น opt-in ผ่าน BACKHAUL_ADMIN_EMAIL/PASSWORD/PHONE และ optional NAME ใน ignored environment ไม่อนุญาต public Admin registration, ไม่ promote existing member และไม่ reset/reactivate existing admin เมื่อ restart Admin management endpoints ทำแล้วใน Phase5 ตาม BR54/DR11 พร้อม dedicated operational privacy projections

## Project references

- docs/01–04: proposal, requirements, business rules, acceptance criteria
- docs/05–08: OOAD, architecture, database, API contracts
- docs/09–10: UI guidelines และ test plan
- docs/11–17: decisions, technical contracts, Phase4/5 RTM, implementation/verification และ API handoff
- docs/uml: 18 PlantUML sources และ rendered SVGs
- .agents/skills: หก project-specific skills
- tests/reports: milestone reports และหลักฐานจากการรันจริง

ไม่มี credentials ใน source control; ไม่ commit `.env`, `.local-tools` หรือ backend/target reviewed Phase4 baseline ถูก push และ CI ผ่านแล้ว ส่วน Phase5 feature changes ยังไม่ได้ commit/push และ workflow ที่แก้ใหม่ยังไม่รันบน remote ไม่มี deployment ผล local tests ไม่ใช่หลักฐาน production load/HTTPS; permitted LIVE routing มีหลักฐานแยกตาม milestone

## Backend collaboration / Phase 5

Reviewed baseline: 6217dfc29c87543faaa6045806553a90eda11f24. Use feature/matching-engine for backend work; preserve frontend teammate files and existing shared DTO fields. Compose uses the same pinned multi-architecture MySQL OCI index without forcing ARM64; Docker selects native ARM64/AMD64. Registry manifest compatibility is checked separately from actually running a teammate's machine.

Touched Java methods use explicit steps/four-space indentation. A project-wide formatter remains deferred to a focused formatting-only change; do not combine broad reformatting with functional review fixes. Existing global business write guard remains unchanged. CI is configured to upload Surefire/Failsafe/JaCoCo/API artifacts even on failure; execution evidence belongs to the specific remote commit/run, not inferred from YAML.

Phase5 พบและแก้ Thai calendar JDBC bug ด้วย ISO UTC Instant adapter; raw MySQL regression อยู่ UtcPersistenceIT Local development DB ไม่มีข้อมูลเดิมที่ได้รับผล ไม่ auto-repair ข้อมูลระบบอื่น ดู docs/15-PHASE5-IMPLEMENTATION.md ก่อน upgrade dependencies หรือย้ายข้อมูล
