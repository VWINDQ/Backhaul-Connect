# Phase 6 API integration matrix

ตรวจจาก approved OpenAPI ที่ commit `2f42bf7def6490a4c8a113ccffccf4f511956878` พบ 42 operations ตารางระบุเป้าหมายการเชื่อมและยังไม่ใช่ผล integration test

| Method | Path | Operation ID | Page/workflow | Status |
|---|---|---|---|---|
| GET | `/api/v1/auth/csrf` | `getCsrf` | PG-02 | วางแผน |
| GET | `/api/v1/health` | `health` | Infrastructure | วางแผน |
| POST | `/api/v1/auth/register` | `register` | PG-02 | วางแผน |
| POST | `/api/v1/auth/login` | `login` | PG-02 | วางแผน |
| POST | `/api/v1/auth/logout` | `logout` | Infrastructure | วางแผน |
| GET | `/api/v1/me` | `getProfile` | PG-03 | วางแผน |
| PATCH | `/api/v1/me` | `editProfile` | PG-03 | วางแผน |
| POST | `/api/v1/vehicles` | `createVehicle` | PG-05 | วางแผน |
| GET | `/api/v1/vehicles` | `listVehicle` | PG-04/PG-05/PG-06 | วางแผน |
| GET | `/api/v1/vehicles/{id}` | `getVehicle` | PG-05 | วางแผน |
| PATCH | `/api/v1/vehicles/{id}` | `editVehicle` | PG-05 | วางแผน |
| POST | `/api/v1/vehicles/{id}/deactivate` | `deactivateVehicle` | PG-05 | วางแผน |
| POST | `/api/v1/trips` | `createTrip` | PG-06 | วางแผน |
| GET | `/api/v1/trips` | `listTrip` | PG-04/PG-07 | วางแผน |
| GET | `/api/v1/trips/{id}` | `getTrip` | PG-06/PG-07 | วางแผน |
| PATCH | `/api/v1/trips/{id}` | `editTrip` | PG-06 | วางแผน |
| POST | `/api/v1/trips/{id}/cancel` | `cancelTrip` | PG-07 | วางแผน |
| POST | `/api/v1/requests` | `createRequest` | PG-10 | วางแผน |
| GET | `/api/v1/requests` | `listRequest` | PG-09 | วางแผน |
| GET | `/api/v1/requests/{id}` | `getRequest` | PG-09/PG-10 | วางแผน |
| PATCH | `/api/v1/requests/{id}` | `editRequest` | PG-10 | วางแผน |
| POST | `/api/v1/requests/{id}/cancel` | `cancelRequest` | PG-09 | วางแผน |
| POST | `/api/v1/bookings` | `submitBooking` | PG-12 | วางแผน |
| GET | `/api/v1/bookings` | `listBooking` | PG-04/PG-08/PG-09/PG-13 | วางแผน |
| GET | `/api/v1/bookings/{id}` | `getBooking` | PG-08/PG-13/PG-14 | วางแผน |
| POST | `/api/v1/bookings/{id}/accept` | `acceptBooking` | PG-08/PG-13 | วางแผน |
| POST | `/api/v1/bookings/{id}/reject` | `rejectBooking` | PG-08/PG-13 | วางแผน |
| POST | `/api/v1/bookings/{id}/cancel` | `cancelBooking` | PG-13 | วางแผน |
| POST | `/api/v1/bookings/{id}/pickup` | `pickupBooking` | PG-14 | วางแผน |
| POST | `/api/v1/bookings/{id}/start-delivery` | `startdeliveryBooking` | PG-14 | วางแผน |
| POST | `/api/v1/bookings/{id}/deliver` | `deliverBooking` | PG-14 | วางแผน |
| GET | `/api/v1/bookings/{id}/history` | `bookingHistory` | PG-14 | วางแผน |
| GET | `/api/v1/requests/{id}/matches` | `findMatches` | PG-11 | วางแผน |
| GET | `/api/v1/requests/{id}/matches/{tripId}/route` | `compareRoute` | PG-12 | วางแผน |
| GET | `/api/v1/impact/me` | `ownImpact` | PG-04/PG-09/PG-15 | วางแผน |
| GET | `/api/v1/admin/users` | `adminUsers` | PG-17 | วางแผน |
| GET | `/api/v1/admin/trips` | `adminTrips` | PG-16 | วางแผน |
| GET | `/api/v1/admin/requests` | `adminRequests` | PG-16 | วางแผน |
| GET | `/api/v1/admin/bookings` | `adminBookings` | PG-16 | วางแผน |
| POST | `/api/v1/admin/users/{id}/suspend` | `suspendAccount` | PG-17 | วางแผน |
| POST | `/api/v1/admin/users/{id}/reactivate` | `reactivateAccount` | PG-17 | วางแผน |
| GET | `/api/v1/admin/impact` | `systemImpact` | PG-15/PG-16 | วางแผน |

ใช้ same-origin proxy และ session cookie ของ backend รวม CSRF ฝั่ง client แบบ single-flight ตาม incident report เก็บ ID, rowVersion และ decimal เป็น strings คงลำดับ matching จาก server และใช้ quote จาก exact route response กรณี geometry เป็น null ให้แสดงข้อมูลประมาณที่ได้รับอนุญาตและไม่สร้าง route ทดแทน

Handoff เดิมใน docs/17 กล่าวถึงสถานะก่อน merge หลักฐาน Git ปัจจุบันยืนยันว่า commit ที่ผู้ใช้อนุมัติรวม patch Phase 5 และ incident fix แล้ว จึงยึด contract จาก commit นี้
