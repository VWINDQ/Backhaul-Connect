# Phase 4 implementation and verification guide

Phase 4 ตามแผนที่อนุมัติ: FR-01–17/30–40 และ AC-01–23/44–64 เท่านั้น Exit gate ผ่านแล้ว: 53 unit/architecture +49 MySQL integration tests, 0 failures/errors/skips; domain 99.69%; 51 contract/privacy checks และ 18 UML syntax/SVG checks ดู PROGRESS.md และ tests/reports/milestone-4.8/REPORT.md เอกสารนี้อธิบาย implementation; ไม่แทนที่ approved requirements

## Architecture decisions

Feature modular monolith แยก account, vehicle, trip, shipment, booking และ shared แต่ละ feature มี domain/application/infrastructure/web ตามหน้าที่ Domain ใช้ Java types และ immutable value objects; ไม่มี Spring/JPA/web dependencies Repository interfaces อยู่ฝั่ง domain และ infrastructure map เข้า JPA records อย่างชัดเจน ArchUnit ตรวจ domain dependencies และ feature cycles

User เป็น sealed abstract hierarchy โดย Carrier/Shipper/Administrator มี permission capability policies จริงตาม matrix เดิม ไม่มี role mutation และไม่สร้าง empty subclasses Vehicle ใช้ enum ตาม DR-12

DomainWrites เป็น transaction boundary แบบ READ_COMMITTED/REQUIRES_NEW พร้อม singleton `business_write_guard` และ retry lock conflict หลัง rollback ได้หนึ่งครั้งเท่านั้น ทุก callback อ่าน current persisted state ใหม่ Optimistic rowVersion แยกจาก contentRevision; state changes ไม่เปลี่ยน quote content revision

BookingValidation acquire route นอก transaction เท่านั้น และมี runtime assertion ป้องกันการเรียกผิดจุด Guarded preparation อาจ commit expiry/known stale rejection ก่อนหยุดด้วย conflict; final guarded transaction อ่าน actor/state/clock/revisions และประเมิน policy ใหม่จาก metrics ก่อนเขียน ไม่มี BCrypt หรือ external routing ภายใต้ write guard

WriteOutcome ทำให้ intentional expiry/stale rejection commit แล้วจึง throw DomainFailure เพื่อแปลงเป็น HTTP 409 ส่วน unexpected failure rollback ทั้งชุด Generated unique active keys เป็น database defense เพิ่มเติมจาก application guards

Booking เก็บ immutable quote/input snapshots และ submitted route evidence; accepted evidence แยกต่างหาก ป้องกัน terminal history เปลี่ยนตามงานใหม่ของ Trip/Request ResourceExpiry shared port ประสาน cleanup ผ่าน booking module โดยไม่ทำให้ feature cycles GET แสดง effective expiry และ allowedActions โดยไม่เขียนข้อมูล Worker ตรวจ due trip/request แบบ bounded batches; scheduler default 30 seconds พร้อม retry tick ถัดไปเมื่อเกิด failure ไม่ auto-expire confirmed shipment

## Tested local dependency set

| Component | Resolved/tested version |
|---|---|
| Native ARM64 Java | Temurin 21.0.13.1+2 |
| Maven / Wrapper | 3.10.2 / 3.3.4, distribution SHA256 pinned |
| Spring Boot / Security | 4.1.3 / 7.1.3 |
| Hibernate / Jackson | 7.4.15.Final / 3.1.8 |
| MySQL image | 8.4.13.1 tag, pinned digest; native server banner 8.4.13 |
| Flyway / Connector J | 12.4.0 / 26.10.0 |
| JUnit / Mockito / Testcontainers | 6.0.3 / 5.23.0 / 2.0.5 |
| JaCoCo / ArchUnit / springdoc | 0.8.16 / 1.5.1 / 3.2.1 |
| PlantUML / Graphviz | 1.2026.10 / 16.1.2, project-local |

Versions ผ่าน artifact resolution, actual build/application startup และ tests แล้ว ไม่อ้างว่าเป็น latest release ตลอดไป ไม่เปลี่ยน unrelated system installations

## Verification commands and evidence

จาก repository root:

```sh
python3 scripts/backend.py clean verify
python3 scripts/validate-contract-artifacts.py
```

Maven command รัน unit/architecture tests, package executable JAR, MySQL Testcontainers integration/concurrency tests และ JaCoCo domain check >=80% รายงานปัจจุบันอยู่ backend/target/{surefire-reports,failsafe-reports,site/jacoco}; snapshot ของแต่ละ milestone อยู่ tests/reports/

Schema validator ใช้ Maven-generated artifacts: route-schema-examples, actual persisted synthetic booking input และ actual API response examples เทียบ OpenAPI 3.1 components พร้อม negative field/type/privacy cases ต้องมี Python jsonschema (local tested 4.25.1) ถ้า package ไม่พร้อมให้สร้าง `.local-tools/schema-venv` และติดตั้งเฉพาะใน project-local environment

ApiContractHttpIT เทียบ implemented controller mappings กับ published OpenAPI ทั้ง 32 operations ไม่รวมอนาคต Phase 5 Unit policy/signing tests และ explicit FIXTURE routing พิสูจน์ arithmetic/ETA/security/state orchestration แต่ไม่พิสูจน์ road distance หรือ truck suitability

Flyway V1–V3 ตรวจ clean install, upgrade, checksum validation/repeat, MySQL FK/CHECK/unique/generated keys และ transaction locks V3 เก็บ private input snapshot; legacy rows ที่ไม่มี snapshot ต้องแสดง unavailable หลัง authorization แทนการสร้างข้อมูลประวัติย้อนหลังจาก mutable data ไม่มี production legacy booking dataset ในโครงการนี้

## Scope and remaining limitations

- VERIFIED real infrastructure: MySQL 8.4, Flyway/JPA, actual Spring Security filter chain via MockMvc, selected real Tomcat HTTP/session smoke, transactional concurrency/rollback และ stored canonical values
- VERIFIED test doubles: routing comparison inputs, route failure/revision/expiry timing, synthetic geometry/privacy, isolated fault injection/retry tests Scheduler trigger test ใช้ mock worker; tick/worker path ทดสอบกับ MySQL จริงแยกกัน
- NOT VERIFIED: live OSRM/road/truck restrictions, public matching/ranking/strategy execution/quote issuance, React/browser UX, production HTTPS/load, distributed session/deployment/backup, analytics baselines และ usability experiments
- Runtime Phase 4 routing adapter ตอบ 503; ไม่มี fallback หรือ public test quote endpoint Public matching/issuer ต้องรอ Phase 5 approval
- Global write guard และ serial expiry batches เน้น correctness; ยังไม่มี throughput/load acceptance claim ไม่มี automatic no-show/post-pickup incident recovery ตาม MVP เดิม
- CI workflow เตรียมไว้ แต่ยังไม่ได้ push หรือรันบน GitHub ผล local ARM64 ไม่แทนผล Linux CI

ดู docs/13-PHASE4-TRACEABILITY.md สำหรับ AC/TC mapping และรายงานแต่ละ milestone สำหรับ actual commands, test counts, coverage และข้อจำกัด

Exit review แก้ raw JDBC audit DATETIME ที่เคยเลื่อนตาม JVM timezone โดยใช้ UTC LocalDateTime โดยตรง พร้อม raw SQL และ exact microsecond API history assertions; API round-trip อย่างเดียวไม่เพียงพอ รายละเอียด failure/fix อยู่ milestone 4.8 report.
