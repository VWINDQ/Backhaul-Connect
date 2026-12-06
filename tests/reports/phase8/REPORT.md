# Phase 8 — Actual verification report

<!-- PHASE8-FINAL-VERIFICATION -->
## Current Phase 8 owner acceptance — 2026-12-06

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

S1 sensitivity แยกเพิ่ม 120 runs / 30 datasets / 52,000 requests / 18,955 simulated allocations เก็บ primary 120 runs / 30 datasets / 52,000 requests / 18,979 allocations เดิมครบ พบ v1 baseline แปรตาม request ใน 6,200/6,200 trips. ตรวจ S1 ครบ 5,260,000 pairs ว่าตรึง original distance/duration ต่อ trip และคง signed increments/detours ทั้งสอง model ยังไม่ยืนยัน geographic/road validity.

ผล full regression ที่เก็บไว้ก่อน owner acceptance (dated logs) PASS: Backend 172, Frontend unit 11, real-backend browser 16 + public browser 4, contracts 60, UML 18 ไม่มี failures/errors/skips หรือ hidden retries ในรอบนี้ Coverage: domain 98.77% / matching 96.22%. ตรวจ protected files 345 รายการและ original raw evidence ว่าคงเดิม.

NFR-20 คง **WAIVED for MVP** ผู้เข้าร่วมจริง 0 คน ไม่มี usability PASS. JFR ของ diagnostic cohort ใหม่ export ไม่สำเร็จตอน shutdown จึงไม่มี class/stack evidence ส่วนนั้น แต่เก็บ callback counter snapshot ครบ แก้ future dumpOnExit และตรวจผ่าน lifecycle controls โดยไม่รัน cohort ซ้ำ External LIVE capacity/truck suitability และ P7-007 palette documentation ยังเป็นข้อจำกัด ไม่เริ่ม Phase 9/10, deploy หรือ automatic merge. Current public exports ใช้ symbolic paths; ระบุ paths ใน archive เก่าโดยคง historical evidence เดิม.

[Detailed follow-up report](../phase8-final-verification/REPORT.md). Original primary results below.
<!-- /PHASE8-FINAL-VERIFICATION -->

ผลautomatedอยู่ใน [performance evaluation](../../../docs/23-PERFORMANCE-EVALUATION.md);[design](../../../docs/22-EXPERIMENTAL-DESIGN.md);[usability](../../../docs/24-USABILITY-EVALUATION.md). ไม่ประกาศPhase8ผ่านทั้งหมด

| NFR | ผล | หลักฐาน/ข้อจำกัดย่อ |
|---|---|---|
| NFR-01 | PASS | p95=216.218ms |
| NFR-02 | PASS | p95=3.855ms |
| NFR-03 | NOT_VERIFIED | p95=4,966.422ms |
| NFR-04 | PASS | ดู nfr-evaluation.json; original target ไม่เปลี่ยน |
| NFR-05 | PASS | ดู nfr-evaluation.json; original target ไม่เปลี่ยน |
| NFR-20 | WAIVED | ดู nfr-evaluation.json; original target ไม่เปลี่ยน |
| NFR-25 | PASS | ดู nfr-evaluation.json; original target ไม่เปลี่ยน |

Primary120runs/30datasets/52,000requests;ModeB3forks/1440samples/384warmups. ActualHTTP/rawfailurehistory/studyindex/resources/persistedcohortaudit/regressionlogsเก็บตรวจซ้ำได้. ไม่มีproduction/frontend/security/schemachangesหรือpublicproviderload

MVP scope: NFR20WAIVED by explicitownerapproval2026-12-05,actualhumans0,no usabilityPASS. Open:P8-001onepartialresponsecauseunconfirmed/full-searchreliabilityreview. Negativeobservationsไม่ลบหรือแทนที่. Ownerindependentreviewก่อนPhase8approval;noPhase9/10/deploy/automaticmerge
