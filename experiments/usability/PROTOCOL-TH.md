# Protocol การทดสอบ usability — Phase 8

> Current scope2026-12-05: ownerอนุมัติNFR-20WAIVEDสำหรับMVP. Protocolนี้เป็นoptionalfuturestudyและhistoricalpreparedmaterial ไม่ใช่mandatoryMVPgate;ไม่มีhumanresultsหรือusabilityPASS. ดู ../design/MVP-WAIVER.md


สถานะ 2026-12-05: owner ยืนยันว่ายังไม่มีผู้เข้าร่วม เตรียม materials เท่านั้น **ไม่มีผลผู้เข้าร่วมจริง; NFR-20 NOT_VERIFIED**. Agent ไม่ติดต่อหรือจำลองผู้เข้าร่วม ผู้ใช้เป็นผู้ประสานงาน วันเวลา/สถานที่/ผู้ดำเนินการบันทึกเมื่อจัดจริง

## เป้าหมายและการจัด session

รับ10–15คนที่ยินยอมโดยสมัครใจ ใช้ P01–P15 เท่านั้น นักศึกษาที่ทำหน้าที่แทนผู้ใช้ logistics ต้องบันทึก `proxy=true` และข้อจำกัด ไม่อ้างเป็น professional carriers/shippers. กำหนด role ก่อนเริ่ม แนะนำ Carrier7/Shipper8 เมื่อครบ15คน ไม่เลือก role ตามผล. คนหนึ่งมี role หลักหนึ่ง role; ไม่เพิ่ม denominator โดยนับคนเดิมซ้ำ. ใช้เครื่อง/browser/version/build/routing mode/fixture manifest เดียวกัน หรือแยกกลุ่มและรายงานข้อแตกต่าง

เตรียม private isolated synthetic demo ที่มี Carrier/Shipper paired accounts, vehicles/trips/request ที่รองรับ finite FIXTURE และวันเวลาในอนาคต ตรวจ health/login/CSRF/matching/booking ก่อน session ผู้ดำเนินการเก็บรหัสผ่านแยก ไม่ใส่ใน observation forms. เปิดเว็บ local เท่านั้น ไม่ deploy/ใช้ข้อมูลจริง. ก่อนแต่ละคนสร้าง resources ใหม่แยกกันผ่าน app เพื่อไม่ให้งานก่อนหน้าทำให้ fixture ถูก reserve; ห้าม reset/delete database เดิม. บันทึก dataset/build/hash ใน study manifest โดยไม่เก็บ credentials

อธิบายเป้าหมาย อ่าน information/consent ผู้เข้าร่วมเลือกถอนตัวได้โดยไม่เสียสิทธิ์ ไม่ทดสอบคุณค่า/ความสามารถของคน. ให้ brief เท่ากัน ไม่สอนจุดปุ่มที่เป็น task. ใช้ practice login แยกจาก core tasks. ไม่ recording/audio/ถ่ายหน้า/screenshot โดยอัตโนมัติ ไม่เก็บชื่อ/emailจริง/เบอร์โทร/ตำแหน่งจริง

เวลาแนะนำต่อ session30–45นาที (ไม่ใช่ observed time). ให้ทำ task ตาม TASKS-TH.md. ผู้ดำเนินการเริ่ม timer เมื่ออ่านโจทย์จบ จบเมื่อหลักฐานใน taskครบ/ผู้เข้าร่วมหยุด/เกิน10นาทีต่อtask. การช่วยที่ชี้ปุ่ม/บอกขั้นตอนทำให้ taskเป็นASSISTED แม้จบ; การอ่านโจทย์ซ้ำโดยไม่ชี้วิธีไม่ใช่ assistance. Technical outageบันทึกFAILED+issueชัดเจน เก็บแยกเหตุผล ไม่ตัดทิ้งเพื่อเพิ่มอัตราสำเร็จ. หยุดsessionทันทีเมื่อขอถอน consent

## Frozen mandatory core tasks และ denominator

Carrier: U1,U2,U6,U7; Shipper: U3,U4,U5,U7. ทุก mandatory taskต้อง `INDEPENDENT` ทั้งหมดจึงเป็น participant_success=true. ASSISTED/FAILED/NOT_ATTEMPTED หรือ observationขาด mandatorytask = participantไม่สำเร็จ. Optionaltaskไม่นับเปลี่ยนผล. Core completion = successful participants / all consented nonwithdrawn participants ×100. ถอนconsentทั้งsessionไม่นำข้อมูลมาวิเคราะห์และรายงานจำนวน withdrawals อย่างเดียว. ไม่ตัดคนทำยากออก ไม่ใช้ค่าเฉลี่ย task completion แทน NFR20

Task timingรายงานเฉพาะข้อมูลที่มีstart/endถูกต้อง โดยแยกindependent/assisted/failed; ไม่แทน taskไม่ทำด้วย0วินาที. Errorcount/assistancecount/issuecodesระบุที่สังเกตจริง. หลังtasks ให้ questionnaire custom7items1–5 ไม่ใช่ SUS; ผู้เข้าร่วมข้ามitemได้ (null) รายงานN/median/mean/SDแต่ละitemพร้อมmissing. ห้ามสร้างคำพูดหรือคะแนน

## Data handling และการส่งผล

1. สำเนา templates ไป `experiments/usability/private/<study-id>/` (ignored). ใส่ participants.csv,observations.csv,questionnaire.csv และstudy.json ระบุstudy_id,date,build,environment,roles,fixture source. ใช้ UTF-8/LF; ISO8601 timestampsมีtimezone
2. consentต้อง `true`; withdrawn`true/false`; sourceต้อง `HUMAN_OBSERVED`. ไม่ใส่ชื่อ/PII/free-textcommentsในpublicCSV; ถ้ามีcommentโดยยินยอมเก็บprivateและownerตรวจลบPIIก่อนสรุปthemeแบบไม่อ้างบุคคล
3. รัน `python3 experiments/run.py usability --input experiments/usability/private/<study-id>`; importer failclosedเมื่อIDซ้ำ/role/status/scoreผิดรูปแบบ ไม่มีhumanfilesให้สถานะNOT_VERIFIED ไม่สร้างrows
4. ให้ownerตรวจ deidentified aggregate ก่อนส่งเพื่อ independent review. ไม่ commitprivate files. Reportจริงต้องระบุN/roles/proxies/withdrawals/missing/assistance/failures/environment/denominator/limitations. N<10ต้องแสดงtargetไม่ครบ; อัตราที่คำนวณได้ไม่ใช่หลักฐานเพียงพอผ่านgateนี้

Retention: ownerเก็บrawเฉพาะจนตรวจงานและรับคำขอลบ ใช้minimaldataไม่มีcontactmappingในrepo. การลบraw/ถอนconsentทำโดยownerตามคำร้อง;agentไม่สร้างรายชื่อหรือcontactmapping. รายงานaggregateไม่ระบุตัวตนไว้ตรวจซ้ำ
