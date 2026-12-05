# Phase 8 — Usability Evaluation

## Current MVP status — WAIVED (2026-12-05)

เจ้าของอนุมัติ “อนุมัติยกเว้น NFR-20 สำหรับ MVP”. จึงยกเว้น human usability study จาก mandatory MVP exit gate โดยใช้สถานะ **WAIVED ไม่ใช่ PASS**. Actualparticipants0 และ usability_validated=false;ไม่มีtaskcompletionrate/คะแนนที่วัดจริง ไม่ใช้automatedtestsหรือAIเป็นคนทดแทน

เก็บเกณฑ์เดิม/ID/history และstudykitไว้เป็นoptionalfuturework. ขอบเขตใหม่มีผลเฉพาะMVP;ไม่ปิดP8-001/NFR-03หรือindependentreview และไม่ใช่อนุมัติPhase8ทั้งหมด. ดู [approval overlay](../experiments/design/MVP-WAIVER.md) และ [machine-readable decision](../experiments/config/mvp-waivers.json)

## Historical pre-waiver report / optional study protocol

เนื้อหาด้านล่างบันทึกก่อนownerwaiverและคงไว้เพื่อtraceability;ข้อความที่กำหนดhumanเป็นmandatorygateถูกsupersedeเฉพาะMVPโดยapprovalด้านบน


สถานะ 2026-12-05: **NOT_VERIFIED / real participant evidence unavailable**. ผู้ใช้ยืนยันว่ายังไม่มีผู้เข้าร่วมและให้เตรียมชุดทดสอบไว้ก่อน จำนวนผู้เข้าร่วมจริง 0 คน;ไม่มี taskcompletionrate/คะแนน/คำพูดที่สังเกตจริง จึงไม่คำนวณเป็น 0%และไม่ claimNFR20 ผ่าน

เตรียม materials ภาษาไทยแล้ว:

- [Protocol](../experiments/usability/PROTOCOL-TH.md):target10–15,roleassignment,session/setup,privacy,assistance,timing,withdrawalrules
- [Information/consent](../experiments/usability/INFORMATION-CONSENT-TH.md)
- [U1–U7 task sheets](../experiments/usability/TASKS-TH.md)
- [Custom7item questionnaire](../experiments/usability/QUESTIONNAIRE-TH.md) ไม่ใช่ SUS
- [Header-only templates](../experiments/usability/templates) สำหรับ participants/observations/questionnaire/studymetadata
- [Private importer/analyzer](../experiments/scripts/usability.py) และ unit-testfixtures ซึ่งไม่ใช่ผู้เข้าร่วมจริง

NFR20 เดิม>=80%testers ทำ definedcoretasks สำเร็จ. Carrier ต้อง U1/U2/U6/U7;ShipperU3/U4/U5/U7. นับ success เฉพาะคนที่ทุก mandatorytask เป็น INDEPENDENT ทั้งหมด;ASSISTED/FAILED/NOT_ATTEMPTED/ขาด observation ไม่ใช่ success. Denominator=consentednonwithdrawnparticipants ทั้งหมด;ถอน consent แยก count และไม่นำข้อมูลมาวิเคราะห์. ไม่ใช้ค่าเฉลี่ย task ง่ายแทน participant-levelrate

Unit tests ตรวจ missingmandatory ไม่ผ่าน,duplicateID ปฏิเสธ,withdrawn ไม่รวม aggregate;syntheticunittestrows แยกจาก studydata และไม่ export เป็น humanresult. Validationsoftware ไม่สามารถยืนยันว่าข้อมูลที่กรอกเป็นคนจริง;owner ต้องยืนยัน provenance/consent ก่อน review. Privatefilesignored และ exclusiveexport ไม่ overwrite. Publicreport ใช้เพียง deidentifiedaggregate ที่ owner ตรวจแล้ว

ขั้นตอน owner:จัด 10–15 คนโดยสมัครใจ,ระบุ studentproxy หากใช้งานแทนผู้ใช้จริง,เตรียม isolatedfuturevalidFIXTURE/resources เฉพาะแต่ละคน,อ่าน consent,เก็บข้อมูลตาม task พร้อม assistance/error/time,กรอก CSV ใน ignoredprivatefolder แล้วรัน `python3 experiments/run.py usability --input experiments/usability/private/<study-id>`. ส่งเฉพาะ aggregate ที่ตรวจ PII แล้วเพื่อ independentreview ห้ามส่ง credentials/rawcontactmapping

เมื่อมีข้อมูลจริงจึงรายงาน participant/role/proxy/withdrawalN,corecompletion,tasktimes/errors/assistance,customitemN/mean/median/SD/missing และ issues จริง. N<10 เป็น target ไม่ครบ;small/proxysample ไม่ใช่ตัวแทนผู้ใช้ logistics ทั้งหมด. ขณะนี้ไม่มี usabilityfindings หรือข้ออ้างผลสำเร็จ. การไม่มี human ไม่หยุด automatedexperiments แต่เป็น openPhase8approvalgate
