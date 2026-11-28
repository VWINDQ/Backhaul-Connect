# Phase 5 CI incident — concurrent CSRF initialization

วันที่ตรวจสอบ: 2026-11-28 Asia/Bangkok. Branch `feature/matching-engine`, baseline `3214d0e98effeb1b4b6015fa797a7ac5f36a9e4f`, PR #1 targeting `main`. งานนี้แก้ test initialization และเพิ่ม diagnostics/regression; production application, business rules, database migrations, frontend และ global write guard ไม่เปลี่ยน

## เหตุการณ์และขอบเขตหลักฐาน

[Push run 46158313903](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46158313903) ผ่าน แต่ [PR run 46158688938 / job 141020906501](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46158688938/job/141020906501) ล้มที่ `AdminSafetyHttpIT.concurrentSuspensionsOfTwoOtherAdministratorsPreserveTheRemainingActor:85`: expected200/actual403. Connector ตรวจ artifact metadata แล้ว ทั้งสอง run อ้าง head SHA เดียวกันจริง ไม่ใช่ข้อสันนิษฐานจากชื่อ branch. PR run มี93 integration tests,1failure,0errors,0skips; ขั้น Python/schema ไม่ได้รันเพราะ build step failed. ดู `remote-ci-observed.json` และ sanitized `remote-failure-excerpt.txt`

CI เก่าไม่ได้เก็บ response body, traceId หรือ inner security exception ของ403 จึงไม่สามารถอ้าง retrospective trace ของ request นั้นได้. Test เดิมก่อนแก้รัน local หนึ่งครั้งผ่าน ซึ่งสอดคล้องกับ race ที่ขึ้นกับ interleaving แต่ไม่ใช่การ reproduce ด้วย natural scheduling. หลักฐานยืนยันกลไกมาจาก deterministic reproduction แยกต่อไปนี้

## Root cause ที่ reproduce และตรวจยืนยัน

1. `AccountController.login` เปลี่ยน session ID, บันทึก authenticated SecurityContext และ `csrf.saveToken(null, request, response)` เพื่อล้าง token ก่อน login
2. Test เดิมให้สอง virtual threads ใช้ session ของ actor เดียวกัน แล้ว `CoreHttpSupport.call()` ทำ GET CSRF ภายใน worker ก่อน POST แต่ละรายการ
3. ตรวจ bytecode ของ dependency ที่ใช้จริง Spring Security7.1.3: `RepositoryDeferredCsrfToken` ทำ load → ถ้า null generate → save; `HttpSessionCsrfTokenRepository` ใช้ session getAttribute/setAttribute โดยไม่มี atomic session-wide initialization ครอบทั้งสามขั้นตอน
4. Test-only `CsrfRaceProbe` ให้ทั้งสอง first GET โหลด null ก่อนทำงานต่อ และรอให้ทั้งสองบันทึก token เสร็จก่อนส่ง response. ยังคง delegate load/generate/save และ real CsrfFilter/AccessDeniedHandler เดิมทั้งหมด ไม่สร้าง token ปลอม ไม่เปลี่ยนผล authorization. Barrier บังคับ valid interleaving ไม่มี sleep หรือ retry
5. MockMvc/shared MockHttpSession และ HTTP/embedded Tomcat/cookie session จริง ให้ผลเหมือนกัน: absentLoads2, generatedRawTokens2, distinctRawTokensGenerated=true, POST statuses200/403. Denied request มี `InvalidCsrfTokenException`, authenticated=true, `ROLE_ADMINISTRATOR`; มีเพียง target ของ200ถูกเปลี่ยนสถานะ
6. Control ที่ initialize CSRF sequentially หลัง login ก่อนปล่อย workers: raw generation1, POST200/200 และ targetทั้งสองถูก suspend ทั้งใน MockMvc และ Tomcat จริง

ดังนั้นกลไก403ที่ reproduce อยู่ใน CSRF validation ก่อน ActiveAccountFilter/AuthorizationFilter/controller/domain mutation ไม่ใช่ MySQL lock failure, administrator policy rejection หรือ shared MockHttpSession เพียงอย่างเดียว. Policy failures ยังคง409 และ actor ที่ถูก suspend ยังคง401 ใน cross-suspension test. Authentication มีจริงใน negative response; transaction และ policy ตรวจต่อใน positive/concurrency regressions

หลักฐาน JSON ใน directory นี้เก็บเฉพาะ response allowlist (`code,message,fieldErrors,traceId,status,role,rowVersion`), X-Trace-Id, exception class, auth boolean/authorities และ counts. ไม่เก็บ CSRF values, passwords, cookies/session identifiers หรือ personal response fields. Raw tokens เปรียบเทียบใน memory เท่านั้นแล้วบันทึก boolean; masked response strings ต่างกันได้ตาม BREACH protection จึงไม่ใช้ string inequality เป็นหลักฐาน raw-token race. แนวทาง refresh หลัง authentication และ masked token อ้างอิง [Spring Security7.1.3 CSRF documentation](https://docs.spring.io/spring-security/reference/7.1/servlet/exploits/csrf.html)

## Before / after

Before — first-token GET อยู่ภายใน workers ที่แชร์ authenticated session:

```java
executor.submit(() -> { start.await(); return call("POST", pathA, Map.of(), session); });
executor.submit(() -> { start.await(); return call("POST", pathB, Map.of(), session); });
// call(...): var token = csrf(session); then perform POST
```

After — initialization เสร็จก่อน start latch; ทั้งสอง POST ยังเริ่มจาก latch เดียวกัน:

```java
var token = csrf(first.session());
var ready = new CountDownLatch(2);
var start = new CountDownLatch(1);
executor.submit(() -> { ready.countDown(); assertTrue(start.await(10, TimeUnit.SECONDS));
    return callWithCsrf("POST", pathA, Map.of(), first.session(), token); });
executor.submit(() -> { ready.countDown(); assertTrue(start.await(10, TimeUnit.SECONDS));
    return callWithCsrf("POST", pathB, Map.of(), first.session(), token); });
assertTrue(ready.await(10, TimeUnit.SECONDS));
start.countDown();
```

Helper ใหม่ไม่ GET token ใน worker. Cross-suspension เตรียม token ของแต่ละ actor ก่อน barrier เช่นกัน. Test เป้าหมายยังยืนยัน200ทั้งคู่, targetทั้งสอง SUSPENDED, actor ACTIVE, active count1 และ self-suspension409. Existing cross-suspension/booking concurrency coverage คงอยู่. Test-only Csrf record มี redacted toString; sanitized outcomes ถูกเก็บก่อน assertions และ CI upload แม้ test fail

เพิ่ม5 regression cases ใน `CsrfInitializationRaceIT`: forced first-read race บน MockMvc และ Tomcat, initialized positive controls ทั้งสองแบบ และ missing/invalid CSRF negative controls ที่ยัง403โดยไม่ mutate target. Expected403 ใน diagnostic/negative cases ไม่ใช่ successful suspension และไม่เปลี่ยน expected200 ของ test ที่เป็น blocker

## Reproducible verification

```sh
python3 scripts/backend.py -Dit.test=CsrfInitializationRaceIT verify
python3 scripts/repeat-admin-safety-test.py --iterations 20
python3 scripts/backend.py clean verify
python3 -m unittest discover -s tests -p 'test_demo_scripts.py' -v
python3 scripts/validate-contract-artifacts.py
```

Repetition script ใช้ exact failing method, independent Maven invocation/Testcontainers MySQL ต่อรอบ, real Spring Security/session, new fixtures ทุกครั้ง และกำหนด Failsafe/Surefire retry0. เก็บทุก iteration รวม failure โดยไม่ลองใหม่ ถ้ามี failure ใดสุดท้าย exit nonzero; ตรวจ XML ว่า exact method ถูก execute1ครั้งและ sanitized POST statuses200/200. Logs อยู่ ignored target; publish เฉพาะ sanitized summary

| Actual verification | Result |
|---|---|
| Original target before fix, natural scheduling |1 run PASS; ไม่ reproduce ด้วย natural scheduling รอบนี้ |
| Deterministic reproduction/control IT |5/5 PASS ทั้ง targeted และ final clean run; raw-token race มี200/403, initialized controls200/200, missing/invalid403ไม่มี mutation |
| Exact target repetition script |20/20 independent Maven/MySQL runs PASS; each exact method once, both POST200,0 failures/errors/skips/test retries; ไม่มี intermittent failure ใน20รอบนี้ |
| `python3 scripts/backend.py clean verify` |BUILD SUCCESS;73 unit/architecture +98 real MySQL integration =171;0 failures/errors/skips; packaged JAR และ JaCoCo gate PASS |
| Original test preservation |166/166 identitiesครบ;เพิ่ม5 diagnostic/control cases ไม่มีลบ/rename/disable |
| Existing concurrency |AdminSafetyHttpIT5/5, AdminHttpIT/BookingHttpIT/PersistenceFoundationIT และ suite อื่นทั้งหมด PASS; cross-suspension/self/last-active และ booking concurrency ยังถูกตรวจ |
| Python demo-script command |3/3 PASS;0 failures/errors/skips |
| Contract artifact command |60/60 PASS; public operations/DTOs/schemaไม่เปลี่ยน |
| JaCoCo all domain + entire matching |692/707 lines97.88%; domain482/488=98.77%, matching280/291=96.22%, ทุก scope >=80% (domain/matching subscopes overlap) |
| Protected files |356 existing production/frontend/UML/historical-report files byte-identical to3214d0e; all historical reports preserved |
| Scope/security |Production SecurityConfiguration/AccountController/ActiveAccountFilter/AdminService/SuspensionPolicy/TransactionalDomainWrites unchanged; no CSRF/auth/RBAC weakening, new test retry หรือ DB guard removal |

Actual final results บันทึกแล้วใน `verification-summary.json`, `test-summaries.json`, `repetition-summary.json`, `original-test-preservation.json`, `protected-file-preservation.json`, `contract-validation.json`, `jacoco.xml` และ `python-tests.txt`. `verified-source-sha256.json` ผูกหลักฐานกับ implementation/test/script inputs ที่ตรวจจริง. Reports เดิมทุก milestone และ phase5-independent-review เก็บไว้ตามเดิม

ระหว่างสร้าง diagnostic harness พบ compile ambiguity ของ Role import และ barrier state ค้างข้าม diagnostic cases ทำให้ setup GET500; แก้ explicit imports และ reset probe ก่อนแต่ละ case แล้วจึงได้ valid five-case reproduction. เหตุการณ์ development harness นี้ไม่ใช่ intermittent failure ของ20 target runs และไม่ถูกซ่อนเป็น retry

## Production / frontend implications และข้อจำกัด

Real Tomcat reproduction ยืนยันว่า client ที่ทำ first-time CSRF requests ของ session เดียวกันพร้อมกันอาจพบ403จริง. เป็น fail-closed availability issue ไม่ใช่ CSRF bypass. Approved flow ต้อง await token refresh หลัง login อยู่แล้ว; handoff17 ระบุ single-flight promise, clear old token, await authenticated GET หนึ่งรายการก่อน release concurrent writes, tokenอยู่ใน memory และ session-generation check เพื่อไม่รับ late response จาก sessionเก่า. ห้าม overlap login/logout กับ writes และห้าม blind retry mutations จาก generic403

ไม่เปลี่ยน production synchronization ใน patch นี้: เมื่อ bootstrap ตาม flow แล้ว positive controls ผ่านและ real security stack คงเดิม. หากต้องรองรับ arbitrary simultaneous first-token clients ในอนาคต ต้องพิจารณา atomic initialization ตาม session-store/deployment topology พร้อม tests แยก ไม่อ้างว่า server initialization ปัจจุบัน atomic. Frontend implementation ยังไม่ได้ตรวจหรือแก้; teammate ต้องนำ handoff ไปใช้และทดสอบใน Phase6 ที่ได้รับอนุมัติภายหลัง

20 iterations เป็น regression evidence ไม่ใช่ proof ว่าไม่มี race ทุกรูปแบบหรือ performance benchmark. No added test/request retry; global write guard และ existing transaction-retry policy เดิมไม่เปลี่ยน. Test-only denial observer ใช้ reflection กับ CsrfFilter ของ pinned7.1.3 จึงต้องทบทวนเมื่อ upgrade security dependency. Full-search latency/provider capacity ยังเป็น Phase7–8 verification; ไม่เรียก/load-test public OSRM. ผล local ไม่ใช่ผล remote CI ของ fix commit. ไม่มี deployment/merge/Phase6 ใน patch นี้

## Focused commit / PR plan

Commit บน feature/matching-engine: `fix: eliminate concurrent CSRF initialization race in admin safety tests` ใช้ได้เพราะ reproduce สาเหตุแล้ว. ตรวจ staged diff/ไม่มี secrets, baseline166 casesครบและ historical reportsไม่เปลี่ยนก่อน commit. PR#1 คง target main; หลัง owner push fix ให้รอทั้ง push/PR workflows สำเร็จบน exact new head SHA และตรวจ uploaded diagnostics/contracts/coverage ก่อนให้ reviewer review อีกครั้ง. ไม่ force push, ไม่ merge อัตโนมัติ และไม่สรุป remote blocker cleared จาก local results อย่างเดียว

รายชื่อไฟล์ทั้งหมดอยู่ `FILES.txt`; actual commit SHA ดู Git history หลังสร้าง commit เพื่อหลีกเลี่ยง self-referential commit hash ในรายงาน
