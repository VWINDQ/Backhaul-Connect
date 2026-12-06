# Phase 8 — Performance Evaluation and Experimental Analysis

<!-- PHASE8-FINAL-VERIFICATION -->
## Current Phase 8 owner acceptance — 2026-12-06

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

S1 sensitivity แยกเพิ่ม 120 runs / 30 datasets / 52,000 requests / 18,955 simulated allocations เก็บ primary 120 runs / 30 datasets / 52,000 requests / 18,979 allocations เดิมครบ พบ v1 baseline แปรตาม request ใน 6,200/6,200 trips. ตรวจ S1 ครบ 5,260,000 pairs ว่าตรึง original distance/duration ต่อ trip และคง signed increments/detours ทั้งสอง model ยังไม่ยืนยัน geographic/road validity.

ผล full regression ที่เก็บไว้ก่อน owner acceptance (dated logs) PASS: Backend 172, Frontend unit 11, real-backend browser 16 + public browser 4, contracts 60, UML 18 ไม่มี failures/errors/skips หรือ hidden retries ในรอบนี้ Coverage: domain 98.77% / matching 96.22%. ตรวจ protected files 345 รายการและ original raw evidence ว่าคงเดิม.

NFR-20 คง **WAIVED for MVP** ผู้เข้าร่วมจริง 0 คน ไม่มี usability PASS. JFR ของ diagnostic cohort ใหม่ export ไม่สำเร็จตอน shutdown จึงไม่มี class/stack evidence ส่วนนั้น แต่เก็บ callback counter snapshot ครบ แก้ future dumpOnExit และตรวจผ่าน lifecycle controls โดยไม่รัน cohort ซ้ำ External LIVE capacity/truck suitability และ P7-007 palette documentation ยังเป็นข้อจำกัด ไม่เริ่ม Phase 9/10, deploy หรือ automatic merge. Current public exports ใช้ symbolic paths; ระบุ paths ใน archive เก่าโดยคง historical evidence เดิม.

[Detailed follow-up report](../tests/reports/phase8-final-verification/REPORT.md). Sections below retain primary experiment results.
<!-- /PHASE8-FINAL-VERIFICATION -->

Actual evidence dated2026-12-05; synthetic/local scope, open gates explicit.

## 1. Scope and approved baseline

Phase 8 จาก approved baseline `42de829c8b47567a5f317f235b9d1891902a2b29` บน `feature/phase8-evaluation` รายงานนี้เป็น performance evaluation ตามที่อนุมัติ ไม่ใช่ Phase 10 final report. Design freeze `5f8f037`; allocation harness `5031274`; แต่ละ raw run บันทึก exact source commit/config/hash/environment ของตน. Report generation parent `af889ae9e90e81762cf5757d03537f2f37633369`. ไม่มี application source/schema/security/frontend หรือ approved requirements เปลี่ยนเพื่อให้ผลดีขึ้น

## 2. Research questions and hypotheses

RQ1 allocation success; RQ2 detour/cost/utilization; RQ3 ready-route computation scaling; RQ4 full-stack/load/DB; RQ5 modeled impact; RQ6 actual-human usability (owner-waived for MVP). ตั้ง hypothesis แบบ non-directional ไม่บังคับ Balanced ชนะ ดู frozen design ใน docs22

## 3. Dataset design and quality

มี 30 distinct datasets: SMALL20trips/50requests, MEDIUM100/250, LARGE500/1000; 10 seeds ต่อ scale (1001–1010 พร้อม scale namespace). รวม 120 complete primary allocation runs และ 52,000 request observations. Separate application DB1000/2000 เพิ่มจาก 120runs. Manifest/TSV/route checksums และ capacity/time/domain invariants ตรวจแล้ว. ดู dataset-index.json,quality/ข้อจำกัดใน experiments/design. Valid record ที่ incompatible แยกจาก invalid-input negatives

## 4. Provenance and route inputs

แยก SYNTHETIC_ROUTE_METRICS, finite application FIXTURE, CONTROLLED_LOOPBACK_HTTP_NOT_EXTERNAL_LIVE และ external LIVE ที่ไม่ได้วัด capacity. Pair matrix เป็น artificial seed/ID attributes ใช้ valid placeholder coordinates ไม่ใช่ geographic road graph หรือ OSRM distances. Controlled provider คืน synthetic100km original/105km new และ 6300s สาม legs พร้อม 1ms configured delay. Domain adapter kind LIVE ใน controlledHTTP ไม่ทำให้ข้อมูลเป็น actual external LIVE

## 5. Algorithms and allocation procedure

ทุก strategy ใช้ dataset/route hash เดียวกันและ independent fresh state. เรียก production EligibilityPolicy/TimeWindowEvaluator/CostCalculator/MatchMetrics/Distance/Cost/Balanced/MatchResult.RANKING จริง. Hard constraints ก่อน score; DR07/common request denominator, Balanced shared minimum/45-35-20, DECIMAL128, unrounded scoreDESC/detourASC/numericIDASC. Numeric request order คงที่. Revalidate ก่อน simulated accept, mark Pending→Booked และ reserve ทั้ง trip; ไม่คืน capacity ระหว่าง run. ไม่ใช่ physical delivery/global optimum

## 6. First Feasible baseline

Evaluation-only FIRST_FEASIBLE เรียง numeric TripID แล้วหยุดที่ first eligible ไม่ score/sort. Empty/ineligible/numeric2vs10/reserved/exact capacity-budget-detour-time/independent state/A-B-C-D/DR07 tests ผ่าน. FF eligible_visited เป็น prefix ไม่ใช่ full eligible count. ไม่อ้างผลเลือกแรกเป็น full-ranked recommendation และไม่เพิ่ม strategy นี้ใน production API

## 7. Environment and workload conditions

Apple M4 Mac16,12 /10 logical cores/16GiB RAM/macOS27.2.1 ARM64; Temurin21.0.13.1+2, heap512MiB–2GiB; Maven3.10.2/Boot4.1.3/MySQL pinned digest เดิม; Docker29.7.2 limit8319504384bytes/overlayfs. NumPy2.3.3/Pandas2.3.3/SciPy1.16.3/Matplotlib3.10.7. Shared local development machine เก็บ Phase7 fixture runtime เดิมไว้; ไม่รัน regression/plots พร้อม primaryHTTP. Actual metadata/config/SQL/JVM samples อยู่ใน raw reports. ไม่อ้าง production capacity

## 8. Measurement modes and versions

ModeA: 120 whole-dataset allocations; total_ns เป็นผลรวม timed search/revalidation/transition regions ไม่ใช่ wall รวม generation/initial-feasibility/impact/export. ModeB: prebuilt route matrix,3JVMforks,8warmups+30measurements/strategy/count,rotatedstrategyorder,volatileconsumer,GCcounts. ModeC: real Spring/MySQL/session/CSRF/routing/projection HTTP. Counts20/100/500/1000 เข้าสู่ computation จริง;500 ranked scans500. Input loading/network/JVMstartup/export ไม่รวม ModeB. ห้ามนำ timing repetitions ไปนับเป็น independent seeds

## 9. Matching effectiveness

| Scale | Strategy | Seeds | Mean success % | 95% seed-bootstrap CI | Allocations/10 runs |
|---|---|---|---|---|---|
| SMALL | FIRST_FEASIBLE | 10 | 15.800 | [13.000, 18.600] | 79 |
| SMALL | DISTANCE | 10 | 15.800 | [13.000, 18.600] | 79 |
| SMALL | COST | 10 | 15.200 | [12.400, 17.600] | 76 |
| SMALL | BALANCED | 10 | 15.400 | [12.400, 18.200] | 77 |
| MEDIUM | FIRST_FEASIBLE | 10 | 28.120 | [27.040, 29.320] | 703 |
| MEDIUM | DISTANCE | 10 | 28.280 | [27.400, 29.240] | 707 |
| MEDIUM | COST | 10 | 27.640 | [26.320, 29.080] | 691 |
| MEDIUM | BALANCED | 10 | 28.320 | [27.200, 29.640] | 708 |
| LARGE | FIRST_FEASIBLE | 10 | 40.900 | [40.650, 41.130] | 4090 |
| LARGE | DISTANCE | 10 | 39.730 | [39.400, 40.040] | 3973 |
| LARGE | COST | 10 | 38.540 | [38.200, 38.910] | 3854 |
| LARGE | BALANCED | 10 | 39.420 | [39.130, 39.720] | 3942 |

N=10 independent seed realizations/scale; 95% CI เป็น bootstrap ของ seed means ไม่ใช่ SD และไม่ใช่จำนวน request ที่เพิ่มเป็น independent sample. แยก initial no eligible กับ previously consumed trip ใน runs/requests CSV. Unmatched requests อยู่ใน success denominator เสมอ

## 10. Detour, freight and capacity

Descriptive seed-level conditional means และ nested allocation distributions/total/min/max/IQR/p50/p95 อยู่ใน analysis JSON/CSV. Cost/detour เป็น conditional on allocation; unmatched เป็น missing ไม่ใช่ 0. per-seed totals/coverage และ common-matched-intersections.csv ทำให้ตรวจ paired comparisons บน request ชุดเดียวกันได้. Reserved share=cargo/advertised spare; full utilization=(known original load+cargo)/vehicle maximum แยกน้ำหนักและปริมาตร พร้อม known/missing counts ไม่แทนค่า original load ที่ขาด

## 11. Ready-route computation results

| Strategy | 500 candidates / forks | Worst observed fork p95 ms | Samples |
|---|---|---|---|
| FIRST_FEASIBLE | 3 | 0.012 | 90 |
| DISTANCE | 3 | 3.174 | 90 |
| COST | 3 | 2.970 | 90 |
| BALANCED | 3 | 3.855 | 90 |

ครบ 1,440 recorded samples/384warmups. N=90 nested timing samples/strategy at500 across3forks;ไม่ใช่ 90independentdatasets. FF อาจ shortcircuit. System.nanoTime harness ไม่ใช่ JMH; fixed count order/JIT/GC/shared hardware เป็น limitations. GC count บันทึกจริง แต่ primary harness ไม่ได้เก็บ GC-time/allocation-rate

## 12. Full-stack API performance

| Run | Scenario | N | p50 ms | p95 ms | p99 ms | HTTP errors |
|---|---|---|---|---|---|---|
| fixture-v1 | fixture-matching-20-measured | 100 | 26.832 | 52.916 | 77.847 | 0 |
| http-v3 | matching-100-measured | 100 | 460.474 | 533.213 | 629.162 | 0 |
| http-v3 | matching-1000-measured | 70 | 4,779.860 | 4,966.422 | 5,126.562 | 0 |
| http-v3 | matching-20-measured | 100 | 125.014 | 195.042 | 238.833 | 0 |
| http-v3 | matching-500-measured | 100 | 2,101.106 | 2,185.481 | 2,230.611 | 0 |
| http-v4 | matching-1000-measured | 100 | 4,698.374 | 4,800.331 | 4,813.880 | 0 |

Per-endpoint REST/login/profile-write results ใน http-summary.csv; 10warmup+100measured ต่อ primary endpoint. Normal lifecycle writes มี N น้อยกว่า 100 ต่อ endpoint/level จึงระบุ limitation. Login/BCrypt แยกจาก generalREST. v3 completed20/100/500/login เก็บไว้;v3 measured1000N70 มี partial หนึ่งครั้ง. v4 explicitremaining-work1000 และ REST/load ไม่แทนที่ failure เดิม. ไม่ pool เป็น run ต่อเนื่องเดียวกัน. Existing rate limits ไม่ลด; login sharedIPpaced1.1s/search+compare peractor>=5.1s

## 13. Concurrency and application scalability

| Clients | Role accounts | HTTP ops | Elapsed s incl.pacing | Ops/s | Pooled p95 ms | Unexpected failures |
|---|---|---|---|---|---|---|
| 1 | 2 | 105 | 102.610 | 1.023 | 62.245 | 0 |
| 5 | 10 | 150 | 29.944 | 5.009 | 52.411 | 0 |
| 10 | 20 | 150 | 14.796 | 10.138 | 86.016 | 0 |
| 20 | 40 | 300 | 14.728 | 20.370 | 175.229 | 0 |

แต่ละ client ใช้ Carrier/Shipper accounts และ sessions ของตนเอง;20 clients มี 40roleaccounts ไม่ใช้ 20threads แชร์ session. Ready barrier/independent resources/250ms thinktime และ explicit admission pacing. งานต่อ level ต่างกัน จึงแสดง N/elapsed/mix ก่อนเปรียบเทียบ throughput. Supplementactualfullsearch1/5/10/20Shippersessions36searches พบ measuredpeak20inflightoperations และ 64additionalinvariantchecks0violations;candidatepool20 หลัง SQL จาก 1000tripspopulation ไม่ truncate. MainDB เริ่ม 1000trips/2000requests จริงและสร้าง statusmix ผ่าน commands. Contention409/duplicatecancel/provider503 อยู่คนละ scenario ไม่ถือเป็น successful mutation หรือซ่อนรวม normalerrors

## 14. Database and JVM observations

Per-level8 contemporaneous invariants ตรวจ nonnegative/overbooking/active uniqueness/release/admin/FK/audit presence; additional read-only cohort audit ตรวจ legal event chains/ownership/state coupling. EXPLAIN/storage/config/status/digest/heap/resource samples อยู่ใน rawrun. Database counters เป็น cumulative รวม seed/earlierattempts ไม่ใช่ per-request spans;ไม่มีการแต่ง poolwait/transactionwait/N+1latency. Source ใช้ batched500-IDloads สอง snapshot ก่อน/หลัง routing ไม่มี N+1repositoryread ใน candidate loop. Sampled JVM values: [{"run": "http-v4", "samples": 718, "max_sampled_java_rss_mib": 708.546875, "max_ps_java_cpu_percent": 230.2}]. psCPU เป็น process estimate,RSSmax เป็น max ที่ sampled ไม่ใช่ guaranteedpeak. Retrieval/scoring/queue/writeguardwait/GC-time breakdown ยังไม่ได้ instrument ครบ

## 15. Estimated impact and assumptions

ใช้ production ImpactCalculator เป็น pure model สำหรับ simulated allocations. Hypothetical reference1000THB/separate60km/original และ separate0.20kgCO2/km/loaded0.30kgCO2/km;ทุก 5threquest ไม่มี baseline. CostSavings=reference-freight;CO2=original*originalFactor+separateDistance*separateFactor-actualNewDistance*loadedFactor. เก็บ negative/null และ newdistance ที่ shorterthanoriginal จริง ไม่ใช้ original+clampeddetour. ไม่มี scientificfactorcitation/realcarrierrecord/physicaldelivery/measuredemissionclaim. ผลขึ้นกับ assumptions และ coverage จึงไม่แปลว่าเกิด benefit จริง

## 16. Statistical analysis

| Scale | Outcome | Complete paired blocks | Friedman p (exploratory) |
|---|---|---|---|
| SMALL | success_rate_pct | 10 | 0.572407 |
| SMALL | detour_km | 10 | 0.0433507 |
| SMALL | freight_thb | 10 | 0.136848 |
| MEDIUM | success_rate_pct | 10 | 0.167133 |
| MEDIUM | detour_km | 10 | 3.49428e-06 |
| MEDIUM | freight_thb | 10 | 5.28284e-05 |
| LARGE | success_rate_pct | 10 | 4.52409e-06 |
| LARGE | detour_km | 10 | 4.66941e-06 |
| LARGE | freight_thb | 10 | 5.88736e-06 |

Seed คือ independentunit;Friedman4paired strategies จาก complete10blocks/scale. Chi-square asymptoticp-values ที่ n10/k4 เป็น exploratory;ties/smallN ระบุไว้. PosthocWilcoxon/Holm6pairs เฉพาะ omnibusp<0.05 พร้อม pairedmedian/mean-differenceCI/rank-biserial. Holm ไม่ครอบคลุมทุก exploratoryoutcome ข้าม scales จึงไม่อ้าง confirmatorysuperiority. All-zero/undefined ไม่บังคับ p-value. Rawinputs/script/hash ทำซ้ำได้

## 17. Usability evaluation

เจ้าของอนุมัติยกเว้น NFR-20 สำหรับ MVP วันที่ 2026-12-05: WAIVED ไม่ใช่ PASS และไม่ใช่ mandatory exit gate สำหรับ MVP. เก็บเกณฑ์เดิม>=80%/ID/history/study kit ไว้. ActualN0;ไม่มี human usability validation. ไม่รายงาน 0%completion หรือคะแนนสมมติ. Thai protocol/consent/U1–U7/custom7Likert/header-onlytemplates/privateimporter พร้อม. Carrier mandatoryU1/U2/U6/U7;ShipperU3/U4/U5/U7;participant ต้องทุก coretaskINDEPENDENT จึง success. Assisted/failed/notattempted/missing ไม่นับ success;withdrawnconsent แยก count. ไม่ใช่ SUS;unit-testsyntheticrows ไม่ใช่ humanstudy. ดู docs24

## 18. Interpretation

ผลจริง: SMALL success mean FIRST_FEASIBLE/DISTANCE15.8%,BALANCED15.4%,COST15.2%;MEDIUM BALANCED28.32%และ DISTANCE28.28%ใกล้กัน;LARGE FIRST_FEASIBLE40.90%,DISTANCE39.73%,BALANCED39.42%,COST38.54%. Distance มี conditionaldetourmean ต่ำสุดและ Cost มี conditionalfreightmean ต่ำสุดในทั้ง 3scales แต่ coverage ต่างกันและต้องอ่าน paired/common-matchanalysis ประกอบ. Balanced ไม่ได้ชนะทุก metric. Supply/demand ratioSMALL/MEDIUM0.4,LARGE0.5 ทำให้ theoreticalallocationceiling40%/40%/50%ภายใต้ oneconfirmedbooking/trip จึงห้ามตีความ success ที่เพิ่มข้าม scale เป็นผลของ algorithm ล้วนๆ. ผลเปรียบเทียบมีขอบเขตที่ controlledsyntheticdistribution และ fixedgreedyorder เท่านั้น. ประเมิน success พร้อม burden/coverage/commonmatchedrequests;ไม่เลือก winner จาก cost รวมต่ำหรือ timingFF ที่ทำงาน prefix น้อยกว่า. ตัวเลข API เป็น localdeclaredworkload ไม่ใช่ proof ว่ารองรับ productiontraffic ทุกแบบ. Actual negative/partial observations เป็น valid research evidence ไม่แก้สูตร/weights/seeds เพื่อเปลี่ยนผล

## 19. Threats to validity

Syntheticrepresentativeness/placeholdergeography,route-recipeoverlapacrossscales,greedyvsoptimal,immediateaccept/no-delays/no-shows,fixedrequest/candidateorder,sharedlocalhardware,small10seeds,JIT/fixedcountorder/GC,controlledprovider/connectionchurn,car-styleprotocolvsunverifiedtrucksuitability,estimatednotmeasuredenvironmentalbenefit,missingbaselinecoverage,multipleexploratorytests. HumanN0;หากใช้ studentproxy ภายหลังต้องระบุไม่ใช่ professionalpopulation. Differentdevices ห้าม pool โดยไม่แยก environment

## 20. Failed/open requirements and incident history

| NFR | ผล | หลักฐาน/ข้อจำกัดย่อ |
|---|---|---|
| NFR-01 | PASS | p95=216.218ms |
| NFR-02 | PASS | p95=3.855ms |
| NFR-03 | NOT_VERIFIED | p95=4,966.422ms |
| NFR-04 | PASS | ดู nfr-evaluation.json; original target ไม่เปลี่ยน |
| NFR-05 | PASS | ดู nfr-evaluation.json; original target ไม่เปลี่ยน |
| NFR-20 | WAIVED | ดู nfr-evaluation.json; original target ไม่เปลี่ยน |
| NFR-25 | PASS | ดู nfr-evaluation.json; original target ไม่เปลี่ยน |

P8-001: onev3search999/1000,unavailable1,partialtrue แม้ providerlogged200 ทุก call;causeUNCONFIRMED. ไม่ยืนยันว่าเป็น transport/parser/applicationdefect โดยไม่มี evidence. SeparateJFRprobe5000actualadaptercomparisons/10000localHTTPcalls ไม่พบ unavailability ซ้ำ;handledJDKexceptioncounts ไม่พิสูจน์ cause. Adapter ซ่อน underlyingruntimeexceptions ตาม safecontract จึงมี diagnosticgap. v1authquota เป็น harnessarrivalerror ที่แก้ pacing แล้ว;v2explicitabort แก้ SQLcolumnnames โดยเก็บ originalraw. P7-007palette docs ยังรอ owner;UI ไม่ redesign. Historicalreports ไม่ overwrite

## 21. Recommendations and owner actions

Independentreview ผลและ P8-001 ก่อนปิด full-searchreliabilitygate;ใช้ separateJFRdiagnostic ซึ่งไม่ใช่ primarylatency และอย่าตีความ handledexceptioncounts เป็น cause. ขอ approval แยกก่อน materialproductionobservability/optimization/rulechange และ rerunaffectedworkload เดิมหากแก้ code. Human study เป็น optional future work หลัง owner waiver;ไม่บังคับสำหรับ MVP นี้. ExternalLIVEcapacity ต้อง permittedprovisionedinfra ก่อนทดลอง ไม่มี publicOSRMload/paidprovisioning ในงานนี้

## 22. Reproducibility and artifacts

ดู explicitcommands ใน experiments/design/REPRODUCIBILITY.md และ unified runnerhelp. Finalregression logs/summary ภายใต้ tests/reports/phase8;chart/source/rawhashmanifest และ 15PNG300dpi+SVG ภายใต้ experiments. RunIDsexclusive ไม่ overwrite;failed/abortedhistory และ studyindex เก็บครบ. PrivateDBcredentials/session/CSRF/quotes/participantPII ไม่เข้า Git. ไม่มี automaticdrop/reset;ownedtemporarybackend/provider หยุดหลังแต่ละ run และ retainedDBvolume ให้ owner ตัดสินใจภายหลัง

- [Figure 01](../experiments/charts/01-matching-success.png)
- [Figure 02](../experiments/charts/02-computation-scaling.png)
- [Figure 03](../experiments/charts/03-detour-distribution.png)
- [Figure 04](../experiments/charts/04-cost-and-coverage.png)
- [Figure 05](../experiments/charts/05-capacity-coverage.png)
- [Figure 06](../experiments/charts/06-tradeoffs.png)
- [Figure 07](../experiments/charts/07-modeled-savings.png)
- [Figure 08](../experiments/charts/08-modeled-co2.png)
- [Figure 09](../experiments/charts/09-api-latency.png)
- [Figure 10](../experiments/charts/10-concurrency.png)
- [Figure 11](../experiments/charts/11-full-search-evidence.png)
- [Figure 12](../experiments/charts/12-nfr-status.png)
- [Figure 13](../experiments/charts/13-usability-completion.png)
- [Figure 14](../experiments/charts/14-usability-questionnaire.png)
- [Figure 15](../experiments/charts/15-rejection-reasons.png)

## 23. Phase 8 exit decision

Automatedevaluation พร้อมตรวจตาม actualevidence และ originalNFRmatrix; **ไม่ประกาศ unconditional Phase8complete/approved** เพราะ P8-001full-searchreliability ยัง open/ต้อง review. NFR20WAIVED สำหรับ MVP โดย owner ไม่ใช่ PASS และไม่เป็น blockinggate ใน scope นี้. Finalregressionstatus=PASS. Production/frontend/schema/security/guard unchanged. Focusedcommit/PRplan targetmain พร้อม independentreview;ไม่มี automaticmerge/deploy/Phase9/10. Owner actions ระบุใน experiments/design/OWNER-ACTIONS.md
