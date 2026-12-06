# คู่มือผู้ใช้ Backhaul Connect (MVP)

ระบบสาธิตใช้ข้อมูลสังเคราะห์และ routing mode FIXTURE ไม่ใช่การขนส่งจริง เปิด HTTPS URL ที่ owner แจ้ง ตรวจ banner ก่อนเริ่ม บัญชีและรหัสผ่านรับจาก owner ส่วนตัว หรือสมัครเฉพาะ Carrier/Shipper ด้วยข้อมูลทดสอบ ห้ามใช้ข้อมูลลูกค้าจริง ไม่มี public admin registration/password reset.

Carrier: หลัง login เข้า “ภาพรวมผู้ขนส่ง” → รถของฉันเพื่อเพิ่มรถ ระบุความจุน้ำหนัก/ปริมาตรและประเภทสินค้าที่รองรับ → เพิ่มเที่ยวรถ กำหนดจุดต้นทาง/ปลายทาง เวลาออก/ถึง ความจุที่เสนอ ระยะอ้อมและราคา → ตรวจ “คำขอจอง” ก่อนรับ/reject. เวลาในformเป็นเวลาไทย;APIเก็บUTC. ต้องไม่มีvehicle scheduleซ้อนและไม่เกินความจุ. รถ/เที่ยวที่มีงานผูกอยู่ไม่สามารถปิด/ยกเลิกโดยข้ามกฎได้.

Shipper: “สร้างคำร้อง” ระบุสินค้า/ประเภท น้ำหนัก/ปริมาตร จุดรับส่ง เวลา งบและระยะอ้อม → บันทึก → “หาเที่ยวรถ”. เปลี่ยน Distance/Cost/Balancedเพื่อดูอันดับที่serverคำนวณ ไม่มีการการันตีว่าจะพบเที่ยว. ตรวจ source FIXTURE/LIVEและpartial/unavailableก่อนเปรียบเทียบ. พิกัด/geometryที่ยังไม่อนุญาตถูกปิดบัง;FIXTUREอาจไม่มีgeometryแม้acceptแล้ว. “ส่งคำขอจอง”ใช้quote10นาที;หมดอายุ/ข้อมูลเที่ยวเปลี่ยนให้ “ขอราคาใหม่”.

Booking: PENDINGรอCarrierไม่reservecapacity;acceptสำเร็จจึงreserveและปฏิเสธคู่แข่งpendingตามกฎ. Carrierดำเนิน “ยืนยันรับสินค้า” → “เริ่มนำส่ง” → “ยืนยันส่งมอบ”;Shipperติดตามtimeline/history. ยกเลิกได้เฉพาะสถานะ/เจ้าของที่อนุญาต;ระบบคืนcapacityครั้งเดียวตามกฎ. ไม่มีliveGPS/payment. ถ้าnetworkขัดข้องตรวจรายการก่อนsubmitซ้ำ.

Impact Analytics: เลือก “ดูผลลัพธ์การขนส่ง” หรือAdmin “ผลลัพธ์ระบบ”,เลือกช่วงเวลาไทยที่from<toและไม่เกินasOf. แสดงN/Aเมื่อข้อมูล/denominatorขาด,0คือวัดนับได้เป็นศูนย์,ค่าติดลบคงไว้. ตัวเลขFIXTUREเป็นestimateจากsyntheticassumptionsไม่ใช่savingsที่วัดจริง;อ่านcoverage/provenanceและsourceแยกกัน.

Administrator: ใช้บัญชีส่วนตัวที่operatorเตรียม → monitoringเที่ยว/คำร้อง/การจอง/impact → “บัญชีผู้ใช้”เพื่อระงับ/คืนสถานะเฉพาะเมื่อกฎอนุญาต. Monitoringยังapproximate/redacted;สิทธิ์adminไม่ยกเว้นbusinessrules. ระงับตัวเอง/lastactiveadminหรือบัญชีมีopenworkไม่ได้. ไม่มีการตั้งรหัสผ่านใหม่/ล้างข้อมูลผ่านUI.

ออกจากระบบด้วยปุ่มlogoutและปิดcontextที่แชร์เครื่อง. Backendrestartทำให้sessionหาย ต้องloginใหม่.403อาจเกิดCSRFเก่าหลังอีกtabเปลี่ยนบัญชี:reloadและตรวจidentityก่อนทำรายการ ไม่retrymutationอัตโนมัติ.401loginใหม่;404ทรัพยากรอาจไม่มีหรือไม่ใช่ของคุณ;409ตรวจสถานะ/rowVersion/quoteใหม่;429หยุดและรอwindowตามระบบ ห้ามเพิ่มloop. แผนที่ล่มไม่แปลว่าระยะทางเป็นศูนย์;ตรวจroutingstatusและfixturetuples. TemporaryURLล่มให้ownerตรวจMac/network/process.

ใช้keyboardTab/skiplinkและlabelledformsได้;responsiveตรวจ375/768/1440. Actual Safari/Edge/VoiceOverและhumanusabilityไม่ได้รับการยืนยันในรอบนี้. NFR-20ยังWAIVEDสำหรับMVP ผู้เข้าร่วมจริง0คน ไม่ใช่PASS.
