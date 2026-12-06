# Phase 9 — local verification and review handoff

วันที่2026-12-06 (Asia/Bangkok), branch `feature/phase9-deployment`, merged baseline `be561e3328d93a8aea602ac791f88c2e5d33a128`. Main Backend CI47621030434 PASS ตรวจจาก GitHub จริง. **Phase9 ยังไม่เสร็จครบ exit gate**: public deployment/HTTPS ถูก block และ2 High Caddy advisories ยังไม่ถูกยอมรับหรือแก้ยืนยัน. ไม่เริ่ม Phase10 และไม่ auto-merge.

## ผลที่ตรวจจริง

| Verification | Result / evidence |
|---|---|
| Backend full regression | 172 tests;0 failures/errors/skips, BUILD SUCCESS; `backend-regression.json` |
| Contract artifacts | 60/60; `contracts.txt` |
| Demo / Maven bootstrap scripts | 3 /9 tests PASS; historical reports preserved |
| Deployment operator safety | 13 tests PASS: private credentials, unsafe targets/principals, duplicate keys, weak quote key, real encryption roundtrip and authentication-before-SQL |
| Frontend | npm ci/lint/typecheck,11 unit tests, production build and generated API-type check PASS |
| Existing browser inventory | All16 cases PASS in real-backend mode, including4 public; public4 also PASS separately. Repository has12 real-only+4 public cases, not16 additional real-only cases. No test removed/skipped/retried. |
| Production assets browser | 9 cases PASS;0 skipped/flaky/unexpected; real HTTPS/HTTP APIs, no API interception. Default page:0 uncaught JS/CSP/mixed-content diagnostics. Bounded blank basemap prevents public OSM tile load. |
| Coverage | LINE domain98.77%, matching96.22%; both>=80%. Instruction coverage separately recorded97.48%/95.56%. |
| Docker / Compose | Three real built images; build-definition checks no warnings; normal/local/restore configuration validated. Non-root/readonly/cap-drop/resource limits. Only proxy loopback ports published. |
| Local HTTPS/security | Explicit local CA/hostname verification; Secure/HttpOnly/Lax cookies, session/CSRF rotation, missing/stale403, concurrent authorized201 writes, role403/ownership404, admin self409, no-store API and sensitive404 PASS. |
| Trusted proxy | Two real private-network client IPs: clientA60×403 then429, clientB403. Rotating spoofed Forwarded/X-Forwarded-* does not bypass60/IP/min. |
| Database/recovery | Fresh synthetic import, four unchanged Flyway migrations; separate DML/migration users; existing admin bootstrap does not reset password/status/phone. Encrypted backup/empty restore, integrity and authenticated read/write PASS, including hardened image. |
| Backup negative checks | Tampered ciphertext rejected before SQL; nonempty active target refused; source snapshot unchanged. |
| Rollback | Two actual immutable compatible image IDs, identical application JAR; candidate→previous healthy, DB counts/history retained. No volume deletion/schema rollback. |
| UML | 18 syntax checks and deployment17 render/visual review PASS with explicit headless mode; earlier non-headless exit134 recorded. |
| Protected baseline | 1,696 protected files byte-identical; authorized deployment UML17 exception only. All original Phase8 evidence retained. |

Full regression ran separately from image packaging; Docker `-DskipTests package` does not stand in for regression. Existing workflows/application/frontend/dependency lockfiles/migrations/formulas/security semantics are unchanged. New deployment workflow verifies operator guards/protected files/Compose/Docker definitions/redacted secrets and unchanged frontend browser regression, with read-only permissions and no deploy credentials or artifact publication. Exact-head GitHub results are recorded in PR checks/CI handoff; do not infer remote PASS from local results.

Remote first review head `0e0250e0381244c6a0b44a9aaae2c0deb4d3245b` ผ่านครบทั้ง push Backend47658748588 / Deployment47658748612 และ PR Backend47658817901 / Deployment47658817939, attempt1ทั้งหมด. Logsยืนยัน74unit+98integration=172,0failures/errors/skips,60contracts,11frontendunit,16browser. ดู [CI evidence](ci-evidence.json) และ [Draft PR #11](https://github.com/VWINDQ/Backhaul-Connect/pull/11). Final documentation-only commitตรวจcurrentheadแยกผ่านPRchecks; greenCIไม่ปิดpublichosting/securitygates.

## Hosting และ routing

Owner ไม่มี account/server และงบใหม่0THB จึงเตรียม isolated local FIXTURE demo พร้อม temporary tunnel ตาม authorized OptionD. Official cloudflared2026.12.0 archive checksum verified; provisioningที่2026-12-06T08:13:51Z ได้ **HTTP429 / [10000] Tunnelstore request failed**. Process exited;ไม่มี URL,ไม่มี automatic retry,ไม่มี cloud account/card/billing/domain purchase. Public NFR-12 **NOT_VERIFIED**; local CA ไม่ใช่ public trust. Permanent account/region/capacity/DNS/firewall/SSH ยังไม่ตรวจจริง. Current local stackอยู่ที่ loopback HTTPS9443 สำหรับ owner review เท่านั้น.

FIXTURE แสดง bannerชัดเจน, finite synthetic routes, unknown tupleตอบ503 ROUTING_UNAVAILABLEตาม API08,ไม่มี LIVE fallbackหรือreal-road/savingsclaim. Bounded local smoke ล่าสุด: BALANCED25.544ms, DISTANCE23.936ms, COST25.984ms;แต่ละครั้งevaluated5/eligible4/unavailable0/partialfalse. Unknown tuple503ใช้20.345ms. นี่คือ tiny deployment smoke ไม่ใช่ p95 benchmark/Phase8 rerun/public providercapacity. Public provider HTTP attempts0. ก่อนหน้ามี2 harness assertionsคาดpartial200ผิดสำหรับ all-unavailable;แก้ให้ตรงcontract503และเก็บfailureevidence ไม่แก้applicationหรือ retryเพื่อซ่อนผล.

## Security findings และข้อจำกัด

Trivy before→hardened High/Critical: backend0/0→0/0;proxy9/0→2/0;MySQL42/2→0/0. คง original scan reports. Docker-only hardening: pinned Alpine maintenance fixes, remove unused MySQL Shell/Python/root-onlygosu, keep required SQLite dependency chain with pinned maintenance fix. MySQL engine8.4.13.1,Java21,Spring Boot4.1.3,Caddy2.11.9 และ app dependenciesเดิม. Fresh initialization/restore/existing-volume/runtime/browsersตรวจหลังhardeningแล้ว.

Remaining2 HighในCaddy binary: go-jose/v3/CVE-2026-116587 และx/net/CVE-2026-78661. ไม่มี exploit/reachability conclusion,verifiedfixหรือ ownerwaiver. ต้อง independent review หรือverifiedvendor remediationก่อน unrestrictedpublicrelease. Npmมี1Lowdev-onlyminimatch11.0.9;ไม่แอบแก้lockfile. Medium/Low/Unknownทั้งหมดอยู่ในscanreports ไม่ suppress หรืออ้างvulnerability-free. ดู [security review](SECURITY-REVIEW.md) และ [risk register](RISKS.md).

Initial operator probeแสดงanonymousCSRF valueในtooloutputโดยไม่ตั้งใจ ไม่ได้พิมพ์sessionID/passwordหรือ commitค่า;discardcontextและแก้diagnosticsเป็นstatus/categoriesเท่านั้น. ไม่ทำซ้ำค่าดังกล่าวในรายงาน. Local security testsไม่แทน externalhostpenetrationtest. No public raw bodies/HAR/storage states/quotes/credentials.

## Recovery และทรัพยากร

First encrypted backup10,864bytes/1.252s;restore1.221s. Pre-hardening backup10,992bytes/1.243s;hardened empty-target restore1.245s. รายละเอียดtablecounts/Flyway/HMAC/checksumในtimestampedJSON. Actual restored authentication/read/writeและadminnon-resetตรวจแล้ว. Backups/keysอยู่privateignoredworkdirectory;**offsitebackupไม่verified**, daily/retentionpolicyเป็นข้อเสนอ ไม่มี paid scheduler. Volumeเก่าหรือfailedinitializationไม่ถูกลบ;หยุดเฉพาะacceptance8082/freshseed/restoreที่สร้างในงานนี้ ไม่แตะ8081/13327เดิม.

Bounded observationหลังrollback ณ 2026-12-06T14:01:35.383637+00:00: backend 305.5MiB / 1GiB (CPU0.18%), mysql 510.5MiB / 1GiB (CPU0.40%), proxy 24.09MiB / 128MiB (CPU0.00%). เป็นsnapshotบนsharedDockerDesktopARM64 ไม่ใช่peak/minimumcloudsizing/uptimeSLA. Startup/readiness/image sizes/connections/diskอยู่ในmonitor/release inventory. ไม่มี production availability percentageจากsmokeสั้นๆ.

## Commands และ artifacts

Actual commands: `python3 scripts/backend.py clean verify`; `python3 scripts/validate-contract-artifacts.py`; Python demo/bootstrap/deployment unittest discovery; frontend npm ci/lint/typecheck/test/build/OpenAPIcheck; all16 original browser cases+4 public separate; three Docker builds/buildchecks; Compose config/health; `deployment/scripts/security-smoke.py`, `proxy-trust-test.py`, `browser-smoke.py`, `backup.py`, `verify-database.py`, `verify-restore-runtime.py`, `backup-negative-checks.py`, `rollback-rehearsal.py`, `http-observations.py`, `monitor.py`, `verify-baseline.py`; pinned Trivy/Gitleaks; PlantUML headless18+render17. No hidden retries or public OSRM load.

See `release-manifest.json` for image IDs/build-source commits/config hashes/migrations; `cost-manifest.json` and dated hosting comparison for verified0 additionalcloudspend versus unknown TCO/paidfallback; `modified-files.json` for complete file list; `nfr-verification.json` for requirement-by-requirement tested scope; `docs/deployment/00–14` for owner authorization/runbooks/Thai manual/handoff. Private `.work` credentials/keys/dumps/browserrawlogs are deliberately absent from Git/public reports.

## Exit recommendation

ส่ง **Draft PR เพื่อ independent review ของ local deployment preparation**. ไม่อนุมัติPhase9ครบและไม่mergeอัตโนมัติ. Ownerต้องมี eligibleaccount/server หรืออนุมัติlaterproviderattemptหลังsecuritygateได้รับreview;ยืนยันcost/ownershipก่อนprovision. ต้อง actualpublicHTTPS/externalbrowser+securityreview/offsiteoperationaldecisionsก่อนexitตามscopeที่อนุมัติ. Safari/Edge/VoiceOverและhumanstudyยังไม่ตรวจในรอบนี้. P7-007paletteรอownerโดยไม่redesign. P8-001ACCEPTED_RESIDUAL_RISK/rootUNCONFIRMED/notFIXED,NFR03controlledlocalonly,NFR20WAIVED/humans0,failedJFRexportและunexecuteddiagnosticrerunsคงเดิมทั้งหมด. ไม่เริ่มPhase10.
