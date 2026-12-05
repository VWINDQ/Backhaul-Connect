# Task sheets — synthetic local study

ผู้ดำเนินการให้บัญชีและโจทย์ที่เตรียมไว้ ผู้เข้าร่วมไม่ใช้ข้อมูลจริง เริ่มจากauthenticated workspace. Core role setอยู่ในprotocol; optional tasksแยกชัดเจน

| Task | โจทย์ให้ผู้เข้าร่วม | หลักฐานจบtask |
|---|---|---|
|U1 Carrier|เพิ่มรถบรรทุกสำหรับรับสินค้าGENERALด้วยทะเบียนสังเคราะห์ที่กำหนด น้ำหนักสูงสุด1000kg ปริมาตร5m3|เห็นรถที่เพิ่งสร้างและค่าความจุถูกต้อง ไม่ duplicate|
|U2 Carrier|ประกาศเที่ยวรถใช้รถจากU1 ตามต้นทาง/ปลายทางและวันเวลาfutureที่ให้ พื้นที่ว่าง600kg/2.4m3,maxdetour50km,base1700THB,rate20THB/km|เที่ยวOPENในรายการของตน ค่าตรงโจทย์ ไม่มีoverlap|
|U3 Shipper|สร้างคำขอสินค้าGENERAL300kg/1.2m3,pickup/dropoffและtimewindowที่ให้,budget2500THB,maxdetour50km|คำขอOPENในรายการของตนและค่าถูกต้อง|
|U4 Shipper|ใช้คำขอfixtureที่ให้ เปรียบเทียบDistance/Cost/Balanced แล้วอธิบายเหตุผลในการเลือกรายการ|เปิดผลครบ3strategies ระบุtrade-offโดยไม่ถูกชี้คำตอบ ไม่ต้องเลือกstrategyใดให้ถือว่าถูก|
|U5 Shipper|ดูรายละเอียดrouteและส่งคำขอจองรายการที่เลือก|PENDINGbookingเกิดจริง แยกestimatedprice/quoteexpiry และเข้าใจgeometryก่อนacceptอาจถูกredact;ไม่อ้างแผนที่FIXTUREว่าLIVE|
|U6 Carrier|รับbookingที่เตรียมไว้ แล้วอัปเดตpickup/startdelivery/deliveredโดยลำดับที่ระบบอนุญาต|เห็นDELIVEREDและhistoryตรงลำดับ เป็นlifecycle simulationเท่านั้น ไม่ใช่ส่งจริง|
|U7 Both|เปิดImpactของตนในช่วงเวลาที่กำหนด และอธิบายmatching/cost/CO2/null/zero|แยกnullว่าข้อมูลไม่พอจาก0จริง ระบุผลเป็นmodeledestimate/fixtureหรือLIVEตามlabel ไม่อ้างลดมลพิษจริง;คำตอบบันทึกissuecodeเมื่อเข้าใจผิด|

Timeout10นาที/task. ห้ามบอกตำแหน่งปุ่มจนกว่าจะบันทึกassistance. U6ใช้pairedshipperที่ผู้ดำเนินการเตรียมPENDINGไว้ก่อน ไม่ขึ้นกับความสำเร็จของผู้เข้าร่วมอีกคน. U7ควรมีทั้งค่าที่มีbaselineและmissingbaseline พร้อมnegativeestimateexampleในsyntheticfixture;ไม่แสดงคำตอบนำก่อนทำ. หากsetupไม่พร้อมให้บันทึกtechnicalissueและงดclaimผลtask
