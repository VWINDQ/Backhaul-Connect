# Backhaul Connect

<!-- PHASE9-CURRENT -->
## Phase 9 — local preparation verified; public deployment BLOCKED (2026-12-06)

Baseline PR #10 / main `be561e3328d93a8aea602ac791f88c2e5d33a128`; Backend CI47621030434 PASS. Work on `feature/phase9-deployment`, budget0 THB. Owner has no cloud account/server and delegates free routing choice: explicit synthetic FIXTURE demo.

Local production containers, private persistent MySQL, HTTPS/session/CSRF/trusted-proxy checks, fresh synthetic import, encrypted backup/empty-target restore and compatible-image rollback are verified. Regression PASS:172 backend,60 contracts,11 frontend unit; all16 existing browser cases (including4 public) plus4 public separately;9 additional production-asset browser journeys. Domain LINE98.77% / matching96.22%. All historical Phase8 evidence and approved application/frontend source remain unchanged; only deployment UML17 is authorized to change.

Public deployment remains **BLOCKED**: accountless Quick Tunnel provisioning returned HTTP429 on2026-12-06; no public URL/trusted public HTTPS exists. Hardened proxy still has2 High dependency advisories awaiting independent review; no automatic waiver. No permanent VM, offsite backup, external LIVE scalability, public uptime or Phase9 full approval is claimed. NFR-20 remains WAIVED/humans0; P8 root cause UNCONFIRMED/notFIXED. No Phase10 or automatic merge. Actual evidence and owner actions: [Phase9 report](tests/reports/phase9/REPORT.md).

Review handoff: [Draft PR #11](https://github.com/VWINDQ/Backhaul-Connect/pull/11). First review head `0e0250e0381244c6a0b44a9aaae2c0deb4d3245b` passed push/PR Backend and Deployment preparation CI (four runs, attempt1); see `tests/reports/phase9/ci-evidence.json`. Final handoff commit checks are verified separately on current PR head. Public deployment and proxy-advisory gates remain open.
<!-- /PHASE9-CURRENT -->

<!-- PHASE8-FINAL-VERIFICATION -->
## Current Phase 8 owner acceptance — 2026-12-06

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

S1 sensitivity แยกเพิ่ม 120 runs / 30 datasets / 52,000 requests / 18,955 simulated allocations เก็บ primary 120 runs / 30 datasets / 52,000 requests / 18,979 allocations เดิมครบ พบ v1 baseline แปรตาม request ใน 6,200/6,200 trips. ตรวจ S1 ครบ 5,260,000 pairs ว่าตรึง original distance/duration ต่อ trip และคง signed increments/detours ทั้งสอง model ยังไม่ยืนยัน geographic/road validity.

ผล full regression ที่เก็บไว้ก่อน owner acceptance (dated logs) PASS: Backend 172, Frontend unit 11, real-backend browser 16 + public browser 4, contracts 60, UML 18 ไม่มี failures/errors/skips หรือ hidden retries ในรอบนี้ Coverage: domain 98.77% / matching 96.22%. ตรวจ protected files 345 รายการและ original raw evidence ว่าคงเดิม.

NFR-20 คง **WAIVED for MVP** ผู้เข้าร่วมจริง 0 คน ไม่มี usability PASS. JFR ของ diagnostic cohort ใหม่ export ไม่สำเร็จตอน shutdown จึงไม่มี class/stack evidence ส่วนนั้น แต่เก็บ callback counter snapshot ครบ แก้ future dumpOnExit และตรวจผ่าน lifecycle controls โดยไม่รัน cohort ซ้ำ External LIVE capacity/truck suitability และ P7-007 palette documentation ยังเป็นข้อจำกัด ไม่เริ่ม Phase 9/10, deploy หรือ automatic merge. Current public exports ใช้ symbolic paths; ระบุ paths ใน archive เก่าโดยคง historical evidence เดิม.

Actual report: [final verification](tests/reports/phase8-final-verification/REPORT.md)
<!-- /PHASE8-FINAL-VERIFICATION -->

## Historical snapshot — Phase 8 automated evidence ready (2026-12-05)

Phase 0–7 approved baseline: `42de829c8b47567a5f317f235b9d1891902a2b29` (PR8 merged). At that baseline backend main Actions47395096343 and frontend47395096317(attempt2) passed; the initial frontend build Central429/manual recovery remains historical evidence. Current evaluation branch: `feature/phase8-evaluation`.

Phase8 actual results: **30 reproducible datasets /120 complete allocation runs /52,000 request observations**;3JVMforks with1,440 recorded samples;actual isolated MySQL1,000trips/2,000requests;705 mixed-workload HTTP operations plus36 concurrent full searches with20independent sessions/observedpeak20. Normal workloads had0unexpectedfailures;144contemporaneous integritychecks plus supplementary audits found0violations.15PNG/SVG figure pairs regenerate byte-identically.

Final local regression:172backend,11frontendunit,4public/16fullreal-backendbrowser,60contracts,Python demo3/bootstrap9/experiment12,22Javaevaluationassertions,18UMLchecks PASS;domain98.77%/matching96.22%coverage. No production/frontend/schema/security/rules changes or publicproviderload. Owner-waiver reporting update:targetedexperimenttests14PASS;originalfullregressionreports retained,not rerun.

**Phase8 is not unconditionally approved.** NFR01/02/04/05/25 PASS within the declared local scope. NFR03 latency target was observed passing (worstp95~4.97s), but a preserved999/1000partial response has an unconfirmed cause (P8-001), so full-search readiness remains NOT_VERIFIED. NFR20 **WAIVED for MVP** by explicit owner approval2026-12-05;actualparticipants0,no usabilityPASS. Humanstudy is no longer a mandatory MVP exit gate;optional studykit/history retained. ExternalLIVEcapacity andP7-007palette documentation approval remain explicit limitations.

See [actual report](docs/23-PERFORMANCE-EVALUATION.md),[NFR matrix](tests/reports/phase8/nfr-evaluation.json),[design](docs/22-EXPERIMENTAL-DESIGN.md),[usability materials](docs/24-USABILITY-EVALUATION.md),[reproduction commands](experiments/design/REPRODUCIBILITY.md) and [PR plan](tests/reports/phase8/PR-PLAN.md). Independent owner review required;no automaticmerge/Phase9/10/deployment. Older status sections below are historical snapshots.

## Historical Phase7 snapshot before PR8 merge (preserved)

สถานะล่าสุด 2026-12-05: main `b8ab33558f7eadb39029040cfc00e4777098347a` รวม Phase7 Backend PR#6 และ Frontend PR#7 แล้ว [Frontend main CI47379833563](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47379833563) ผ่าน รวม16 real-backend browser cases แต่ [Backend main CI47379833621](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47379833621) ล้มก่อน compilation/tests เพราะ Maven Central HTTP429 ขณะโหลด parent POM ไม่ใช่ observed application test failure. กำลังแก้เฉพาะ cache/CI บน `fix/phase7-ci-reliability`; **Phase7 ยังไม่ fully approved** จน owner merge fix และตรวจทั้ง backend/frontend checks บน merged main ผ่าน ดู [CI recovery report](tests/reports/phase7-ci-reliability/REPORT.md)

Local Phase7: backend172/172 (171เดิม+AC40เพิ่ม1),contracts60/60,domain98.77%/matching96.22%,frontend11unit tests/build/lint/types ผ่าน ActualChrome/Chromium/WebKit full16/16 ก่อน Impact follow-up;เฉพาะ Impact ที่เปลี่ยนผ่าน Chrome/WebKit2/2 และ latest remote Chromium16/16 ผ่านทั้งPush/PR ไม่มีskip/retry. API42operations,realMySQL concurrency/rollback และ boundedLIVE geometry6callsผ่าน;ไม่ใช่ performance/capacity/real-world savings evidence ดู [System integration](docs/20-SYSTEM-INTEGRATION.md),[AC01–76 matrix](docs/21-SYSTEM-ACCEPTANCE-TRACEABILITY.md),[actual report](tests/reports/phase7/REPORT.md)

ข้อจำกัด:actualSafariยังปิดRemoteAutomation,Edgeไม่ติดตั้ง,manualscreenreader/nativebrowserzoomไม่ได้ตรวจ;cross-tab stale write failclosed403แล้วreloadเพื่อrecover. Formalperformance/usabilityอยู่Phase8,HTTPS/deploymentPhase9และPhase10ยังไม่ได้รับอนุญาต ไม่ load-test publicOSRM

## Maven dependency cache / CI recovery

`scripts/backend.py` ใช้ `.local-tools/m2` จึง cache directory นี้โดยตรง ส่วน Maven ZIP cache `.local-tools/maven-distributions` แยกและยังตรวจ pinned SHA-256 ทุกครั้ง. Backend verify และ frontend real-backend browser ใช้ compatible keys ที่ผูก OS/architecture/Java21.0.13.1+2 และ hash ของ POM/settings/Wrapper/runner;แยก suffix verify/browser และ restore กันได้โดยไม่ reuse คนละconfiguration. ไม่ cache credentials/settings/env/build outputs และไม่ใช้ cache hit เพื่อข้าม tests. Cache miss/eviction ยังต้องติดต่อ Maven Central;branch scopes หมายความว่า main อาจเริ่ม cold cache หลัง owner merge. ไม่มี test retry/version downgrade/mirror เปลี่ยน

P3 palette discrepancy P7-007 ยังรอ owner approval: old navy/teal guidance ต่างจาก merged black/yellow UI. ไม่มีการ redesign frontend ใน fix นี้

## Phase7 reproducible local acceptance

ใช้ fresh private synthetic environment และ unused loopback DB portตาม [demo setup](docs/18-SYNTHETIC-DEMO.md);ไม่ reset DB หรือเขียนทับ credentials. สร้าง `.env.demo` ใน checkout ที่มีfrontendfix,เปิดCompose/seedตาม guide แล้ว buildJAR หากใช้หลายworktreesให้ส่งprivateenvผ่านlocal filesystemอย่างระวังและรักษา0600/ignored;ห้ามcommit

```sh
python3 scripts/backend.py -DskipTests package dependency:build-classpath -Dmdep.outputFile=target/demo-classpath.txt -DincludeScope=runtime
python3 scripts/init-demo-env.py

docker compose --env-file .env.demo -f compose.demo.yaml up -d --wait mysql
python3 scripts/seed-synthetic-demo.py
python3 frontend/scripts/run-acceptance-backend.py --env-file .env.demo
```

ในอีกterminal (backend8081;normalbackenddefault8080) รันจากfrontend:

```sh
npm ci
npm run lint
npm run typecheck
npm run test
npm run build
node node_modules/openapi-typescript/bin/cli.js ../backend/src/main/resources/openapi/phase5.json -o src/api/generated/phase5.ts --check
npx playwright install chromium webkit
BACKHAUL_REAL_DEMO=1 npm run test:e2e -- --workers=1
BACKHAUL_REAL_DEMO=1 BACKHAUL_BROWSER_ENGINE=webkit npm run test:e2e -- --workers=1
```

ActualChromeเพิ่ม `BACKHAUL_BROWSER_EXECUTABLE='/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'`. macOSWebKitใช้localhostและOption-Tabตามplatform;Chrome/Chromiumใช้127.0.0.1. Controlledblankbasemapหลีกเลี่ยงautomatedpublictileloads แต่API/routegeometryยังจริง ส่วนLIVEsmokeเป็นmanual-reviewed boundedprobeแยก ไม่อยู่default/CI suite และห้ามรันซ้ำอัตโนมัติ

ถ้าจะ clean build ขณะมีbackendรันจากtargetJARให้หยุดเฉพาะprocessของตนก่อน หรือcopyJARไปprivate runtimeแล้วใช้`--jar`ก่อนclean ห้ามลบvolumeเพื่อให้testsผ่าน Completebackend regression/Python/schema/UMLcommandsและผลจริงอยู่Phase7report

## Historical status before Phase7 (preserved)


สถานะ2026-12-04: main `2f42bf7` รวม Phase5 และ CSRF fix จาก PR#3 แล้ว; Frontend Draft PR#4 เป็นงาน teammate บน `feature/frontend`. Backend follow-up บน `feature/matching-engine` แก้ Maven bootstrap reliability และคืน AC-71 error code ให้ตรง approved contract (`ACCOUNT_HAS_OPEN_WORK` สำหรับงานค้าง; `INVALID_STATE` สำหรับ self/last-active Administrator). ดู actual verification ใน [PROGRESS.md](PROGRESS.md) และ [follow-up report](tests/reports/phase5-ci-admin-contract/REPORT.md). ยังไม่มี automatic merge หรือ deployment

ข้อความต่อไปนี้เก็บสถานะก่อน merge เป็น historical context:

Backend ตาม Phase0–3 approved baseline; Phase4/5 implemented บน `feature/matching-engine`. Independent-review patch [`3214d0e98effeb1b4b6015fa797a7ac5f36a9e4f`](https://github.com/VWINDQ/Backhaul-Connect/commit/3214d0e98effeb1b4b6015fa797a7ac5f36a9e4f) มี [Push CI46158313903 ผ่าน](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46158313903) แต่ [PR#1 CI46158688938 ล้ม](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46158688938) บน head เดียวกันที่ concurrent administrator test ได้403. Phase5 ยังเป็น merge blocker จน fix และ exact-new-head remote checks ผ่าน; การแก้ CSRF initialization และ actual local results อยู่ [incident report](tests/reports/phase5-csrf-ci-incident/REPORT.md) และ [PROGRESS.md](PROGRESS.md). Historical reviewed87b8f29/run46020869218 และ166-test reportยังเก็บไว้. Frontend เป็นงาน teammate; ยังไม่เริ่ม Phase6/deployment/merge

CSRF fix ผ่าน local target20/20 รอบโดยไม่มี retry; clean backend171/171 tests (166เดิมครบ+5ใหม่), Python3/3, contracts60/60 และ domain/matching coverage97.88%. ผลนี้ยังไม่ใช่ remote CI ของ fix commit; production security/business write guard และ frontend source คงเดิม

เริ่มอ่าน AGENTS.md, PLAN.md, PROGRESS.md และ docs/11-DECISIONS.md ก่อนแก้ไขโครงการ Original FR/NFR/BR/US/UC/AC ยังคงเป็น baseline; docs/12-PHASE4-CONTRACTS.md อธิบาย technical clarifications, privacy matrix และ transaction outcomes

## Local setup

ใช้ native Java 21, Python 3, Docker Desktop/Engine และ Docker Compose ไม่ต้องติดตั้ง Maven แยก เพราะมี Maven Wrapper พร้อม pinned distribution/checksum ใน backend/

```sh
python3 scripts/init-local-env.py
python3 scripts/bootstrap-maven.py
docker compose config --quiet
docker compose up -d --wait mysql
python3 scripts/backend.py clean verify
python3 scripts/validate-contract-artifacts.py
```

`init-local-env.py` สร้าง random database credentials และ quote secret ใน ignored `.env` ครั้งเดียวและไม่เขียนทับไฟล์เดิม `backend.py` อ่าน `.env` โดยไม่ shell-eval; ใช้ JAVA_HOME ที่กำหนดไว้ก่อน หรือ project-local Java 21 บนเครื่องนี้ Build enforces Java 21 และ Maven 3.10.2; dependency mirror ใช้ Maven Central พร้อม local caches ใน ignored `.local-tools/`

`validate-contract-artifacts.py` ใช้ Python `jsonschema` (local verification ใช้ 4.25.1) เพื่อตรวจ artifacts ที่ Maven tests สร้างจริง ไม่สร้างผลทดสอบขึ้นเอง หากยังไม่มี package ให้ติดตั้งใน project-local virtual environment; Python schema validation แยกจาก Maven build

`bootstrap-maven.py` อ่าน URL/SHA-256 จาก Wrapper properties เดิม, cache verified ZIP ใน ignored `.local-tools/maven-distributions` และติดตั้งลง Wrapper cache ของ version/URL นั้นเท่านั้น. ตรวจ SHA-256 ทุก cache hit; checksum mismatch/404 failทันที. Retry เฉพาะ download ที่เป็น408/429/5xx/network สูงสุด3 attempts พร้อม bounded backoff1s/2s. `backend.py clean verify` รันครั้งเดียวตามเดิม ไม่ wrap tests ด้วย retry. CI cache key ผูกกับ OS/architecture/Wrapper properties และ cache เฉพาะ distribution ZIP; ไม่เก็บ credentials/env/test sessions

MySQL development bind เฉพาะ localhost:13306; ใช้ image digest ที่ pin ไว้และ named volume คงข้อมูล Tests ใช้ isolated Testcontainers MySQL จริง ไม่ใช้ H2 ไม่ต้องลบ development volume เพื่อทดสอบ

## Run backend locally

```sh
python3 scripts/backend.py spring-boot:run
```

เรียก `GET /api/v1/auth/csrf` เพื่อรับ session cookie และ header/token; ส่ง CSRF header สำหรับ register/login/logout และทุก write command หลัง login ให้ await CSRF ใหม่ผ่าน single-flight initialization ให้เสร็จก่อนปล่อย concurrent writes เพราะ token เดิมถูกยกเลิก ห้ามแต่ละ worker ขอ first token พร้อมกัน ดูรายละเอียดใน frontend handoff. Session cookie เป็น HttpOnly/SameSite=Lax; local HTTP ใช้ BACKHAUL_COOKIE_SECURE=false ส่วน HTTPS environment ต้องตั้ง true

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

ไม่มี credentials ใน source control; ไม่ commit `.env`, `.local-tools` หรือ backend/target Historical Phase5 reviewed87b8f29/run46020869218 ผ่าน; independent-review3214d0e ผ่าน push46158313903 แต่ล้ม PR46158688938 จึงต้องตรวจ CI ของ CSRF fix บน exact new head แยกอีกครั้ง ไม่มี deployment ผล local tests ไม่ใช่หลักฐาน production load/HTTPS; permitted LIVE routing มีหลักฐานแยกตาม milestone

## Backend collaboration / Phase 5

Current reviewed Phase5 baseline: 87b8f29ea8b33cff97b3ca562161dcfbdc66f09e. Phase4 baseline6217dfc retained in historical reports. Use feature/matching-engine for backend work; preserve frontend teammate files and existing shared DTO fields. Compose uses the same pinned multi-architecture MySQL OCI index without forcing ARM64; Docker selects native ARM64/AMD64. Registry manifest compatibility is checked separately from actually running a teammate's machine.

Touched Java methods use explicit steps/four-space indentation. A project-wide formatter remains deferred to a focused formatting-only change; do not combine broad reformatting with functional review fixes. Existing global business write guard remains unchanged. CI is configured to upload Surefire/Failsafe/JaCoCo/API artifacts even on failure; execution evidence belongs to the specific remote commit/run, not inferred from YAML.

Phase5 พบและแก้ Thai calendar JDBC bug ด้วย ISO UTC Instant adapter; raw MySQL regression อยู่ UtcPersistenceIT Local development DB ไม่มีข้อมูลเดิมที่ได้รับผล ไม่ auto-repair ข้อมูลระบบอื่น ดู docs/15-PHASE5-IMPLEMENTATION.md ก่อน upgrade dependencies หรือย้ายข้อมูล


## Synthetic demo และ independent-review fixes

Admin suspend ปฏิเสธ409 หากเป็นบัญชีตนเองหรือ last ACTIVE Administrator โดยอ่าน actor/target/count ใน global write guard เดิม พร้อม BR54 work blockers. ดู Decision Log/API handoff สำหรับ authorized extension; ไม่มีการเปลี่ยน DTO fields.

Explicit local demo เท่านั้น: `python3 scripts/init-demo-env.py` สร้าง ignored `.env.demo` ด้วย random credentials/0600 จากนั้นใช้ `compose.demo.yaml` และ `scripts/seed-synthetic-demo.py` ตาม [demo guide](docs/18-SYNTHETIC-DEMO.md). Seed ปฏิเสธ remote/production/nonempty schema ก่อน Flyway; ไม่ reset ข้อมูลและไม่รันอัตโนมัติ ใช้ finite FIXTURE และ future-relative dates ไม่มี public OSRM calls.

Full-search latency/provider capacity เป็น verification งาน Phase7–8 ที่ยังไม่ทำ: ต้องแยก complete search time/routing queue/network/computation และใช้ permitted provisioned provider ห้าม load-test public OSRM. ไม่มีผล performance ใหม่ที่อ้างขึ้นเอง

รายงาน review fixes: [actual verification](tests/reports/phase5-independent-review/REPORT.md); [commit/PR plan targeting main](docs/19-PHASE5-REVIEW-PR-PLAN.md). Historical milestone reports คงเดิมทั้งหมด และทั้ง157 testsเดิมยังอยู่ครบ

## Phase 6 frontend

งานพัฒนา frontend อยู่ใน `frontend/` บน branch `feature/frontend` ดูวิธีติดตั้งและรันใน [Frontend README](frontend/README.md) และผลตรวจล่าสุดใน [Phase 6 checkpoint](frontend/reports/phase6/REPORT.md)
