# Backhaul Connect — Progress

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

## Historical Phase 8 initialization — 2026-12-06

PR9 merged into main `610d0496562c41f07895f02b23e6c12c85a12f94`; independently checked Backend Actions47551045034 completed/success on that exact head. Owner conditionally accepts Phase8 pending P8-001/NFR03. Focused branch `fix/phase8-final-verification`. Original120runs/30datasets/52000observations/18979allocations and all v3/v4/probe/regression history preserved. NFR20 WAIVEDforMVP, actualhumans0.

Frozen follow-up design: experiments/design/PHASE8-FINAL-VERIFICATION.md. Evaluation-only response-completion/exception observer and separate S1 trip-fixed sensitivity prepared; production/frontend/algorithms/security/workflows/UML unchanged. Premeasurement checks:17Python experimenttests, original22Java assertions,196sensitivity invariant pairs and normal/malformed/truncated/timeout observer controls PASS. Actual measurement and full regression pending; do not interpret readiness as incident closure. No Phase9/10/deploy/automaticmerge.

Older dated snapshots follow.

# NFR-20 owner waiver for MVP — 2026-12-05

ผู้ใช้อนุมัติชัดเจน “อนุมัติยกเว้น NFR-20 สำหรับ MVP”. บันทึก MVP-WAIVER-NFR-20-20261205 และ separate machine-readable approval overlay;NFR20=WAIVED เฉพาะMVP ไม่ใช่PASS. คงID/เกณฑ์เดิม>=80%และfrozenexperimentconfig/rawdata/testhistory. Actualhumans0,ไม่มีcompletionrate/questionnairescore/usabilityvalidation. เก็บstudykitเป็นoptionalfuturework. Humanstudyไม่ใช่mandatoryMVPgateอีกต่อไป

ปรับcurrentNFR/report/usabilityCLI/generator/figures12–14/README/PLAN/decisionoverlay/PRhandoffให้consistent;สำรองpre-waiverreportsและaffectedfiguresจากaf889ae9ใต้tests/reports/phase8/history. ไม่รันbenchmarkหรือbackend/frontendregressionซ้ำเพราะproduction/data/dependenciesไม่เปลี่ยน;ตรวจreportgeneration/waiverpolicy/JSON/hash consistencyแบบtargeted. Targetedexperimenttests14/14PASS;otherNFRrows/rawhashes/frozenconfig/applicationdiffunchanged;15figurepairsregeneratebyte-identically;affectedfigures12–14visuallyreviewed;linksPASS. ผลจริงในwaiver-validation.json

ยังไม่ประกาศPhase8fullyapproved: P8-001/NFR03readinessและindependentreviewยังopen. ไม่ยกเว้นperformance/business/securityrequirementsอื่น;ไม่push/merge/deployหรือเริ่มPhase9/10จากwaiverนี้. บันทึกด้านล่างเป็นhistoricalpre-waiverstate

# Phase8 automated evidence ready for independent review — 2026-12-05

ดำเนิน8.0–8.8ส่วนautomatedครบตามscope;ยังไม่ประกาศPhase8fullyapproved.30datasets/120completeprimaryruns/52000requestobservations/18979allocations. All90inputfilesregeneratedbyte-identically. ActualJava FF/productionpolicy/strategies/ranking/state reused;3forks1440measured/384warmups. No seed/weight/rule tuning afterresults

ActualownedMySQL1000trips/2000requests;fullsearch20/100/500each100samples(v3),1000v3N70includingonepartial+v4N100;allnegativeevidencepreserved.705normalmixedHTTPops+36supplementalfullsearches,20actualindependentShippersessions/observedpeak20,144contemporaneousintegritychecks0violations. FiniteFIXTURE110searches,concurrentaccept200/409/exactrelease/adminself409,pagination12scenarios,50persistedbookingstate/auditchain/ownershipchecksPASS. SeparateJFR5000comparisons0unavailabledoesnotresolvev3P8-001;no confirmedrootcauseorproductionfix

Complete `python3 experiments/run.py regression` PASS:backendcleanverify172(0failure/error/skip),contracts60,Python demo3/bootstrap9/experiment12,Javaevaluation22,UML18,frontendnpmci/lint/typecheck/unit11/build/generatedtypes/public4/fullrealbackend16(0unexpected/flaky/skip). Domain482/488=98.7705%,matching280/291=96.2199%. LatesttargetedexperimenttestsagainPASSafterreport/CLIvalidationupdates;noapplicationchangesrequiringanotherfullapplicationrun

`export`,`analyze`,`audit`,`nfr`,`charts`executedจริง.15PNG300dpi+15SVG inspected;all30figurefilesregeneratebyte-identically. Charts/reportretainconditionalcoverage/commonmatchedcomparisons,negativehypotheticalCO2,nullbaselines,smallN/JIT/placeholdergeography/controlledproviderlimits. Source/raw/chart/manifesthashes and23-sectionactualreportcreated. Privatecredentials/humanrawnotcommitted;no publicOSRM/tileload

NFR01/02/04/05/25PASSscoped;NFR03observedlatencytargetPASS(worstp954966.422ms)butfull-searchreadinessNOT_VERIFIEDpendingP8-001causal/providerreview;NFR20NOT_VERIFIED(actualhumans0,owneraskedpreparematerials). Thai studykitready. P7-007paletteownerdecision/externalLIVEcapacityremainlimits. No frontend/production/schema/security/guard/rule/UMLchanges;Phase9/10/deployment/mergeยังไม่ทำ. Focusedcommits/PRplanprepared;publicationrequiresownerdecision;Phase8approvalstillindependentreview/opengates

Actualevidence:docs22–24,tests/reports/phase8/REPORT.md/verification-summary.json/regression-summary.json/evidence-audit.json/chart-validation.json/dataset-reproduction.json/BUG-REGISTER.md andexperiments/results/analysis/charts. Historicalreports/snapshotsbelowpreserved

# Phase8.5 automated observations complete / 8.7 analysis — 2026-12-05

Actual1000/2000MySQLdataset verified. v4COMPLETE:1000candidate110searches(100measured)0partial/unavailable,RESTprimary100samples/endpoint,705normalHTTPoperationsat1/5/10/20clients0unexpectedfailures,80contemporaneousinvariants0violations. v3completed20/100/500each100samplesretained;onev3partial1000search999/unavailable1/causeUNCONFIRMEDstillopenP8-001 ไม่ลบfailure. finiteFIXTURE110searches/concurrentaccept200-409/exactrelease/selfsuspend409/pagination12scenariosPASS.50persistedbookingchains/ownership/coupledstates0mismatch

SeparateactualroutingadapterJFRprobe5000comparisons/10000localHTTPcalls0unavailable ไม่reproduceP8-001;handledinternalexceptioncountsไม่ใช่confirmedcause. Supplementalactualfullsearch1/5/10/20distinctsessions36searches:measuredpeak20operations,64additionalinvariants0violations. No production/frontend/schema/security/rules/UML changes;ไม่มีpublicproviderload

8.6Thai materialsพร้อม;actualhumans0/NFR20NOT_VERIFIEDตามownerresponse. 8.7export/seed-levelpairedanalysis/evidenceauditPASS:120runs/30datasets/52000requests/18979allocations;3forks1440measured384warmups;allinput/routehash/arithmetic/stateisolation/productiondiffchecksPASS. PreliminaryNFR01p95worst216.218ms,NFR02at500worstforkp953.855ms,NFR03observedlatencyworst4966.422ms(targetlatencyPASSแต่reliability/providerfindingยังNOT_VERIFIED);NFR04/05PASSscoped. Charts/finalregression/coverage/report8.8กำลังทำ;ไม่ประกาศPhase8approved

# Phase8.5 instrumentation recovery / 8.6 materials — 2026-12-05

Persisted fresh MySQL seed ผ่าน:1000trips/2000requests/20Carrier/20Shipper/Admin. HTTPv1FAILEDจากloginIPquota60/minute;แก้harnessarrivalpacing>=1.1sโดยไม่เปลี่ยนsecurity. HTTPv2ABORTEDอย่างเปิดเผยเพื่อแก้confirmeddiagnosticcolumns;20/100และpartial500observationsเก็บครบ. v3rerunทั้งแผนจากbusinessdataเดิม1000/2000ยังไม่ถูกแก้;correctedSQLและ8invariantsตรวจจริงผ่านก่อนรัน. v3ตอนนี้20/100/500scenariosครบ100measured+10warmupต่อscenario;1000/load/RESTยังรอexecution. ไม่มีhiddenretry/productionchange;ดูHTTP-WORKLOAD-DETAIL/PREFLIGHT-HISTORY/rawhistory

ผู้ใช้ยืนยันยังไม่มีhumanparticipants. 8.6เตรียมThai protocol/consent/U1–U7/custom7items/header-onlytemplates/privateimporterพร้อม. NFR20NOT_VERIFIED,actualparticipants0,ไม่มีfabricatedscore/rate/comment. Experimenttests12Python+22JavachecksPASSก่อนv3;analysis/export/charts/NFRยังไม่เรียกเก็บผลสุดท้ายจนv3จบ. ExistingPhase7acceptanceJARมี251productionclasses/resourcesSHA256ตรงbaselineปัจจุบัน. Fullregressionรอให้performancemeasurementจบก่อนเพื่อไม่ให้testloadรบกวนผล

# Phase8.4 primary runs complete — 2026-12-05

120/120 complete allocationruns,30distinctdatasets,52,000request observations;ทุก4strategies/datasetมีrouteSHA256เดียวกัน. Immutable raw results experiments/results/allocation-v1 (~5.8MB),source5031274,preserved95df961. ModeB3forks COMPLETE:1440measured+384warmups;20/100/500/1000enteringcandidates. ยังไม่สรุปผู้ชนะก่อน paired seed-level analysis. ไม่มี failed primary run หรือ hiddenretry

8.5เตรียม isolated MySQL/real services seed1000trips2000requests, controlledloopbackHTTP1ms/4concurrency/0retries,sessionCSRF/pacing/fullsearchcounts,load1/5/10/20 และpersistedinvariants. HTTP detail frozenก่อนวัด,ยังไม่เก็บfinalHTTP. ผู้ใช้ยืนยันยังไม่มีhumanparticipants:เตรียมprotocol/templates,NFR20NOT_VERIFIED;ไม่รอจนหยุดautomatedwork. ExternalLIVEcapacityไม่verified

# Phase8.1–8.3 harness ready — 2026-12-05

8.0 frozen commit5f8f037. Generator สร้าง30datasets/30distincthashes (รวม6200trips/13000requests) พร้อม canonical TSV/manifest/route recipe. Repeatability/invariants/no-overwrite3Python tests PASS; actual Java policy/strategy/ranking/state harness22 checks PASS (empty/ineligible/firsteligible/numericID/reserved/exactboundaries/A-B-C-D/DR07/independence). Impact ใช้ production ImpactCalculator โดยติดป้ายhypothetical allocation model ไม่ใช่งานส่งจริง. ModeB3forks/8warmups/30iterations/20-100-500-1000 candidates พร้อม GC counts/rotatedorder/volatileconsumer. ไม่มี application source/dependency changes. Preflight test-math error และ ResourceWarnings เก็บใน phase8/PREFLIGHT-HISTORY.md

ยังไม่เก็บ final measurements. ขั้นต่อไป commit harness แล้วรัน120primaryrunsและ3fork computation ตาม design โดยแยก output directories ไม่ overwrite. 8.5–8.8ยังรอ execution;NFR20/actualexternalLIVEยังNOT_VERIFIED

# Phase8.0 design freeze preparation — 2026-12-05

ผู้ใช้อนุมัติ Phase7 และเปิด Phase8.0–8.8 จาก exact merged main42de829c8b47567a5f317f235b9d1891902a2b29. Backend main47395096343 PASS172/60; frontend47395096317 attempt2 PASS11unit/public4/real16 หลัง manual rerun build job1ครั้งเนื่องจาก Central429ก่อนtests (ไม่ใช่testretry). PR8 mergeแล้ว;เก็บ historical evidence เดิมทั้งหมด

สร้าง feature/phase8-evaluation จากbaselineตรงตัว. ใช้6 local skills. เตรียม frozen design/config/seeds/environment/NFR/reproducibility/data dictionary ก่อน final measurement. เครื่องMac16,12 AppleM4 10cores RAM16GiB;Python numpy2.3.3/pandas2.3.3/scipy1.16.3/matplotlib3.10.7;Java/Maven/Boot pinsเดิม. ตอนนี้ยังไม่มีผลPhase8และยังไม่ประกาศNFRผ่าน. Phase9/10/deployment/mergeไม่อนุญาต;P3paletteรอowner. ขั้นต่อไป freezecommit แล้ว8.1–8.8ต่อเนื่อง;humanunavailableไม่หยุดautomatedwork

# Phase7 CI recovery branch verified — 2026-12-05

PR8(fix/phase7-ci-reliability)sourceheadbd1ff4aผ่านPush/PRbackendและfrontendCI. Backend172/60,frontend11unit/public4/realbackend16passed. ColdbrowserPushjobก่อนtestsพบCentral429;หลังbackendverifycacheถูกsaveสั่งmanualrerunเฉพาะfailedbuildjob1ครั้งอย่างเปิดเผย.Actualjob145226308620restoreverifykeyจากbackendและผ่าน16casesแล้วsavebrowserkey.No automatic test retries or source/test/version changes

Current mainยังbaselineb8ab335;ownermergePR8และexactmergedmainbackend/frontendchecksยังPENDING จึงไม่ประกาศPhase7fullyapproved. Final evidence-only followup CIต้องตรวจอีกครั้งก่อนhandoff.NoPhase8/deployment.P3paletteยังรอownerapproval.Evidence tests/reports/phase7-ci-reliability/branch-ci-evidence.json/cold-cache-incident.json

# Phase7 final CI recovery — 2026-12-05

Current main `b8ab33558f7eadb39029040cfc00e4777098347a` merged Backend PR6 and Frontend PR7. Frontend main run47379833563 PASS(public/unit/build and16realbackendbrowser);Backend main47379833621/job145204624934 failed resolving Boot parent4.1.3 from Maven Central with429 before compilation/tests. No application test failure observed in that run

Focused branchfix/phase7-ci-reliability caches actual `.local-tools/m2` in both backend/browser workflows,plusexisting SHA-verified Maven ZIP cache in browserjob. Compatiblekeyscope OS/arch/Java/POM/settings/Wrapper/backend.py;separateverify/browser primarykeys avoid immutable partial-browser cache blocking full verification cache. No versions/security/tests/source/UI redesign changed

Fresh local clean verify172/172,contracts60/60,frontend11unit and16browser(lint/typecheck/build/generatedtypes),Python demo3/bootstrap9 PASS;domain98.7705%,matching96.2199%. BranchCI/publication stillpending. Ownermergeandnewmergedmainbackend+frontendchecks required beforePhase7fullapproval. P7-007P3palette discrepancy remainsowner-approved-documentalignmentwork;noPhase8/deployment

Evidence:tests/reports/phase7-ci-reliability;historical reports below remain unchanged.

# Phase7 complete for independent review — 2026-12-04

Phase7.0–7.7 มี evidence-backed status ครบแล้ว: backend172/172(171เดิม+1),contracts60/60,domain98.7705%/matching96.2199%,frontend11unit tests และ latestremoteChromium16/16 ทั้งPush/PR ผ่าน;localChrome/Chromium/WebKitfull16/16ก่อนImpactfollow-upและaffectedImpactChrome/WebKit2/2หลังfixผ่าน ไม่มีhiddenretry/skip

Backendcode143f66eผ่านPush47346052406/PR47346253165.Frontendf1c3be0ผ่านFrontendPush47347948580/PR47347956218 และBackendPush47347948773/PR47347956363.InitialfrontendPR47346267493ล้ม15/16เพราะdefaultImpactperiodexcludesfreshdelivery;แก้explicitserver-boundedperiod+secondsinputโดยคงdefault/backend/rules/assertions;actualdiagnosticยืนยันทั้งdefault0และdefault1พร้อมfinal16PASS.No unresolvedP0/P1.

DraftPR#6/#7targetmainรอindependentreview ไม่merge.Mainยัง2be4b1e;newmainworkflowexecutionต้องรอownermerge.RecordsinREPORT/verification-summary/docs20–21 andci-evidence;historicalreportsunchanged.Finalfollowupcommitมีเฉพาะdocs/evidenceและต้องตรวจlatestPR6CIหลังpushอีกครั้ง.P3palettealignment,actualSafari/Edge/manualVoiceOver/nativezoomและcross-tabmanualreloadlimitsยังexplicit.Performance/usabilityPhase8,HTTPS/deploymentPhase9และPhase10ยังไม่เริ่ม

# Phase7.7 local gates PASS — remote CI pending (2026-12-04)

Final172/172backend(74unit/98IT),60/60contracts,Python3/9,PASS18UMLsyntax,domain98.7705%/matching96.2199%.Frontendcleaninstall/audit0,9unit/lint/types/buildPASS.FinalactualChrome16/16withnewvalidatedJAR;Chromium/WebKit16/16each0skip/retry.All171originalbackendand11originalbrowsercasespreserved.NewCIworkflowmain/OpenAPItriggersandfreshisolatedrealbackendbrowserjobprepared;publication/exactheadCIpending.NoP0/P1found;P3historicalpalettealignmentopen.Limits/docs/matrix/failurehistoryunderphase7.

# Phase7.6 matrix prepared — 2026-12-04

AC01–76 individually mapped in docs/21 plus machine-readable matrix;FR/BR/scenarios/backend/browser/freshtargetedevidence/limitations explicit. Freshremainingtests37unit+29IT PASS;new AC40 controlledHTTP700/720/20km casePASS(all9Osrm tests). Original171 preserved;fullsuiteexpected172 afterone acceptanceaddition. DT01–18 evidence reviewed;NFR01–05/20Phase8,HTTPSPhase9,actualSafari/Edge/VoiceOver/nativezoom unverified. No automaticall-browserACPASS claim. Phase7.7 cleanregression/coverage/CI now inprogress.

# Phase7.5 browser verification — 2026-12-04

WebKit26 full16/16 PASS0skip/retry after diagnosed local IPv4-literal navigation/runtime issue (use localhost) and documented macOS Option-Tab keyboard semantics. Chrome15/16 firstfull run;one new synthetic-label collision fixed and focused rerun1/1 PASS;final full Chrome gate remains7.7. CSS200% zoom/375-768-1440/map/focus screenshots inspected. ActualSafari27.2 notverified:RemoteAutomationdisabled;Edge notinstalled;manualVoiceOver/nativebrowserzoom notverified. Chromium fullrun pending. Phase7.6 matrix in progress;all failed/aborted runs recorded.

# Phase7.4 verified — 2026-12-04

43 real MySQL transaction/admin IT PASS0failure/error/skip:pending/accepted cancellation,exact capacity release,duplicates,reject/competingpending,concurrentaccept,pickup-vs-cancel,expiry,rollback,audit,administrator safety. Original2 actualChrome booking/Carrier journeys PASS. New UI-createdrequest→matching→quote→booking→accept→cancel/release/duplicate409→rebook→pickup→delivery→history→impact PASS after fixing new harness impact-selector errors (recorded). Evidence7.4. Phase7.5 now in progress.

# Phase7.3 verified — 2026-12-04

Real MySQL matching19/19, strategy/validation unit12/12, actual Chrome matching1/1 PASS. One bounded LIVE journey:exact comparison→submit→accept,6 real public Berlin OSRM calls200,minimum observed gap1.0908s,no retries/fallback;preacceptance geometry null,accepted295/611 coordinate points rendered by actual Chrome. Blank controlled basemap avoids automated public tile use. Not load/performance/truck-suitability evidence. Attribution links corrected on frontend branch;lint/typecheck/unit9 PASS. Evidence tests/reports/phase7/7.3. Phase7.4 now in progress;later gates pending.

# Project Progress

## Current status — Phase7 merged system acceptance (2026-12-04)

User approves Phase7 from exact merged main2be4b1e1dc93da38253ec524d2185d8ecf740b9a; Phase6 conditionally accepted, Phase0–5 approved. PR#4 frontend and PR#5 backend fixes are merged facts. Prior main Backend CI47292913000 passed, but prior results are historical and do not prove current full-stack acceptance. Backend branch fix/phase7-backend, frontend worktree/branch fix/phase7-frontend; no automatic merge or later-phase implementation.

7.0 PASS: clean exact baseline verified; Java21.0.13.1+2, Docker29.7.2/Compose5.4.0, Node26.0.0/npm11.12.1, actual Chrome158.0.8127.91 available. Fresh private synthetic instance on MySQL127.0.0.1:13327, real server8.4.13, FlywayV1–V4 success. Backend127.0.0.1:8081 (normal default8080 intentionally overridden for isolated demo) and Vite127.0.0.1:5174 proxy8081 health200. Actual Chrome verified unauthenticated protected-route redirect→login→Carrier workspace/authenticated profile200; screenshot inspected. No existing databases/credentials overwritten. Evidence tests/reports/phase7/7.0. npm ci passed; two transitive dependency advisories (cross-spawn critical/tar high) queued for Phase7.2 reachability/classification/remediation, not silently ignored or automatically updated.

7.1 PASS actual isolated HTTP: all42 operations exercised/request-response JSON Schema validated, served OpenAPI inventory/schemas match source (unordered required/enum/type normalized only), Bangkok-offset inputs return canonical UTC microseconds; numeric decimals/versions, leading-zero IDs, invalid enum and pagination rejected with safe errors. ACCOUNT_HAS_OPEN_WORK and INVALID_STATE verified separately. Generated frontend types had one stale description comment from PR#5; regenerated on frontend branch, no type/contract field changes, fresh comparison/typecheck PASS.

7.2 PASS scoped local security:13 real HTTP role/ownership/CSRF/quote/session cases;2 preserved real Chrome auth tests;2 new cross-tab/late-response browser tests;stored-input escaping browser case;real idle-expiry browser recovery on separate8082/5175 with test-only60s timeout, no browser-clock spoof. Frontend8/8 unit tests and lint PASS. Two dev-tool advisories remediated on frontend branch: cross-spawn7.1.2 and Tailwind4.1.18 patch cohort removing tar installer; audit0. Rejected incompatible tar8 override and new harness failures preserved in failure history; no original tests removed or assertions weakened. Cross-tab limitation: no automatic broadcast, stale writes403 once/no retry and explicit reload recovers current identity. Production HTTPS/manual screen-reader not claimed. 7.3 IN_PROGRESS matching/routing. Milestones7.4–7.7 pending actual execution; Phase8–10 not started. Full results/bugs/limitations tracked in tests/reports/phase7/REPORT.md and docs/20-SYSTEM-INTEGRATION.md.

## Historical backend follow-up snapshot (before Phase7)

## Current status — Backend follow-up for Draft PR#4 (2026-12-04)

Merged main baseline `2f42bf7def6490a4c8a113ccffccf4f511956878` includes the Phase5 CSRF fix through PR#3. Frontend Draft PR#4 head `a0da1a1c3ca502ac0339ab0abe37fe0f21a868ce` is separate teammate work. Frontend PR CI46862385970 passed. Backend PR CI46862385856 failed before compile/tests at quiet wget downloading Maven3.10.2; exact HTTP/network cause was not recorded. Same-head backend push46862376045 passed171 backend tests,3 Python tests,60 contracts and coverage; current cold ZIP download and pinned SHA-256 also succeeded. No evidence that a version downgrade is needed.

Owner explicitly authorizes this focused backend fix, commit and push on feature/matching-engine. Restore approved AC-71/docs08 `409 ACCOUNT_HAS_OPEN_WORK` for OPEN-trip OR Pending/Active-booking blockers; retain self/last-active Administrator `409 INVALID_STATE` and existing atomic write guard. Exact-code/no-write HTTP and domain assertions added, no frontend source changes. Separate Maven bootstrap/cache verifies the unchanged distribution SHA-256 and bounds retries to3 transient download attempts,1s/2s backoff; builds/tests are never retried automatically. Local exit PASS: all171 original backend tests (73 unit/architecture+98 MySQL),0 failures/errors/skips; bootstrap Python9/9 and demo3/3; contracts60/60; domain+matching692/707=97.88% (domain98.77%,matching96.22%). Real cold/cache-hit checks and affected UML syntax/SVG/PNG visual checks PASS. Initial run failed because Docker Desktop was stopped; its infrastructure-failure summary is preserved, then Docker readiness was verified before an explicit clean regression. Historical reports/frontend/migrations/write guard preserved. This is the local pre-publication snapshot; exact-new-head remote CI must be observed separately after the authorized push. Evidence: tests/reports/phase5-ci-admin-contract/REPORT.md. No main merge/deployment or later-phase implementation.

## Historical Phase5 blocking CI fix (2026-11-28)

Published independent-review patch: `3214d0e98effeb1b4b6015fa797a7ac5f36a9e4f` on feature/matching-engine, PR#1 targeting main. [Push Actions46158313903](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46158313903) passed; [PR Actions46158688938](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46158688938) failed at AdminSafetyHttpIT line85 (expected200/actual403,93 integration tests/1failure). Connector artifact metadata verifies both runs have this same head SHA. Phase5 remains blocked for merge pending fix verification and successful exact-new-head remote checks.

Confirmed mechanism: concurrent first CSRF GETs after login clears the old token can generate competing session tokens. Deterministic test-only repository rendezvous + original CsrfFilter/AccessDeniedHandler reproduces authenticated ROLE_ADMINISTRATOR/InvalidCsrfTokenException403 with both MockHttpSession and real Tomcat/MySQL; sequential post-login initialization gives200/200. Original CI lacks inner-exception diagnostics; do not claim a retrospective captured trace. Fix pre-acquires authenticated CSRF before readiness/start barriers and passes it to both concurrent POSTs. Target/actor/count/self-denial assertions are explicit; missing/invalid CSRF remains403 and existing security/domain/write guard is unchanged. Frontend single-flight initialization documented; production synchronization evaluated and deferred for arbitrary-bootstrap-client support, no frontend source change.

Final local verification: PASS — exact target20/20 independent Maven/MySQL iterations,0 failures and0 test retries; `python3 scripts/backend.py clean verify` passed73 unit/architecture +98 integration =171 tests,0 failures/errors/skips. All166 original identities preserved +5 diagnostic/control regressions. Python demo tests3/3 and contracts60/60 PASS. JaCoCo domain+matching692/707=97.88% (domain98.77%,matching96.22%); existing booking/admin concurrency tests PASS.356 protected production/frontend/UML/historical-report files byte-identical to baseline. Evidence/report: tests/reports/phase5-csrf-ci-incident/REPORT.md. Focused fix commit prepared after gates; remote fix CI not yet run/not pushed. No merge/Phase6/deployment; full-search latency/provider capacity remain Phase7–8 verification without public OSRM load tests.

## Phase5 independent-review verification snapshot (before publication)

Phase5 reviewed commit `87b8f29ea8b33cff97b3ca562161dcfbdc66f09e` is committed/pushed on feature/matching-engine. [Remote Actions46020869218](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/46020869218) completed successfully, including build/unit/MySQL/architecture and report upload; connector verified job140579888708 and artifact15208396687 associated with this exact head SHA. Independent-review fixes are COMPLETE with local gates PASS:166 backend tests (all157 originals +9 additions),3 Python tests,60 contract checks,692/707 domain+matching lines97.88%, all18 UML syntax checks and3 affected rendered/visual checks. Owner explicitly authorized agent commit/push on2026-11-28; publication/new-head CI is tracked in Git/Actions separately from this verification snapshot. User-approved extension prevents own/last ACTIVE Administrator suspension atomically. Actual isolated CLI/Compose seed passed and reseed was refused without overwrite; test containers stopped with own demo volume retained. Demo seed/handoff/exit evidence is recorded under tests/reports/phase5-independent-review; original milestone reports remain historical and unchanged.

Full-search latency/provider capacity: PENDING Phase7–8 with controlled/provisioned/permitted provider; no public OSRM load test or fabricated timings. No frontend edits/Phase6/deployment/merge.

## Phase5 historical milestone evidence (2026-11-27)

Phase 5 milestones 5.0–5.9 are authorized by the user's Phase 4 Review Approval & Phase 5 Authorization. Reviewed baseline: 6217dfc29c87543faaa6045806553a90eda11f24; clean working tree confirmed, branch feature/matching-engine created from that exact commit. Phase 4 approval is conditional on ISSUE-01 correction. Frontend belongs to a teammate; no frontend implementation changes, no independent shared contract changes. Phase 6, full Phase 8 experiments and deployment remain unauthorized.

| Phase 5 milestone | Current status | Evidence |
|---|---|---|
| 5.0 | COMPLETE: ISSUE-01, replay semantics, readable touched methods, native Compose selection, CI artifacts;53 unit +56 MySQL integration;51 contract checks passed | tests/reports/milestone-5.0/REPORT.md |
| 5.1 | COMPLETE: owned OPEN request, complete SQL-filtered/batched candidates, shared DD-08 schedule predicate;53 unit +61 MySQL tests;25-candidate bounded-query regression passed | tests/reports/milestone-5.1/REPORT.md |
| 5.2 | COMPLETE: bounded OSRM HTTP adapter + finite FIXTURE mode;61 unit +61 MySQL tests;51 contract checks; permitted LIVE Berlin smoke passed, generic car only | tests/reports/milestone-5.2/REPORT.md |
| 5.3 | COMPLETE: stateless polymorphic strategies, DECIMAL128/DR-07/unrounded ranking;66 unit +61 MySQL tests; domain+matching coverage98.7% | tests/reports/milestone-5.3/REPORT.md |
| 5.4 | COMPLETE — MatchingEngine orchestration, stale refresh and failure isolation | [report](tests/reports/milestone-5.4/REPORT.md) |
| 5.5 | COMPLETE — approved matching/route APIs, signed quotes, privacy/rate limits;53 contract checks | tests/reports/milestone-5.5/REPORT.md |
| 5.6 | COMPLETE — public quote→delivery with MySQL/FIXTURE/controlled HTTP and permitted LIVE journey passed | tests/reports/milestone-5.6/REPORT.md |
| 5.7 | COMPLETE — scoped Impact, V4 baselines, null/negative/source coverage; raw UTC calendar defect fixed;55 contract checks | tests/reports/milestone-5.7/REPORT.md |
| 5.8 | COMPLETE — dedicated Admin APIs/privacy; atomic suspend/reactivate and real MySQL races;60 contract checks | tests/reports/milestone-5.8/REPORT.md |
| 5.9 | COMPLETE —157 tests,60 contracts,97.86% domain/matching,18 UML syntax/7 renders, corrected LIVE raw UTC journey; frontend notified via authorized private channel | tests/reports/milestone-5.9/REPORT.md |

## Phase 4 historical verification

Phase 0–3, DR-07–12, DD-01–09 and sequential Phase 4 milestones were explicitly approved on 2026-11-27 Asia/Bangkok. Phase 4 is COMPLETE within its approved backend/test-double scope after milestone 4.8 exit validation; At the Phase4 exit, later phases were not yet authorized; Phase5 authorization/completion is recorded above. Phase6/deployment remain unauthorized.

| Milestone | Actual status | Evidence |
|---|---|---|
| 4.0 | COMPLETE: TC-01–12, privacy/DTO/arithmetic/time/version/quote/route schema contracts; unchanged original FR/NFR/BR/US/UC/AC rows and IDs; six custom skills restored/read; 18/18 UML syntax/render/visual checks | tests/reports/milestone-4.0/REPORT.md |
| 4.1 | COMPLETE: checksummed Wrapper/Maven 3.10.2, enforced Java 21, executable Boot 4.1.3 foundation, Compose/env/launcher/CI; build passed; initially no tests | tests/reports/milestone-4.1/REPORT.md |
| 4.2 | COMPLETE persistence foundation: V1 guard/core, V2 booking/events/active keys, transaction adapter; 2 unit + 11 real MySQL tests passed; feature JPA mappings validated with owning milestones | tests/reports/milestone-4.2/REPORT.md |
| 4.3 | COMPLETE: FR-01–04, AC-01–06/11; account/JPA/BCrypt/session/CSRF/RBAC/current-status/privacy/error/opt-in admin bootstrap; final run 31 unit + 20 real MySQL integration tests passed, no skips; current 9-class domain 89/89 lines | tests/reports/milestone-4.3/REPORT.md |
| 4.4 | COMPLETE core resource foundation: owner APIs/JPA/domain/revisions/DD-08 schedule; 40 unit + 27 real MySQL tests passed; current domain 100.0% lines; cross-booking guards and persisted expiry completed with 4.6/4.7 | tests/reports/milestone-4.4/REPORT.md |
| 4.5 | COMPLETE validation/ETA/cost/route contracts+codec/HMAC; 47 unit + 27 MySQL regression tests passed; current domain 100.0% lines; route metrics explicit doubles only | tests/reports/milestone-4.5/REPORT.md |
| 4.6 | COMPLETE Booking submit/review/cancel, immutable snapshots/privacy, guard/atomic events; 51 unit + 38 MySQL tests passed; concurrency/rollback/release-once; current domain 99.69% | tests/reports/milestone-4.6/REPORT.md |
| 4.7 | COMPLETE tracking/history/command+worker expiry; 53 unit + 46 MySQL tests passed; scheduled trigger retry/pickup-cancel/expiry-accept verified | tests/reports/milestone-4.7/REPORT.md |
| 4.8 | COMPLETE: final clean build, 53 unit/architecture + 49 real MySQL integration tests; 0 failures/errors/skips; domain 321/322 lines (99.69%); 32 API operations, 51 contract/privacy checks, 18 UML syntax/SVG checks; packaged JAR smoke passed; raw UTC audit regression fixed | tests/reports/milestone-4.8/REPORT.md |

Project-local ARM64 Temurin 21.0.13.1+2, Maven 3.10.2, PlantUML 1.2026.10 and static Graphviz 16.1.2 verified; existing system installations unchanged. Docker Desktop 29.7.2 linux/aarch64 and Compose 5.4.0 available. Pinned MySQL image tag 8.4.13.1 has ARM64 manifest and reports native server banner 8.4.13. Development MySQL Healthy, localhost:13306; tests use isolated containers. Initial download timeout/transitive-repository authentication warning resolved by successful retry/Central-only mirror.

Historical Phase4 verification distinguishes real MySQL/HTTP, mocks for transaction-retry/isolated unit cases, structural schema examples and not-yet-verified features. Matching, live routing/truck suitability, production HTTPS/load, UI/usability and analytics baselines remain unverified. No application code was generated before 4.0 contract gate completion. RTM: docs/13-PHASE4-TRACEABILITY.md.

Phase 4 exit: 102 tests passed, domain >=80% gate passed, RTM updated for all 44 Phase 4 AC targets. Real infrastructure, explicit routing doubles and unverified external/production/UI work are distinguished in milestone-4.8/REPORT.md. Exit review found a raw JDBC audit DATETIME timezone defect masked by API round-trip; explicit UTC LocalDateTime persistence and raw MySQL/microsecond history assertions now pass. Original 250 requirement rows and all identifier sets are preserved. Current implementation guide: docs/14-PHASE4-IMPLEMENTATION.md. No Phase 5 implementation, public quote endpoint, live OSRM, React, commit/push or deployment. Await separate user instruction/approval for the next phase.

Phase5 exit: complete and ready for independent review; frontend handoff sent through the authorized private channel with sending status cleared (read acknowledgment not claimed). The owner subsequently committed/pushed Phase5 as87b8f29 with passing remote run46020869218; main has not been merged by the agent. Per-file owner Git commands: tests/reports/milestone-5.9/GIT-COMMANDS.md. Stop before Phase6/Phase8/deployment.

Independent-review patch exit (2026-11-28): PASS local. Exact original157 identities/source files and historical reports preserved. Existing write guard/migrations/frontend unchanged. New self/last-active admin policy is an explicitly authorized extension, not an unnoticed old requirement. Actual final commands/results/limits/files: tests/reports/phase5-independent-review/REPORT.md; concrete owner staging/commit/push and main-target draft PR plan are prepared. New remote workflow (including Python/script/schema checks) must be verified against the published new head; no automatic merge/Phase6/deployment.

Publication authorization2026-11-28: owner explicitly requested agent commit and push on feature/matching-engine using the existing Git identity (VWINDQ). This supersedes earlier owner-self-commit instructions for this patch only. No PR creation, main merge or deployment is authorized by that request. Commit/CI identifiers are observable in Git/Actions after publication; prior verification reports remain evidence of their recorded runs.

## Phase 6 frontend authorization — 2026-11-28

ผู้ใช้อนุมัติ Phase 6 บน `feature/frontend` จาก baseline `2f42bf7def6490a4c8a113ccffccf4f511956878` ข้อนี้มีผลเหนือสถานะ Phase 6 ในบันทึกเดิม ให้ทำตาม milestone และ gate ที่ระบุใน [Phase 6 readiness](docs/ui/00-PHASE6-READINESS.md) Phase 7–10 รออนุมัติแยก

Milestone 6.0 readiness เสร็จและ 6.1 foundation พร้อมทดสอบ. Milestone 6.2 มี account UI, generated API types และ isolated CSRF tests ผลจริงและ blocker อยู่ใน [frontend checkpoint report](frontend/reports/phase6/REPORT.md).

2026-12-01: Windows demo ใช้ OpenJDK 21 และ MySQL 8.4 แบบแยกใน worktree. Health check ผ่าน และ real browser authentication/CSRF gate ผ่าน (รวม concurrent writes) ดูหลักฐานใน frontend/reports/phase6/REPORT.md

2026-12-01: Milestone 6.3 Carrier PG-04–08 implemented and verified against isolated real demo backend with FIXTURE routing. See [Carrier checkpoint](frontend/reports/phase6/carrier/REPORT.md). Milestone 6.4 not started.

2026-12-02: Milestone 6.4 Shipper PG-09–11 implemented. Playwright regression 8/8 with real demo backend and FIXTURE routing. See [Shipper checkpoint](frontend/reports/phase6/shipper/REPORT.md). Milestone 6.5 not started.

2026-12-02: Milestone 6.5 PG-12–14 implemented. Playwright Chrome regression 9/9 with real demo backend, including stale quote recovery, role privacy and full FIXTURE booking timeline. See [Booking checkpoint](frontend/reports/phase6/bookings/REPORT.md).

2026-12-02: Milestone 6.6 PG-15–17 implemented and verified on the local Spring Boot/MySQL demo. Chrome regression 11/11. See [Impact/Admin checkpoint](frontend/reports/phase6/impact-admin/REPORT.md).

2026-12-02: Milestone 6.7 refined responsive layouts, keyboard focus and map/matching fallback. PG-01–17 representative views checked at 375/768/1440 in Chrome. Demo regression 11/11. See [Responsive and accessibility checkpoint](frontend/reports/phase6/responsive-accessibility/REPORT.md).

2026-12-02: Phase 6 frontend handoff verified locally. Chrome with Spring Boot/MySQL FIXTURE 11/11, Vitest 7/7, lint/typecheck/build passed. Checked PG-01–17, 41 typed application operations plus health probe, and PENDING booking cancellation through the UI. See [Phase 6 completion report](frontend/reports/phase6/completion/REPORT.md). Phase 7–10 await separate approval.
