# Synthetic academic demonstration

ใช้เฉพาะ instance ใหม่, credentials random แยก Carrier/Shipper/Administrator และบัญชี reviewer ที่ owner ส่งให้ส่วนตัว ไม่มี public Administrator credentials. Banner/route/impact ต้องบอก FIXTURE/SYNTHETIC เสมอ ห้ามกรอกข้อมูลจริงหรืออ้างว่าเป็นงานขนส่ง/CO2 savings ที่วัดจริง.

เตรียม schedule ด้วย approved seed ซึ่งกำหนด departure อนาคต7วันจากวันที่รัน ตรวจ manifest และวันนำเสนอจริงก่อนใช้งาน หากหมดอายุ/ถูกใช้งานแล้วสร้าง **instance ใหม่** และ fixture resources ใหม่ ไม่ reset/ลบ shared data หรือ bypass time constraints. ตาราง finite fixtures ใช้ coordinates ที่อนุมัติเท่านั้น; จุดอื่นอาจ unavailable ตามจริง.

Walkthrough: เปิด actual HTTPS URL → Carrier login/ตรวจรถและเที่ยว → Shipper อีก browser context สร้าง compatible synthetic request → เปรียบเทียบ Distance/Cost/Balanced ตาม server order → ตรวจredacted geometry/estimated freight/FIXTURE → ส่ง signed quote ที่ยังไม่หมดอายุ → Carrier accept → ดู contact/authorized evidenceตามสิทธิ์ → pickup/start delivery/delivered → Shipper history → scoped Impact null/zero/negativeพร้อมcoverage/provenance → Admin monitoringและระงับ/คืนสถานะเฉพาะบัญชี disposable ที่ไม่มีงานค้าง.

Pendingไม่reserve;acceptrevalidatesภายใต้writeguard. Quoteหมดอายุ10นาทีหรือrevisionเปลี่ยนให้ขอใหม่ ห้ามsubmitซ้ำอัตโนมัติหากnetworkerror. Confirmstateจากhistory/APIก่อนกดใหม่. Self/last-activeadminและaccountมีopenworkยังต้องถูกปฏิเสธ. Demo scenariosที่terminalแล้วไม่วนstatusกลับ ใช้resourceใหม่โดยapprovedAPIหรือinstanceใหม่.

Temporary tunnel: URL/processอาจเปลี่ยน,Macต้องเปิด,อย่าแชร์privilegedcredentials,publicusersสมัครได้เฉพาะCarrier/Shipper. ทดสอบอัตโนมัติใช้blankbasemapเพื่อไม่bulk-download OSM;manualmapviewต้องคงattributionและpolicy. ไม่ใช่proofของLIVErouting/productionuptime/humanusability.
