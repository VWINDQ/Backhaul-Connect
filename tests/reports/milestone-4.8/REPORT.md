# Milestone 4.8 — Phase 4 exit verification

สถานะ: **PASS / Phase 4 COMPLETE ตาม approved scope** — 2026-11-27 Asia/Bangkok เป้าหมาย FR-01–17/30–40 และ AC-01–23/44–64 ในขอบเขต backend; public matching/quote issuance/live routing และ frontend ยังคงเป็นงาน Phase 5/6 ที่ไม่ได้รับอนุมัติให้เริ่ม ผลนี้ไม่ใช่ production-readiness หรือผลทดลองด้าน performance/usability

## Actual exit results

| Gate | ผลจากการรันจริง | Evidence |
|---|---|---|
| Backend build / executable JAR | BUILD SUCCESS, Java 21 / Maven 3.10.2 | verify.log; packaged-smoke.json |
| Unit / architecture tests | 53 passed, 0 failures/errors/skips | test-summary.json; Maven surefire |
| Real MySQL integration tests | 49 passed, 0 failures/errors/skips | test-summary.json; Maven failsafe |
| Domain coverage | 321/322 lines = 99.69%, 46 current domain classes; >=80% gate passed | domain-coverage.xml; backend/target/site/jacoco/index.html |
| Architecture | domain framework independence + feature cycles passed | ArchitectureTest |
| Flyway/JPA/MySQL | V1–V3 clean install, V1 upgrade through V2/V3, checksum validation/repeat, actual schema validation, FK/CHECK/active-key defenses | PersistenceFoundationIT; application startup |
| Concurrency / rollback | overlapping trip creates, duplicate submit, concurrent accepts, pickup/cancel, expiry during accept routing; whole-accept fault rollback | CoreHttpIT, BookingHttpIT, TrackingExpiryHttpIT |
| API contract | 24 paths / 32 operations match actual Spring MVC mappings; published OpenAPI 3.1 | ApiContractHttpIT; api-contract/openapi.json |
| Schema / privacy artifacts | 51/51 checks passed: actual synthetic HTTP/private snapshot/route examples, negative field/type/privacy and intermediate-state privacy checks | contract-validation.json |
| UML | 18/18 syntax and SVG rendering passed; seven revised diagrams visually reviewed, eleven unchanged sources retain 4.0 review | uml-validation.json; docs/uml/rendered/ |
| Baseline preservation | 250 original requirement rows byte-identical; all original FR/NFR/BR/US/UC/AC/AS/RD/DR/DD identifier sets preserved across 11 original documents | baseline-preservation.json |
| Packaged runtime | final JAR SHA256 matched smoke artifact; real development MySQL V3/JPA startup; health200, csrf200, protected me401; HttpOnly/SameSite cookie; owned process stopped | packaged-smoke.json |

Maven actual command: `python3 scripts/backend.py clean verify` -> BUILD SUCCESS. Python actual command: `python3 scripts/validate-contract-artifacts.py` -> 51/51 passed. Python jsonschema 4.25.1 was already available locally; no unrelated system dependency installation. PlantUML syntax/render used project-local Java/PlantUML/Graphviz as in 4.0; per-source/output hashes retained. Packaged smoke ran the final built JAR against localhost development MySQL with admin bootstrap/expiry disabled only for the smoke process, created no account/business data and terminated its own process. Development MySQL remains Healthy at localhost:13306. No remote CI run, push, commit or deployment was performed.

## Exit-review defect found and corrected

เพิ่ม raw MySQL UTC assertion แล้วพบ diagnostic failure จริง: injected `2026-12-01T00:00:00Z` ถูกเก็บเป็น `2026-12-01 07:00:00.000000` ใน booking_status_events เมื่อ JDBC ใช้ JVM timezone แม้ API write/read round-trip จะแสดงเวลาถูกต้อง การตรวจเดิมจึงไม่เพียงพอ

แก้ JpaBookingRepository ให้อ่าน/เขียน `DATETIME(6)` ด้วย `LocalDateTime` ที่แปลงจาก/เป็น UTC อย่างชัดเจน แทน `java.sql.Timestamp` ที่ใช้ default timezone Final clean full regression ตรวจ raw UTC และ pickup event `2026-12-10 05:00:00.123456` พร้อม exact API history `2026-12-10T05:00:00.123456Z` แล้วผ่าน ไม่เปลี่ยน Clock/เกณฑ์เพื่อซ่อน failure บันทึกก่อนแก้และหลังแก้ใน utc-storage-regression.json; ผล milestone ก่อนหน้าเป็นประวัติและเพิ่มหมายเหตุอ้างถึง fix นี้แล้ว

## Deliverables and traceability

เพิ่ม explicit OpenAPI resource + Phase4OpenApi customizer, ApiContractHttpIT, reproducible contract artifact validator, protocol 405/Allow +415 safe envelopes, phone raw-length bound และ UTC JDBC regression/fix ปรับ README, PLAN, PROGRESS, CODEX-START, docs/06–14, UML03–08/18/SVGs และ RTM ให้ตรง implementation รายการไฟล์อยู่ FILES.txt; implementation-manifest.json เก็บ current source/resource hashes ไม่ใช่ historical Git diff

RTM ใน docs/13-PHASE4-TRACEABILITY.md ระบุ PASS ของ Phase 4 backend AC ทั้ง 44 รายการพร้อม test class/milestone TC-02–12 มี executed evidence; AC-21 public matching exclusion และ Admin operational projection คงอยู่ Phase 5 จึงไม่อ้างว่า user-facing matching/admin ทำเสร็จ Phase 4 implements reusable constraints, ETA/cost, RoutingService port, private versioned evidence และ HMAC quote infrastructure ตามการอนุมัติ ไม่มี public test quote endpoint

Original requirements ไม่ถูกแก้เพื่อให้ tests ผ่าน Technical clarifications อยู่ docs/11–12; immutable input snapshot ป้องกัน rejected/cancelled history เปลี่ยนตาม source Trip/Request ใหม่ และไม่เปิดเผยภายหลังแก่คู่สัญญาเดิม Admin/guest no-bypass ถูกตรวจด้วย actual HTTP/security/database path

## Evidence boundaries / remaining limitations

- **Verified real infrastructure:** native Java21/packaged Spring Boot, real MySQL8.4/Flyway/JPA/JDBC/locks/constraints, actual Spring Security via MockMvc, selected real Tomcat HTTP/session checks, transactional concurrency/rollback, canonical persistence and raw UTC audit timestamps
- **Verified test doubles:** routing metrics/geometry/failures/revision timing are explicit FIXTURE; failure injection and isolated retry tests are controlled doubles Scheduler trigger test uses mock worker; real MySQL worker/tick path is verified separately
- **Not yet verified / outside Phase 4:** LIVE OSRM/road/truck suitability, public search/ranking/full matching strategies/quote issuer, React/browser UX, impact/admin business APIs, production HTTPS/load/hosting/backup, remote Linux CI, analytics baselines and usability experiments No fabricated routing/performance/experimental results
- Production Phase 4 RoutingService intentionally returns 503 ROUTING_UNAVAILABLE; a complete public booking product still depends on separately approved Phase 5 routing/matching/issuer work
- Global write guard/bounded sequential expiry prioritize correctness; throughput is unmeasured No-show/post-pickup incident recovery remains outside approved MVP Legacy missing input snapshots are explicitly unavailable after authorization, never reconstructed from later mutable locations

**Phase boundary:** หยุดที่ Phase 4 ไม่มี blocker ค้างใน exit gate ที่อนุมัติ ไม่เริ่ม Phase 5, React, live OSRM หรือ deployment
