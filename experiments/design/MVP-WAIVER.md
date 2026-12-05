# Owner-approved NFR-20 waiver for MVP — 2026-12-05

Decision: `MVP-WAIVER-NFR-20-20261205`.

เจ้าของโครงการยืนยันว่า **“อนุมัติยกเว้น NFR-20 สำหรับ MVP”** จึงเปลี่ยนสถานะการปิด scope ของ NFR-20 เป็น **WAIVED เฉพาะ MVP** และไม่ใช้ human usability study เป็น mandatory Phase 8 exit gate สำหรับ MVP นี้

- คง ID `NFR-20` และเกณฑ์เดิม `>=80% testers complete defined core tasks` เพื่อ traceability ไม่เปลี่ยนเกณฑ์ให้ผ่านง่ายขึ้น
- จำนวนผู้เข้าร่วมจริงยังเป็น0 ไม่ได้วัด task completion หรือ questionnaire scores ไม่มี usability PASS และไม่ใช้ AI/automated tests/expert review เป็นผลแทนคนจริง
- Protocol, consent, task sheets, templates และ importer คงไว้เป็น optional future study หาก scope ภายหลังต้องการ human validation ให้ review/อนุมัติใหม่
- ไม่ยกเว้น NFR อื่น โดยเฉพาะ NFR-03 / P8-001, independent review หรือการอนุมัติ Phase9/10/deployment/merge
- ผล benchmark, seeds, frozen experiment config, raw observations, test results และ business rules ไม่เปลี่ยน

Machine-readable authorization: [mvp-waivers.json](../config/mvp-waivers.json). Current approval overlay นี้มีผลเหนือ human-study exit gate ใน frozen design `5f8f037` เฉพาะขอบเขต MVP; ไม่เขียนทับ frozen methods หรือ historical reports

Historical pre-waiver reports and affected figures: [archive](../../tests/reports/phase8/history/pre-nfr20-waiver-af889ae9/archive-manifest.json), original commit `af889ae9e90e81762cf5757d03537f2f37633369`.

การอนุมัตินี้ไม่ใช่การอนุมัติ Phase8 ทั้งหมด: ยังเหลือ P8-001 causal/reliability review และ independent owner review ตามเดิม
