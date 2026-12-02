# Page and route map

PG-01 /, PG-02 /login และ /register, PG-03 /profile.

## 6.3 Carrier
- PG-04: `/carrier` ภาพรวม ยอดรวมจาก API และผลกระทบ 30 วัน
- PG-05: `/carrier/vehicles`, `/new`, `/:id`, `/:id/edit` จัดการรถ
- PG-06/07: `/carrier/trips`, `/new`, `/:id`, `/:id/edit` ประกาศและจัดการเที่ยวรถ
- PG-08: `/carrier/incoming`, `/:id` จัดการคำขอที่รอตอบกลับ

## 6.4 Shipper
- PG-09: `/shipper` แสดงคำร้องที่เปิด การจองที่กำลังดำเนินการ และ personal impact จาก API
- PG-10: `/shipper/requests` และ routes ลูก `/new`, `/:id`, `/:id/edit` สำหรับจัดการคำร้อง
- PG-11: `/shipper/requests/:id/matches` จัดอันดับตามผล Backend เมื่อเลือก Balanced, Distance หรือ Cost

## 6.5 Maps, booking and tracking
- PG-12: `/shipper/requests/:id/matches/:tripId?strategy=…` เปรียบเทียบเส้นทางและราคา เปิดแผนที่โดยเคารพ privacy
- PG-13: `/shipper/bookings`, `/carrier/bookings` และ `/:id` สำหรับรายการและรายละเอียดการจอง
- PG-14: `/shipper/bookings/:id/tracking`, `/carrier/bookings/:id/tracking` สำหรับประวัติสถานะ และคำสั่งที่ Backend อนุญาตเฉพาะ Carrier

## 6.6 Impact and Administration
- PG-15: `/carrier/impact`, `/shipper/impact` และ `/admin/impact` แสดงรายงานตามบทบาทและช่วงเวลา
- PG-16: `/admin` ตรวจเที่ยวรถ คำร้อง และการจอง
- PG-17: `/admin/users` ตรวจและจัดการสถานะบัญชี
