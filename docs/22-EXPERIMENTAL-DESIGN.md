# Phase 8 — Experimental Design

เจ้าของโครงการอนุมัติ Phase0–7 และ Phase8 จาก merged main `42de829c8b47567a5f317f235b9d1891902a2b29` วันที่2026-12-05. Design freeze commit `5f8f037`;harness source `5031274`. ไม่แก้ approved FR/BR/AC/NFR/DR/DD/TC, application runtime, schema, dependency pins หรือ frontend source

เอกสาร normative สำหรับการทดลอง:

- [Frozen design](../experiments/design/EXPERIMENTAL-DESIGN.md): RQ1–6,hypotheses,metrics,allocation lifecycle,30datasets/120runs,3JVMforks,statistics,privacy,exitgates
- [Experiment config](../experiments/config/experiment-config.json) และ [seeds](../experiments/config/seeds.json)
- [Original NFR targets/evidence](../experiments/design/NFR-VERIFICATION-PLAN.md)
- [HTTP workload and dated deviations](../experiments/design/HTTP-WORKLOAD-DETAIL.md)
- [Data dictionary](../experiments/design/DATA-DICTIONARY.md),[reproducibility](../experiments/design/REPRODUCIBILITY.md),[actual-source complexity/limitations](../experiments/design/COMPLEXITY-AND-LIMITATIONS.md)
- [Environment](../experiments/config/environment.json),[realized manifests](../experiments/data)

RQ1วัดallocation successต่อคำขอทั้งหมด;RQ2detour/cost/utilizationและcoverage;RQ3ready-route computation;RQ4actualHTTP/concurrency/DB;RQ5modeledimpactพร้อมnull/negative;RQ6actualhumanusability. ไม่มีสมมติฐานบังคับให้Balancedชนะ

การเปรียบเทียบใช้ข้อมูล/routehashเดียวกันทุกstrategyและเริ่มstateใหม่;numericrequest/tripIDascending;FIRST_FEASIBLEหยุดที่firsteligibleโดยไม่score/sort. อีก3strategyเรียกproductionJavaจริง:EligibilityPolicy/TimeWindowEvaluator/CostCalculator/MatchMetrics/Distance/Cost/Balanced/MatchResult.RANKING. จำลองimmediateacceptแล้วreserveทั้งtripและrequestตามdomainmethods;ไม่ใช่งานส่งจริงหรือgloballyoptimalassignment

Synthetic route matrixใช้explicitFIXTUREdomainadapterเพราะapprovedRouteSourceมีLIVE/FIXTUREเท่านั้น แต่ทุกexperimentoutputติดป้ายSYNTHETIC_ROUTE_METRICSแยกจากfiniteapplicationFIXTURE. ControlledHTTPใช้actualOSRMprotocoladapterบนloopbackโดยติดป้ายCONTROLLED_LOOPBACK_HTTP_NOT_EXTERNAL_LIVE;ไม่ทดสอบloadpublicOSRM/tile. Impactใช้productioncalculatorกับhypotheticalinputsไม่ใช่ค่าประเมินวิทยาศาสตร์/การลดจริง. Missingไม่แปลงเป็น0

Independentunitคือ10seeds/scale;warmups/forks/HTTPrequestsไม่ใช่independentdatasets. รายงานseedbootstrapCI,FriedmanและposthocWilcoxon/Holmเมื่อเหมาะสม พร้อมties/smallN/asymptotic/exploratorylimitations. Cost/detourมีconditionalcoverage,totalและcommonmatched-requestintersections. Empiricalquantilesใช้linearinterpolation(pandas/numpydefaults);n100ไม่ได้รับประกันtailpopulationaccuracy

Humanstudyต้อง10–15consentinghumans;ownerยืนยันว่ายังไม่มีผู้เข้าร่วม. เตรียมprotocolและimporterโดยไม่สร้างผล;NFR20NOT_VERIFIED. รายงานผลจริงและexitdecisionที่docs23/24/tests/reports/phase8 เมื่อverificationจบ. Phase9/10/deployment/automaticmergeยังไม่อนุญาต
