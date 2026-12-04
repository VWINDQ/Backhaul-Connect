# Backend follow-up — Maven bootstrap / Administrator contract

วันที่2026-12-04 Asia/Bangkok. Base main `2f42bf7def6490a4c8a113ccffccf4f511956878`, work branch `feature/matching-engine`. Owner อนุมัติ implementation, regression, commit และ push หลัง investigation. ไม่แก้ frontend source/branch, ไม่ merge main หรือ deploy. Frontend Draft PR#4 ที่ head `a0da1a1c3ca502ac0339ab0abe37fe0f21a868ce` เป็นงาน teammate แยกจากแพตช์นี้

## Confirmed findings

[Backend PR run46862385856](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46862385856), job143394767465 หยุดที่ Maven Wrapper `wget: Failed to fetch` ZIP3.10.2 ก่อน compile/tests. Quiet wget ไม่บันทึก HTTP status หรือ network exception; ไม่อ้างว่าเป็น404/429/TLS/DNS อย่างใดอย่างหนึ่ง. [Same-head backend push46862376045](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46862376045), job143394736500 ผ่าน73 unit+98 integration, Python3 tests,60 contracts,coverage gateจริง. [Frontend PR run46862385970](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46862385970) passed. Connector ตรวจว่าทั้ง push/PR runs เป็น head a0da1a1 เดียวกัน และ PR เปลี่ยน116ไฟล์โดยไม่มี backend source/backend workflow change

ตรวจ HEAD URL บน Maven Central, Apache CDN และ archive วันนี้ได้200 ขนาด9,389,985 bytes. Cold Wrapper download เดิมสำเร็จและตรวจ SHA-256 ผ่าน. จึงยืนยัน bootstrap failure ของ runนั้นได้ แต่มีเพียงหลักฐานสนับสนุน transient download issue ไม่ใช่ exact root HTTP/network cause. Maven3.10.2 เป็น release บน [official Apache download page](https://maven.apache.org/download.cgi); ไม่ downgrade หรือปิด checksum เพื่อกลบปัญหา

Approved docs08 §5/AC-71 กำหนด409 ACCOUNT_HAS_OPEN_WORK สำหรับ OPEN Trip OR Pending/Active Booking. `SuspensionPolicy.requireNoOutstandingWork` เดิม throw INVALID_STATE จริง; TC-12/DD-09 รักษารหัสเดิม ไม่ได้อนุมัติเปลี่ยน code นี้. ส่วน self-suspension/last ACTIVE Administrator ใช้409 INVALID_STATE ตาม approved safety extension. Tests เดิมตรวจเพียง409/type exception จึงไม่พบ code mismatch แม้ schema checksผ่าน; ErrorBody.code เป็น string ไม่ได้ตรวจ business semantics ทุกกรณี

## Patch / before-after

- Work blocker: `DomainFailure("INVALID_STATE", ...)` → `DomainFailure("ACCOUNT_HAS_OPEN_WORK", ...)`. Message/HTTP409/OR predicate/priority/transaction guard คงเดิม. Self/last-active/repeated-state INVALID_STATE และ VERSION_CONFLICT ไม่เปลี่ยน. OPEN Shipper Request อย่างเดียว suspendได้ตาม DR-11
- `SuspensionPolicyTest` assert exact code สำหรับ trip/booking แยกกัน. Existing AdminHttpIT AC70/71/76 ตรวจ4 real HTTP cases: OPEN Trip, Pending Booking, Active Booking Carrier และ Shipper; ทุกกรณี409 ACCOUNT_HAS_OPEN_WORK,fieldErrors=[],traceId/X-Trace-Idตรงกัน,no-store,user status/version/updated_at และ booking event count ไม่เปลี่ยน. หลัง delivered การ suspendยังสำเร็จ. AdminSafetyHttpIT self/last-active code ยังคง INVALID_STATE; concurrency assertions เดิมครบ
- CI เดิมเรียก buildทันทีแล้ว Wrapper wget ล้มแบบไม่มี HTTP detail. ใหม่แยก controlled bootstrap tests → checksum-keyed ZIP cache → bootstrap → `backend.py --version` → original clean verifyหนึ่งครั้ง. ไม่แก้ vendor mvnw ไม่เปลี่ยน distribution URL/SHA256/Maven3.10.2/Wrapper3.3.4/JDK21/dependency pins
- `bootstrap-maven.py` ใช้ public pinned Central ZIP/config เดิม. Python downloader timeout30s ต่อ network operation,สูงสุด3 attemptsเฉพาะ408/429/5xx/URLError/connection/timeout/incomplete-response พร้อม1s/2s download-only backoff. Log attempt/HTTP status หรือ exception category ไม่ log bodies/credentials.404 failทันที; checksum/cache corruption failทันที ไม่มี retry. CacheเฉพาะZIPและตรวจSHA-256ทุก hit; extractเฉพาะexpected distribution root,ปฏิเสธpath traversal/symlink,ติดตั้งใน Wrapper version/URL hash path ไม่แตะ app/DB. Markerช่วย reuse verified installation โดยไม่ replaceขณะใช้ cacheเดิม
- [actions/cache v5 pinned commit](https://github.com/actions/cache/commit/caa296126883cff596d87d8935842f9db880ef25) ผูก cache key กับ runner OS/architecture/Wrapper properties;ไม่ cache .env/credentials/Maven dependency repository/session/test outputs. ใช้ Node24-compatible hosted runnerเดิม. หลักการจาก [official cache action](https://github.com/actions/cache) และ [Maven Wrapper](https://maven.apache.org/tools/wrapper/)
- OpenAPI เปลี่ยนเฉพาะ suspendAccount description;42 methods/paths/operation IDs/fields/schemasไม่เปลี่ยน. Updated handoff17/Decision Log/RTM/UML05/README/PLAN/PROGRESS ให้แยกcodesชัดเจน โดยไม่เปลี่ยน FR/BR/AC/DR/DD/TC IDs หรือ approved docs08. Frontend รองรับlegacy INVALID_STATEแบบgeneric fallbackได้ แต่ห้ามเหมาทุก INVALID_STATEเป็นงานค้างหรือ parse English message

## Actual validation

| Command/check | Actual result |
|---|---|
| `python3 -m unittest discover -s tests -p 'test_maven_bootstrap.py' -v` |9/9 PASS; controlled localhost HTTP503 retry→success,404fail-fast/no body log,429bounded attempts,incomplete response retry,network diagnostic redaction,cold/cache SHA recheck/vendor Wrapper interoperability,wrong checksum fail-fast,unsafe ZIP rejection,invalid config rejected before download |
| `python3 scripts/bootstrap-maven.py` cold run |Actual pinned Central download HTTP200, cache MISS, SHA256 verified, actual Wrapper home installed |
| second bootstrap |cache HIT, SHA256 reverified; no network download |
| `python3 scripts/backend.py clean verify` after Docker readiness |BUILD SUCCESS;73 unit/architecture+98 real MySQL=171 tests,0 failures/errors/skips;packaging/coverage gates PASS |
| Original test preservation |All171 prior backend case identities preserved; no removed/renamed/skipped test. Assertions strengthened rather than replacing existing coverage |
| `python3 -m unittest discover -s tests -p 'test_demo_scripts.py' -v` |3/3 PASS |
| `python3 scripts/validate-contract-artifacts.py` |All60 existing checks PASS; no public operation/DTO/schema field change |
| JaCoCo all domain + entire matching |692/707=97.88%; domain482/488=98.77%,matching280/291=96.22%;all>=80% (subscopes overlap) |
| UML05 |Pinned PlantUML syntax PASS,SVG render PASS,temporaryPNG visually inspected; codes readable/no clipped note/error diagram |
| Protected scope |Historical reports,frontend,migrations,TransactionalDomainWrites byte-identical to base;security filters/auth/CSRF/admin safety unchanged |

ก่อน final run พบ local Docker Desktopหยุดอยู่: unit73ผ่านแต่ integration initialization87 errors เนื่องจาก socketหาย; preserved `initial-infrastructure-failure.json`, เปิด Docker Desktopและตรวจ `docker info` success29.7.2 ก่อน explicit clean regression ใหม่. ไม่มี hidden/automatic test retries. Bootstrap testsครั้งแรกในrestricted sandbox bindlocalhostไม่ได้;รันด้วยสิทธิ์loopbackที่เหมาะสมแล้ว9/9ผ่าน ไม่ disable tests. PlantUMLในsandboxครั้งแรก exit134;headless/escalated pinned renderingผ่าน. Raw JVM/env reportsและlogsไม่ commit; JSON summariesเก็บเฉพาะcase/status/counts/sanitized ErrorBody/sourcehash

หลักฐาน: verification-summary.json,test-summaries.json,test-preservation.json,compatibility.json,admin-open-work-errors.json,contract-validation.json,jacoco.xml,bootstrap-tests.txt,demo-tests.txt,bootstrap-cold.txt,bootstrap-cache-hit.txt และ verified-source-sha256.json. FILES.txt ระบุไฟล์ทั้งหมด. Historical test reportsเดิมไม่ถูกเขียนทับ

## Publication / remaining limits

Owner authorizes commit/pushบน feature/matching-engine. Check exact new head Push CI after publication; remote IDs/conclusionต้องอ้างจาก GitHubจริง ไม่อนุมานจาก local PASS. รายงานนี้เป็น local pre-publication snapshot; final responseแนบ exact commit/runที่สังเกตหลังpush. No automatic PR creation/main merge/force push/deployment

แพตช์อยู่ backend branch จึงไม่เปลี่ยน PR#4 head a0da1a1 อัตโนมัติ. Teammate ต้องรับแพตช์ผ่าน reviewed merge/cherry-pick/update branch แล้วให้ Frontend+Backend PR checksรันบน headใหม่ก่อนmerge. PR#4 failed runเก่ายังคงเป็น historical failure;ผลpushที่ผ่านไม่แทนPR gate

Network/CDN outageถาวรยังทำให้bootstrapfailหลังbounded attemptsได้อย่างตรงไปตรงมา;ไม่fallback Maven version/unknownmirror หรือข้ามchecksum. Cached verified tool directoryเชื่อถือlocal/Actions tool-cache trust boundaryเช่นเดียวกับWrapperเดิม. Full-search latency/provider capacityยังเป็นPhase7–8 verification;ไม่มีpublic OSRM load testหรือfabricated performance result. ไม่มีfrontend E2E/browser/LIVE routing validationใหม่ในแพตช์นี้
