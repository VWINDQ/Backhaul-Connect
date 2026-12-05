# Phase 8 — Actual verification report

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
