# Phase 8 — Experimental Design

> Current MVP overlay2026-12-05: owner explicitly waived NFR-20. RQ6/humanstudy is optional for this MVP, statusWAIVED rather thanPASS;actualhumans0. Frozen design/methods below are retained as pre-waiver history;only human-study exitgate is superseded. See [MVP waiver](../experiments/design/MVP-WAIVER.md). P8-001 and independent review remain open.


เจ้าของโครงการอนุมัติ Phase0–7 และ Phase8 จาก merged main `42de829c8b47567a5f317f235b9d1891902a2b29` วันที่ 2026-12-05. Design freeze commit `5f8f037`;harness source `5031274`. ไม่แก้ approved FR/BR/AC/NFR/DR/DD/TC, application runtime, schema, dependency pins หรือ frontend source

เอกสาร normative สำหรับการทดลอง:

- [Frozen design](../experiments/design/EXPERIMENTAL-DESIGN.md): RQ1–6,hypotheses,metrics,allocation lifecycle,30datasets/120runs,3JVMforks,statistics,privacy,exitgates
- [Experiment config](../experiments/config/experiment-config.json) และ [seeds](../experiments/config/seeds.json)
- [Original NFR targets/evidence](../experiments/design/NFR-VERIFICATION-PLAN.md)
- [HTTP workload and dated deviations](../experiments/design/HTTP-WORKLOAD-DETAIL.md)
- [Data dictionary](../experiments/design/DATA-DICTIONARY.md),[reproducibility](../experiments/design/REPRODUCIBILITY.md),[actual-source complexity/limitations](../experiments/design/COMPLEXITY-AND-LIMITATIONS.md)
- [Environment](../experiments/config/environment.json),[realized manifests](../experiments/data)

RQ1 วัด allocation success ต่อคำขอทั้งหมด;RQ2detour/cost/utilization และ coverage;RQ3ready-route computation;RQ4actualHTTP/concurrency/DB;RQ5modeledimpact พร้อม null/negative;RQ6actualhumanusability. ไม่มีสมมติฐานบังคับให้ Balanced ชนะ

การเปรียบเทียบใช้ข้อมูล/routehash เดียวกันทุก strategy และเริ่ม state ใหม่;numericrequest/tripIDascending;FIRST_FEASIBLE หยุดที่ firsteligible โดยไม่ score/sort. อีก 3strategy เรียก productionJava จริง:EligibilityPolicy/TimeWindowEvaluator/CostCalculator/MatchMetrics/Distance/Cost/Balanced/MatchResult.RANKING. จำลอง immediateaccept แล้ว reserve ทั้ง trip และ request ตาม domainmethods;ไม่ใช่งานส่งจริงหรือ globallyoptimalassignment

Synthetic route matrix ใช้ explicitFIXTUREdomainadapter เพราะ approvedRouteSource มี LIVE/FIXTURE เท่านั้น แต่ทุก experimentoutput ติดป้าย SYNTHETIC_ROUTE_METRICS แยกจาก finiteapplicationFIXTURE. ControlledHTTP ใช้ actualOSRMprotocoladapter บน loopback โดยติดป้าย CONTROLLED_LOOPBACK_HTTP_NOT_EXTERNAL_LIVE;ไม่ทดสอบ loadpublicOSRM/tile. Impact ใช้ productioncalculator กับ hypotheticalinputs ไม่ใช่ค่าประเมินวิทยาศาสตร์/การลดจริง. Missing ไม่แปลงเป็น 0

Independentunit คือ 10seeds/scale;warmups/forks/HTTPrequests ไม่ใช่ independentdatasets. รายงาน seedbootstrapCI,Friedman และ posthocWilcoxon/Holm เมื่อเหมาะสม พร้อม ties/smallN/asymptotic/exploratorylimitations. Cost/detour มี conditionalcoverage,total และ commonmatched-requestintersections. Empiricalquantiles ใช้ linearinterpolation(pandas/numpydefaults);n100 ไม่ได้รับประกัน tailpopulationaccuracy

Humanstudy ต้อง 10–15consentinghumans;owner ยืนยันว่ายังไม่มีผู้เข้าร่วม. เตรียม protocol และ importer โดยไม่สร้างผล;NFR20NOT_VERIFIED. รายงานผลจริงและ exitdecision ที่ docs23/24/tests/reports/phase8 เมื่อ verification จบ. Phase9/10/deployment/automaticmerge ยังไม่อนุญาต
