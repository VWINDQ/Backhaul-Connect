# States and Interaction Specification

## Common feedback matrix

| State | UI and recovery | Applies |
|---|---|---|
| Initial loading | skeleton ตาม content; aria-busy; ไม่แสดง 0/empty ก่อน response | PG-03–17 |
| Refreshing | คง content ที่ยัง permitted พร้อม “กำลังอัปเดต”; block stale quote/action ระหว่าง resource revalidation | lists/detail/maps |
| First use | message + authorized next action เช่น เพิ่มรถ/สร้างคำร้อง | PG-04/05/07/09/13 |
| Empty filter | “ไม่พบรายการในสถานะนี้” + clear filter; pagination totals จาก server | resource lists/admin |
| No matches | 200 empty, no routing unavailable: “ยังไม่พบรถที่ผ่านเงื่อนไข” + กลับคำร้อง | PG-11 |
| Partial matching | 200 partial พร้อม evaluated/eligible/unavailable counts + retry search; rank เฉพาะผลที่ประเมินได้ | PG-11 |
| All route failures | 503 “ข้อมูลเส้นทางไม่พร้อม” retry read; ไม่ใช้ empty-success หรือ fabricated metrics | PG-11/12 |
| Missing/redacted geometry | privacy/unavailable note, textual authoritative metrics; no synthetic road line | maps/booking |
| 400 | error summary + fieldErrors mapping; preserve inputs; no success; focus invalid field | all forms |
| 401 | clear private cache/quotes; login then safe own-route navigation; ไม่ replay mutation | protected pages |
| 403 | permission/CSRF message; verify session and fresh token; ไม่อ้างว่า business action สำเร็จ | all writes |
| 404 | generic unavailable resource; safe list link; ไม่บอกว่าเป็นของใคร | detail/deep links |
| 409 VERSION_CONFLICT | preserve draft separately; refetch latest; show reload/review before explicit resubmit | edit forms |
| 409 BOOKING_CONFLICT/INVALID_STATE | refetch booking/trip/request; show current status/reason; remove illegal controls | booking/resources |
| 409 STALE_QUOTE | refetch; pending may now REJECTED, request OPEN/EXPIRED; rematch only OPEN | PG-08/12/13 |
| 409 ACCOUNT_HAS_OPEN_WORK | keep actual account badge; blocker message, no bypass | PG-17 |
| 429 | display safe retry guidance/Retry-After when returned, retain input, no request loop | auth/matching |
| 500/network timeout on write | “ยังยืนยันผลไม่ได้” + read/refetch before user retries; no automatic replay | all commands |
| Success | explicit persistent state + polite announcement; only server-confirmed status, invalidate/refetch affected lists | all mutations |

Logout success clears session-bound caches and quote state, then public page; logout request uncertainty ต้องตรวจ session ก่อนแสดงผลสำเร็จ Empty analytics count0 เป็นค่าจริงเฉพาะเมื่อ API ส่ง0; null metric ใช้ N/A ไม่แปลง0

## Action/state rules

| Booking state | Carrier | Shipper | Contact visibility |
|---|---|---|---|
| PENDING | accept/reject | cancel | null; cross-party approximate locations |
| ACCEPTED | pickup/cancel | cancel | necessary name/phone and exact operational locations |
| PICKED_UP | start-delivery | read | permitted active contacts |
| IN_TRANSIT | deliver | read | permitted active contacts |
| DELIVERED | read history | read history | null, authorized exact historical locations |
| REJECTED/CANCELLED | read history | read history | null; cross-party geometry redacted |

ใช้ allowedActions จาก fresh BookingView เป็น UI source; ตารางนี้อธิบาย expected business flow ไม่แทน server guards/เวลา ห้าม client ส่ง arbitrary status Admin มี monitoring เท่านั้น Trip/Request edits ต้อง OPEN ไม่มี pending/active blocker และ fresh version; GET อาจแสดง effective EXPIRED แม้ worker ยังไม่ persist

Accept confirmation อธิบาย “ยืนยันรับงานนี้ และคำขออื่นของเที่ยวเดียวกันจะถูกปฏิเสธ” Cancel accepted อธิบาย release/reopen ขึ้นกับ server eligibility ไม่รับประกันว่าจะเปิดใหม่ ส่วน cancel pending ไม่อธิบายว่าคืน capacity เพราะยังไม่ reserve

## Quote and map rules

Quote 10-minute submit validity แสดง absolute Bangkok expiry และ countdown; recheck on tab focus/ก่อน submit, server authoritative. Token อยู่ memory ไม่ decode ราคาเอง, ไม่ใส่ URL/analytics/log/localStorage Refresh quote คือ re-evaluate route ผ่าน approved endpoint และให้ review อีกครั้ง ไม่ silent replacement

Display original/new metrics มาจาก API; detour price equation เป็นคำอธิบาย server values ไม่ใช่คำนวณราคาใหม่ Client ไม่สร้าง geometry จาก missing route; generalized grid แสดง shaded area ชื่อ “พื้นที่โดยประมาณ” ไม่วาง precise center pin ให้ดูเหมือนตำแหน่งจริง GeoJSON `[longitude,latitude]` ต้องแปลงเป็น Leaflet `[latitude,longitude]` ที่ adapter เดียว; tests ใช้ asymmetric coordinates

Leaflet map มี accessible region label, legend, zoom buttons/keyboard, textual location/route details และ visible attribution Tiles fail → textual fallback, ไม่แปลงเป็น routing failure หาก metrics ยังมีจริง ไม่ขอ browser GPS; ไม่มี geocoder dependency โดยปริยาย OSM attribution/tiles provider policy ต้องยืนยันก่อน deployment

Visibility ตาม TC-04 ทั้ง response, DOM, aria labels และ cache; เมื่อ terminal status/logout/role change ต้องล้าง previous private geometry/contact state ทันทีแล้ว render projection ใหม่ ไม่เก็บ hidden DOM จาก active stateไว้ แผนที่และ screenshot evidence ใช้ synthetic permitted dataเท่านั้น
