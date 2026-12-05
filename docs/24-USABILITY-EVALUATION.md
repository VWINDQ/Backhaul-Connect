# Phase 8 — Usability Evaluation

สถานะ2026-12-05: **NOT_VERIFIED / real participant evidence unavailable**. ผู้ใช้ยืนยันว่ายังไม่มีผู้เข้าร่วมและให้เตรียมชุดทดสอบไว้ก่อน จำนวนผู้เข้าร่วมจริง0คน;ไม่มีtaskcompletionrate/คะแนน/คำพูดที่สังเกตจริง จึงไม่คำนวณเป็น0%และไม่claimNFR20ผ่าน

เตรียม materialsภาษาไทยแล้ว:

- [Protocol](../experiments/usability/PROTOCOL-TH.md):target10–15,roleassignment,session/setup,privacy,assistance,timing,withdrawalrules
- [Information/consent](../experiments/usability/INFORMATION-CONSENT-TH.md)
- [U1–U7 task sheets](../experiments/usability/TASKS-TH.md)
- [Custom7item questionnaire](../experiments/usability/QUESTIONNAIRE-TH.md) ไม่ใช่SUS
- [Header-only templates](../experiments/usability/templates) สำหรับparticipants/observations/questionnaire/studymetadata
- [Private importer/analyzer](../experiments/scripts/usability.py) และunit-testfixturesซึ่งไม่ใช่ผู้เข้าร่วมจริง

NFR20เดิม>=80%testersทำdefinedcoretasksสำเร็จ. Carrierต้องU1/U2/U6/U7;ShipperU3/U4/U5/U7. นับsuccessเฉพาะคนที่ทุกmandatorytaskเป็นINDEPENDENTทั้งหมด;ASSISTED/FAILED/NOT_ATTEMPTED/ขาดobservationไม่ใช่success. Denominator=consentednonwithdrawnparticipantsทั้งหมด;ถอนconsentแยกcountและไม่นำข้อมูลมาวิเคราะห์. ไม่ใช้ค่าเฉลี่ยtaskง่ายแทนparticipant-levelrate

Unit testsตรวจmissingmandatoryไม่ผ่าน,duplicateIDปฏิเสธ,withdrawnไม่รวมaggregate;syntheticunittestrowsแยกจากstudydataและไม่exportเป็นhumanresult. Validationsoftwareไม่สามารถยืนยันว่าข้อมูลที่กรอกเป็นคนจริง;ownerต้องยืนยันprovenance/consentก่อนreview. Privatefilesignoredและexclusiveexportไม่overwrite. Publicreportใช้เพียงdeidentifiedaggregateที่ownerตรวจแล้ว

ขั้นตอนowner:จัด10–15คนโดยสมัครใจ,ระบุstudentproxyหากใช้งานแทนผู้ใช้จริง,เตรียมisolatedfuturevalidFIXTURE/resourcesเฉพาะแต่ละคน,อ่านconsent,เก็บข้อมูลตามtaskพร้อมassistance/error/time,กรอกCSVในignoredprivatefolderแล้วรัน `python3 experiments/run.py usability --input experiments/usability/private/<study-id>`. ส่งเฉพาะaggregateที่ตรวจPIIแล้วเพื่อ independentreview ห้ามส่งcredentials/rawcontactmapping

เมื่อมีข้อมูลจริงจึงรายงานparticipant/role/proxy/withdrawalN,corecompletion,tasktimes/errors/assistance,customitemN/mean/median/SD/missing และissuesจริง. N<10เป็นtargetไม่ครบ;small/proxysampleไม่ใช่ตัวแทนผู้ใช้logisticsทั้งหมด. ขณะนี้ไม่มีusabilityfindingsหรือข้ออ้างผลสำเร็จ. การไม่มีhumanไม่หยุดautomatedexperiments แต่เป็นopenPhase8approvalgate
