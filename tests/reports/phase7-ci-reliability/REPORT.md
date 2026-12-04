# Phase7 Final CI Recovery

สถานะรายงาน 2026-12-05 (Asia/Bangkok): local regression ผ่าน แต่ยังรอ exact fix commit CI, owner merge และ backend/frontend CI บน merged main จึง **ยังไม่ประกาศ Phase7 fully approved**. Branch `fix/phase7-ci-reliability` เริ่มจาก `b8ab33558f7eadb39029040cfc00e4777098347a` ซึ่งรวม PR#6 และ PR#7 แล้ว ไม่มี automatic merge, Phase8 experiments หรือ deployment

## เหตุการณ์และ root cause

[Frontend main run47379833563](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47379833563) สำเร็จ รวม16 real-backend browser cases. [Backend main run47379833621](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47379833621), job145204624934 ล้มเมื่อ Maven Central ตอบ429 สำหรับ `org.springframework.boot:spring-boot-starter-parent:pom:4.1.3` ก่อน compilation/tests. Existing resolver ลอง HTTP download ตาม bounded policy เดิมแล้วแต่ยังล้ม ไม่ใช่ observed application test failure. Sanitized log อยู่ `dependency-failure.json`; metadata อยู่ `incident.json`

ตรวจพบว่า `scripts/backend.py` กำหนด `-Dmaven.repo.local=.local-tools/m2` แต่ backend workflow cache เดิมเก็บเพียง Maven distribution ZIP ใน `.local-tools/maven-distributions`. Cache ของ `setup-java` ที่ default `.m2` จะไม่ตรง path นี้ ส่วน browser workflow เดิมไม่ได้ cache Maven ZIP หรือ dependencies เลย

## Focused change

- Backend verify และ frontend real-backend browser jobs cache `.local-tools/m2` โดยตรงด้วย action SHA เดิมที่ pin ไว้ แยกจาก distribution ZIP cache
- Key ผูก OS, architecture, Java21.0.13.1+2 และ hash ของ backend POMs, Maven settings, Wrapper properties และ `scripts/backend.py`. ไม่มี broad restore fallback ข้าม dependency configuration
- ใช้ primary suffix `verify` และ `browser` ต่างกัน แต่แต่ละฝั่ง restore อีกฝั่งได้เมื่อ configuration ตรงกัน. GitHub caches เปลี่ยน contents ของ key เดิมไม่ได้ จึงแยก primary keys เพื่อไม่ให้ browser build ที่มี dependencies น้อยกว่าขวาง full verification cache. [GitHub cache reference](https://docs.github.com/en/actions/reference/workflows-and-actions/dependency-caching)
- ทั้งสอง jobs ใช้ literal directory path `.local-tools/m2` เหมือนกันและ save เมื่อ job สำเร็จ. Settings, credentials, environment, test output และ build output อยู่นอก cache path นี้
- เพิ่ม distribution ZIP cache เดิมให้ browser job. `bootstrap-maven.py` ยังตรวจ unchanged SHA-256 รวม cache hits. SpringBoot4.1.3/Maven3.10.2/Java21/Wrapper3.3.4 และ Central-only mirror คงเดิม ไม่มี dependency-verification bypass, offline-only switch หรือ automatic test retry
- Frontend trigger ครอบคลุม branch นี้และ dependency configuration ที่กระทบ browser backend. ทุก test step ยังคงรันแม้ cache hit

Cache เป็น optimization ไม่รับประกันว่าจะไม่มี429: cold miss, eviction หรือ dependencies ที่ยังไม่มีต้องติดต่อ Central. GitHub จำกัด cache ตาม branch/default branch/PR ref; feature cache ไม่ได้ prime main โดยตรง. ต้องตรวจ cache restore/save จริงบน Actions และ merged main หลัง owner merge. [GitHub cache scope documentation](https://docs.github.com/en/actions/reference/workflows-and-actions/dependency-caching)

## Actual local validation

| Command | Result | Evidence |
|---|---|---|
| `python3 scripts/backend.py clean verify` | PASS172/172,0failures/errors/skipped;74unit+98MySQLIT | backend-regression.json |
| `python3 scripts/validate-contract-artifacts.py` | PASS60/60 | contract-validation.json |
| `python3 -m unittest discover -s tests -p 'test_demo_scripts.py' -v` | PASS3 | demo-scripts.txt |
| `python3 -m unittest discover -s tests -p 'test_maven_bootstrap.py' -v` | PASS9;localHTTP permission supplied | maven-bootstrap.txt |
| `npm ci` | PASS,audit0 | npm-ci.txt |
| `npm run lint`, `npm run typecheck`, `npm run test`, `npm run build` | PASS;11unit tests | verification-summary.json |
| `openapi-typescript ... --check` | PASS | verification-summary.json |
| `BACKHAUL_REAL_DEMO=1 ... playwright test --workers=1` | PASS16/16 with actual Chrome,real backend/MySQL/FIXTURE;0skip/retry | browser-regression.json |
| Parse workflows with installed `js-yaml`;compare cache paths/hash scope/bidirectional restores | PASS | verification-summary.json |

Fresh coverage: domain482/488=98.7705%,matching280/291=96.2199%;both>=80%. All172 original backend case identities preserved. Application source, frontend source, test source, POM, settings, Wrapper and lockfile unchanged;see `preservation.json`. No live routing/load experiment performed. Existing Zod PURE-comment and Node26 deprecation warnings remain nonblocking

## Approval and remaining work

P7-009 records this external dependency availability incident in the current Phase7 bug register. Previous Phase7 report payloads and CI failure evidence remain historical snapshots;current status overlays distinguish merged facts from old pre-merge records

P7-007 remains P3 and requires owner approval to reconcile older navy/teal documentation with merged black/yellow design guidance. This branch does not redesign frontend or silently change approved requirements. Existing actual Safari/Edge/manual VoiceOver/native zoom and cross-tab manual-reload limitations remain as documented

Required next gates: publish focused commit → verify its Push/PR backend+frontend checks and cache behavior → owner reviews/merges PR → verify exact merged main backend+frontend runs. A green feature branch alone does not close Phase7 final approval

## Publication evidence

Initialcommit083ff60:Pushbackend47383370797และfrontend47383370824success;backendlogยืนยันcolddependencycachemiss→172tests/contracts60PASS→cacheverifykeysave. ZIPcachehitยังตรวจchecksumตามbootstrapเดิม. PR8targetmainเปิดเป็นDraft. ปรับcachepathเป็นliteralเดียวให้ทั้งสองjobตรงกัน;finalheadCIและownermerge/mainchecksยังต้องตรวจแยก. Seeinitial-ci-evidence.json. No Phase7 full approval inferred from these branch checks.

## Cold-cache follow-up

Headbd1ff4a:backendPush47384247664และbackendPR47384264130ผ่าน172/60;frontendPR47384263978ผ่าน11unit/public4/realbrowser16. FrontendPush47384247440 browserbuildjob145220229944ล้มด้วยCentral429ตอนcoldcacheก่อนtests. หลังbackendverifycacheถูกsaveสั่งmanualrerunเฉพาะfailedbuildjobหนึ่งครั้งอย่างเปิดเผยเพื่อตรวจcompatibleverify→browserrestore;ไม่มีsource/test retrywrapperเพิ่ม. Originalattempt1และsanitizedcold-cache-incident.jsonคงอยู่. ผลrecovery/warmcacheต้องตรวจจากactualjoblogก่อนปิดbranchgate;mainยังรอownermerge.

## Verified branch recovery

Sourceheadbd1ff4a Pushbackend47384247664/PRbackend47384264130และPRfrontend47384263978success. Pushfrontend47384247440successในmanualnetworkrecoveryattempt2;initialattempt1ก่อนtestsยังเก็บไว้. Actualjob145226308620restoredependencykeyลงท้ายverifyจากbackendแล้ว16/16PASSและsavebrowserprimarykey. นี่เป็นactualcross-workflowcacheverification ไม่ใช่เพียงการอ่านYAML. Seebranch-ci-evidence.json/cold-cache-incident.json

Finalreportfollowupแก้เฉพาะevidence/status;ตรวจlatestPush/PRchecksของheadนั้นผ่านก่อนให้ownermergePR8. Currentmainb8ab335ยังไม่ได้fix;maincacheอาจcoldstartเพราะbranchscope. ยังไม่fullyapprovePhase7จนexactmergedmainbackendและfrontendCIผ่าน. P3paletteรอownerapprovalและไม่มีUIredesign
