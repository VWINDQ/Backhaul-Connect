# Product Direction and User Journeys

## Visual and product direction

ใช้แนวทาง professional logistics SaaS: navy navigation, off-white workspace, white operational cards, teal primary action เน้นงานที่ต้องทำต่อ สถานะ เวลา ความจุ และเหตุผลของคะแนน มากกว่าภาพตกแต่งหรือ KPI ที่ไม่มีข้อมูล ภาษาไทยสำหรับผู้ใช้ หน่วย kg/m³/km/THB และ English identifiers สำหรับทีมพัฒนา

ลำดับการอ่าน: page title + context → next action → operational list/detail → supporting map/score/assumptions หนึ่ง primary action ต่อบริบท ไม่ใช้ marketing statistics ที่ยังไม่พิสูจน์ แผนที่ช่วยตัดสินใจและมี textual equivalent เสมอ

## Information architecture

| Role | Main navigation | Default entry | Shared |
|---|---|---|---|
| Guest | Landing, Login, Register | PG-01 | PG-02 เลือก Carrier/Shipper เท่านั้น |
| Carrier | Dashboard, Vehicles, Trips, Incoming, Bookings, Analytics | PG-04 | Profile, Logout; Tracking จาก booking |
| Shipper | Dashboard/Requests, Bookings, Analytics | PG-09 | Matching จาก own request; Profile, Logout |
| Administrator | Operations, Users, System Analytics | PG-16 | Profile, Logout; ไม่มี accept/edit shipment |

PG-09 รวม request list/detail จึงไม่สร้าง page requirement ใหม่ PG-13 รวม booking detail; PG-16 ใช้ tabs Trips/Requests/Bookings สำหรับ monitoring PG-15 ใช้ role-scoped own impact หรือ system impact สำหรับ Admin ตาม permission matrix ไม่เรียก `/impact/me` ใน Admin session

Proposed browser routes (ไม่ใช่ API changes): `/`, `/login`, `/register`, `/profile`, `/carrier`, `/carrier/vehicles`, `/carrier/trips/new`, `/carrier/trips/:id/edit`, `/carrier/trips`, `/carrier/incoming`, `/shipper`, `/shipper/requests/new`, `/shipper/requests/:id/edit`, `/shipper/requests/:id/matches`, `/shipper/requests/:id/matches/:tripId/route`, `/bookings`, `/bookings/:id`, `/bookings/:id/tracking`, `/analytics`, `/admin`, `/admin/users` ตรวจ `/me` ก่อน render protected content; route guard ช่วย UX แต่ไม่แทน backend authorization

## Carrier journey — UC-04/05/11–16/17

1. PG-02 login → PG-04 เห็น next steps; หากยังไม่มีรถ ให้ไป PG-05 เพิ่มรถก่อน
2. PG-05 เพิ่มรถพร้อม max capacity, vehicle type, supported cargo → PG-06 ประกาศ available capacity ของเที่ยวจริง ไม่เติม maximum เป็น available โดยอัตโนมัติ
3. PG-06 กำหนด origin/destination, departure/latest arrival, detour/base/rate → PG-07 ตรวจ OPEN และ schedule; overlap/blocked edit แสดงเหตุผลและ refetch
4. PG-08 เลือก PENDING อ่าน cargo/windows/quoted price และ approximate pickup/dropoff; contacts ยังไม่มี → confirm accept หรือ reject
5. Accept สำเร็จ refetch booking/trip/list; pending อื่นถูก server reject; 409 แสดงผลปัจจุบัน, STALE_QUOTE ให้ Shipper rematch, 503 แสดง retry เมื่อยัง valid โดยไม่แสดง accepted
6. PG-14 ยืนยัน pickup → start delivery → delivered ทีละขั้น อัปเดตด้วยมือ ไม่แสดงรถเคลื่อนที่/GPS
7. PG-15 ตรวจ completed shipments และข้อมูล estimate/coverage ที่มีจริง

Trace: US-04–10; FR-05–13,31–46; AC-07–15,20–22,44–68

## Shipper journey — UC-06–10/14/16/17

1. PG-02 register (ไม่มี auto-login) → login → PG-09 create request
2. PG-10 cargo/category/positive weight-volume, false hazardous/temperature declarations, pickup/dropoff/windows/budget/detour → server returns OPEN
3. PG-11 Balanced default → ดู ranked candidates, score explanation และ partial-routing notice; เปลี่ยน Distance/Cost เรียก server ใหม่ ไม่ sort จาก rounded score
4. PG-12 เปรียบเทียบ original/new geometry เฉพาะที่ได้รับอนุญาต พร้อม source, generalized carrier endpoints, ETA/price และ quote expiry; geometry unavailable ยังดู authoritative metrics ได้
5. Submit valid quote → PG-13 PENDING พร้อมข้อความ “ส่งคำขอแล้ว รอผู้ขนส่งยืนยัน”; ไม่บอกว่าจองสำเร็จหรือหัก capacity
6. Accepted → PG-14 timeline และ authorized contacts; cancel เฉพาะ allowedActions ก่อน pickup; หลัง pickup ไม่เสนอ cancellation
7. STALE_QUOTE/competing booking/expiry → refetch request; rematch เฉพาะเมื่อ OPEN ถ้า EXPIRED ให้กลับไปจัดการคำร้อง ไม่ย้อน status ฝั่ง client

Trace: US-11–19; FR-14–30,35–46; AC-16–19,21–45,49–55,57–68

## Administrator journey — UC-18–20

1. Admin ที่ bootstrap โดย backend login → PG-16 ดู operational read-only lists/summary; ไม่มี public Admin registration
2. PG-17 เปิด users → suspend confirmation บอกผลต่อการใช้งาน → ACCOUNT_HAS_OPEN_WORK แสดง blocker โดยไม่เปลี่ยน badge
3. Suspend สำเร็จ refetch; reactivate ผ่าน command และ refetch; ตรวจว่า session ของบัญชีที่ระงับใช้ต่อไม่ได้
4. PG-16/15 ตรวจ aggregate scope, time range, asOf, N/A/negative estimates และ source separation โดยไม่เข้าถึง private owner APIs แทนผู้ใช้

Trace: US-20–22; FR-47–50; AC-69–76; DR-11, TC-04/12
