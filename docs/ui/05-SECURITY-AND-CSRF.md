# Security and CSRF

Client ใช้ shared promise สำหรับ first CSRF, generation สำหรับทิ้งผลล่าช้า, และ auth transition สำหรับรอการ rotate ก่อนปล่อย writes. 401 ล้าง token/cache ตาม session lifecycle ส่วน 403 ไม่ replay. Token อยู่ใน memory. Coverage ปัจจุบันเป็น isolated HTTP mocks และยังไม่ยืนยัน real filters หรือ atomicity ข้าม browser tabs
