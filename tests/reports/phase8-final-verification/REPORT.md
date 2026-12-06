# Phase 8 independent review — final verification report (2026-12-06)

บันทึก owner acceptance สำหรับ MVP แล้ว โดยยังคง original root cause UNCONFIRMED และไม่จัด underlying incident เป็น FIXED. Independent GitHub review และ final merge approval ยังจำเป็น.

## 1. Merged baseline and independent review

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

Independent review ยืนยัน120completeallocationexperiments/30deterministicdatasets/identicalpairedhashes/52000requestobservations/18979simulatedallocations/actualproductionJava reuse. [Remote baseline evidence](merged-baseline-ci.json) แยกจาก local follow-up; owner อนุมัติ publication แล้ว ตรวจ exact pushed commit CI และบันทึกผลใน GitHub PR/ final handoff โดยไม่อนุมานผลจาก local tests.

## 2. P8-001 causal findings

Root cause **UNCONFIRMED**. [Causal review](CAUSAL-REVIEW.md) แสดง original410searches/296400provider200logs, สมมติฐานtransport/EOF/parsing/deadline/pacing/queue/dataset/exceptionhandling และข้อจำกัดย้อนหลัง. Provider HTTP200/write ไม่ยืนยันclient completion. เวลา fullsearch4.97s ไม่ใช่หลักฐาน per-fetch5s timeout. ไม่มีหลักฐานให้เปลี่ยน production algorithm/security/guard/dependency version.

Evaluation-only observer ใช้ actual adapter/HttpClient/future/limited subscriber เดิม;เพิ่ม callback counters และพยายามเก็บ privateJFR แบบไม่export messages/headers/URI/body/credentials/session/CSRF/signedquotes. Fault controls normal/malformed/truncated/timeout ให้ผลเดิมถูกต้อง;ไม่รวมกับ workloadปกติและไม่ใช่ proof ของ root causeเดิม. [TCP environment](transport-environment.json) เป็น global read-only observation ระหว่างcohortB; countersส่วนใหญ่0แม้มีtraffic จึงไม่ใช่หลักฐานว่าไม่มี network errors หรือว่า ephemeral ports เป็นสาเหตุ.

**Instrumentation limitation:** JFR exportของcohortนี้หายจากshutdown IllegalStateException;ไม่มีclass/stackresultsใหม่ให้ตีความ. [Instrumentation incident](instrumentation-incident.json) และ recovered finalsnapshotบันทึก110000completedcomparisons/220000successfulclientfuturesและbodycompletions/80960000receivedbytesตรงกับprovidertotal; bodyerror/lengthmismatch/HTTPerror/unavailableทั้งหมด0 จึงไม่มีsurfacedparse/routevalidationfailure. Customstop/dump hook raceทำซ้ำได้ในlifecycle-onlycontrol;แบบdestination+dumpOnExitอ่านmarkerได้จริง. ไม่retryหรือแทนที่cohort;ไม่ได้ใช้instrumentationbugนี้อธิบายP8-001. Historical5000comparisonJFRprobeเดิมยังอยู่.

## 3. NFR-03 measurements and status

| Cohort | MeasuredN | p50 ms | p95 ms | p99 ms | Partial / all110 | Providercalls / all110 | NFRtiming |
|---|---|---|---|---|---|---|---|
| closure-http-a | 100 | 4622.987 | 4689.937 | 4720.709 | 0 | 220000 | uninstrumented |
| closure-http-b | 100 | 4039.259 | 4714.547 | 4803.313 | 0 | 220000 | uninstrumented |
| closure-http-diagnostic | 100 | 4164.474 | 4740.200 | 4779.728 | 0 | 220000 | excluded: observer/JFR |

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

แต่ละsearch ตรวจeligible/unavailable/returned/partial/providerattemptsจริง โดยไม่truncate. Quantilesใช้linearinterpolation;แยก10warmupsออกจาก100measuredในแต่ละcohort. Raw counts/latencies, sourcecommit,providerbodyhashes,HTTPstatus/trace และ environment อยู่ใน [NFR03follow-up](nfr03-follow-up.json) และ experiments/results/closure-http-*. ก่อน/หลังแต่ละcohortตรวจ16persistedinvariants; countsและviolationsดูraw integrity.csv. Provider1ms/HTTP1.0/Content-Length และ adapterconnect2000/request5000/comparison15000/queue1000ms/concurrency4/mininterval0/retries0/2MB เท่าเดิม. Actual local MacM4/16GiB/JDK21.0.13.1+2/heap512MiB–2GiB/MySQLpinneddigest. Diagnosticcohortไม่ใช้ตัดสินlatencytargetเพราะobserver/JFR overhead. Shared development machine;ไม่อ้างexternalLIVEหรือproductioncapacity.

## 4. Synthetic route consistency and S1 sensitivity

ยืนยันv1 `Evaluation.route(seed,trip,request)` ทำให้tripเดียวกันมี originaldistance/durationต่างกันข้ามrequests. Algorithmsภายในpairedblockยังได้hashเดียวกันจึงfairภายใต้syntheticrecipe แต่ไม่มีfixedphysicalbaseline: timefeasibility/coverage/impactและexternalvalidityได้รับผล. ปัญหานี้ไม่ใช่ productionroutingbehavior.

S1 sensitivity แยกเพิ่ม 120 runs / 30 datasets / 52,000 requests / 18,955 simulated allocations เก็บ primary 120 runs / 30 datasets / 52,000 requests / 18,979 allocations เดิมครบ พบ v1 baseline แปรตาม request ใน 6,200/6,200 trips. ตรวจ S1 ครบ 5,260,000 pairs ว่าตรึง original distance/duration ต่อ trip และคง signed increments/detours ทั้งสอง model ยังไม่ยืนยัน geographic/road validity.

| Scale | Strategy | V1 success % | S1 success % | Paired change pp (mean/10seeds) | 95% paired-seed CI pp |
|---|---|---|---|---|---|
| LARGE | BALANCED | 39.420 | 39.390 | -0.030 | [-0.110, +0.050] |
| LARGE | COST | 38.540 | 38.510 | -0.030 | [-0.120, +0.070] |
| LARGE | DISTANCE | 39.730 | 39.590 | -0.140 | [-0.250, -0.030] |
| LARGE | FIRST_FEASIBLE | 40.900 | 40.800 | -0.100 | [-0.180, -0.020] |
| MEDIUM | BALANCED | 28.320 | 28.360 | +0.040 | [-0.120, +0.200] |
| MEDIUM | COST | 27.640 | 27.680 | +0.040 | [-0.160, +0.280] |
| MEDIUM | DISTANCE | 28.280 | 28.280 | -0.000 | [-0.200, +0.200] |
| MEDIUM | FIRST_FEASIBLE | 28.120 | 28.120 | +0.000 | [-0.240, +0.240] |
| SMALL | BALANCED | 15.400 | 15.600 | +0.200 | [+0.000, +0.600] |
| SMALL | COST | 15.200 | 15.400 | +0.200 | [+0.000, +0.600] |
| SMALL | DISTANCE | 15.800 | 16.000 | +0.200 | [+0.000, +0.600] |
| SMALL | FIRST_FEASIBLE | 15.800 | 16.000 | +0.200 | [+0.000, +0.600] |

S1 เลือก originalจากrequest0คงที่ต่อtrip;คงsigneddistanceincrementของทุกpairรวมnegative และคำนวณnewduration/3legsใหม่60s/km. ตรวจallroutepairsและpairedhash/stateisolation. Original120runsไม่ได้overwrite. เวลารวม/ETAและeligibilityเปลี่ยนได้แม้detour/freightของpairเดิมไม่เปลี่ยน; success/tradeoffsจึงต้องดูpairedseedและcommonmatchedrequests. Conditionalmetricsเก็บknown/null/negativeและintersectionใน [per-seed](sensitivity-per-seed.csv), [conditional metrics](sensitivity-conditional-metrics.csv), [common matches](sensitivity-common-matches.csv), [S1summary](route-sensitivity.json). ไม่ใช้allocationsเป็นindependentreplicates ไม่บังคับBalancedชนะ;ยังเป็นplaceholdergeography/greedyfixedorder ไม่ใช่roadmodel/realemissions.

ผลเฉลี่ย success เปลี่ยนตั้งแต่ -0.14 ถึง +0.20 percentage points ใน scale/strategy groups; rankingตามmean successยังเรียงแบบเดิมในแต่ละscale (SMALL: FF=Distance>Balanced>Cost; MEDIUM: Balanced>Distance>FF>Cost; LARGE: FF>Distance>Balanced>Cost). นี่คือ descriptive robustness ต่อ perturbationแบบเดียว ไม่ใช่หลักฐานว่าmodelไม่มีผล: LARGE Distance/FFมีpaired-seed intervalsต่ำกว่า0 และcoverage/conditionalimpactsยังเปลี่ยนได้. Bootstrap10000ครั้ง/seed7301/n10datasetsต่อscaleเป็นexploratory ไม่ใช่confirmatory testหรือreal-worldgeneralization.

## 5. Full regression and preservation

ผล full regression ที่เก็บไว้ก่อน owner acceptance (dated logs) PASS: Backend 172, Frontend unit 11, real-backend browser 16 + public browser 4, contracts 60, UML 18 ไม่มี failures/errors/skips หรือ hidden retries ในรอบนี้ Coverage: domain 98.77% / matching 96.22%. ตรวจ protected files 345 รายการและ original raw evidence ว่าคงเดิม.

[Full regression commands/results](regression-summary.json) และ datedlogsอยู่ในfolderที่อ้างในsummary. Existing172backendtestsรวมbooking/adminconcurrency, actualMySQL/Flyway/security/CSRF. ไม่มีtestdeleted/skipped/retried. Pythonexperimenttests17, originalJava22assertions +196sensitivitypairchecks +4observerfaultcontrols +2JFRlifecyclecontrols. Demo3/bootstrap9, frontendlint/typecheck/build/generatedtypes check. [Development validation history](targeted-validation-history.json) เก็บ2failuresที่แก้ก่อนfullregression: newcontrolvariable compilecollision และการตีความlegacy0-byteJFRเป็นunexpectedparsefailure. หลังแก้sourceแล้วtargetedchecksผ่าน;ไม่มีautomaticretryและไม่มีผลbenchmarkถูกแทนที่. [Preservation audit](preservation-audit.json) เทียบ345protectedapplication/workflow/UML filesและoriginalrawinputs/results/testlogsกับ610d049. Historicalreports/v3/v4/5000probeอยู่ครบ. [Privacy review](privacy-review.json) ตรวจknownprivatecredentialvaluesโดยไม่แสดงค่า; currentexportsไม่มีhomepaths แต่originalarchivesบางไฟล์ยังมีpathsและGit historyไม่ได้purge.

## 6. Actual commands and changed files

```
python3 experiments/run.py test
python3 experiments/scripts/final_verification.py --run-id closure-http-a
python3 experiments/scripts/final_verification.py --run-id closure-http-b
python3 experiments/scripts/final_verification.py --run-id closure-http-diagnostic --diagnostic
python3 experiments/scripts/trip_fixed_sensitivity.py --run-id sensitivity-trip-fixed-v1
python3 experiments/scripts/final_regression.py
python3 experiments/scripts/final_analysis.py
python3 experiments/scripts/final_documentation.py
python3 experiments/scripts/final_privacy_review.py
```

Performancecohortsรันก่อนsensitivity/fullregression ไม่รันหนักพร้อมกัน. Existingregressionrunnerเรียก `python3 scripts/backend.py clean verify`, Pythondemo/bootstrap,60contracts,18UML และ frontendnpm/Playwrightครบ; rawcommand/exitsอยู่ในnewsummary. Actual Chrome executableใช้environmentตามเครื่อง. [Modifiedfiles](modified-files.txt): evaluation-onlyJava/Python/tests/design, newclosure/S1evidence, currentREADME/PLAN/PROGRESS/DecisionLog/NFR/report overlays;ไม่มีproduction/frontend/workflow/UML/dependencysourcechanges.

## 7. Remaining limits and recorded Phase 8 owner acceptance

NFR-20 คง **WAIVED for MVP** ผู้เข้าร่วมจริง 0 คน ไม่มี usability PASS. JFR ของ diagnostic cohort ใหม่ export ไม่สำเร็จตอน shutdown จึงไม่มี class/stack evidence ส่วนนั้น แต่เก็บ callback counter snapshot ครบ แก้ future dumpOnExit และตรวจผ่าน lifecycle controls โดยไม่รัน cohort ซ้ำ External LIVE capacity/truck suitability และ P7-007 palette documentation ยังเป็นข้อจำกัด ไม่เริ่ม Phase 9/10, deploy หรือ automatic merge. Current public exports ใช้ symbolic paths; ระบุ paths ใน archive เก่าโดยคง historical evidence เดิม.

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

การไม่ reproduce ใน finite correlated searches ไม่พิสูจน์ zero-failure probability หรือ root cause. Owner ยอมรับ residual risk เฉพาะ MVP และอนุญาต publication/PR แล้ว ยังต้อง independent GitHub review กับ final merge approval. No automatic merge/Phase 9/10/deployment. [Owner acceptance](OWNER-ACCEPTANCE.md), [review/PR plan](PR-PLAN.md).
