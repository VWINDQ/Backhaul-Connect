# MVP Wireframes — PG-01–17

Low-fidelity annotated layouts; `{value}` หมายถึง server data slot ไม่มีตัวเลขหรือแผนที่จำลองเป็นผลจริง ทุก protected page ใช้ shell จาก 02; `|` แบ่ง columns, `→` คือ navigation/action ที่วางแผนไว้ ไม่ใช่ปุ่มที่ใช้งานได้แล้ว

## Responsive rules

| Viewport | Layout | Interaction |
|---|---|---|
| Mobile 375px (base <768) | 16px gutters, one column, full-width forms/cards; map min240px | menu drawer; actions stack; sticky quote CTA มีพื้นที่เผื่อ safe area และไม่บัง validation/attribution |
| Tablet 768px (768–1023) | 24px gutters, rail72px; two-column summary, forms single main column | map below list/detail; filters wrap; no hover-only action |
| Desktop 1440px (≥1024) | sidebar240px, gutters32px; summary/table/detail columns | split list/map หรือ form/help; optional sticky summary ใน viewport |

ตารางมี critical columns เสมอ ถ้าเกินพื้นที่ให้ card layout; admin wide table scroll เฉพาะ region ที่มีชื่อและ keyboard access หน้าไม่เกิด horizontal overflow วันที่/Thai long labels wrap ได้ ที่ zoom200% actions และ dialog ยังเข้าถึงได้

## PG-01 Landing — FR-01/02

```text
[Brand]                                 [เข้าสู่ระบบ]
[หารถเที่ยวกลับที่เหมาะกับสินค้าของคุณ] | [illustrative route schematic]
[สมัครผู้ส่งสินค้า] [สมัครผู้ขนส่ง]       | [ข้อความ: ภาพอธิบายแนวคิด]
[สร้างคำร้อง] → [เปรียบเทียบ] → [รอการยืนยัน]
[ขอบเขตสินค้า/ราคาเป็นประมาณการ] [Footer]
```

Tablet hero 2 columns แบบแคบ; mobile text → role CTAs → illustration → steps ไม่มี savings counters ที่ไม่มีหลักฐาน

## PG-02 Auth — FR-01–03

```text
[Brand / กลับหน้าแรก]
[Login | Register] centered max480px
[error summary]
Register: [Carrier/Shipper role] [name] [email] [phone] [password]
Login: [email] [password] [show password]
[primary submit] [switch login/register]
```

Tablet/mobile full-width card; success registration → login พร้อม email ไม่มี auto-login หรือ Admin choice Login failure generic, 429 retry information, CSRF refresh flow ตาม 05 ไม่มี forgot-password CTA เพราะไม่มี approved API

## PG-03 Profile — FR-04

```text
[ข้อมูลส่วนตัว]
[email read-only] [role read-only]
[name] [phone]
[บันทึก] [ผลบันทึก/409 conflict]
```

Form max800px ทุกขนาด; mobile stack labels/controls; rowVersion มาจาก GET `/me` conflict ให้โหลดข้อมูลใหม่ก่อนส่ง ไม่ overwrite เงียบ

## PG-04 Carrier Dashboard — FR-10/31/41/46

```text
[ภาพรวมผู้ขนส่ง]                         [ประกาศเที่ยวรถ]
[pending count*] [current trips*] [completed shipments]
[เที่ยวรถล่าสุด + status + departure] | [คำขอที่รอพิจารณา]
[ไปเที่ยวรถทั้งหมด]                    | [ไปคำขอจอง]
[metric scope/asOf/assumptions]
```

`*` ใช้ total ของ filtered server query ที่รับรองเท่านั้น ไม่รวม first-page items เป็น total Tablet summary2 columns; mobile summary/list stack; no vehicle state → CTA PG-05; API ย่อยล้มเหลวแสดงเฉพาะ card error

## PG-05 Vehicles — FR-05–08

```text
[ยานพาหนะของฉัน] [เพิ่มรถ]
[plate | type | max kg/m³ | categories | active | edit/deactivate]
[pagination]
[create/edit panel: plate,type,max weight/volume,categories]
[บันทึก] [ยกเลิก]
```

Desktop panel/dialog max640; tablet full panel; mobile full-screen dialog/cards with type/capacity/status/actions ไม่มี hard delete; deactivate ต้อง confirm และรองรับ open-work blocker

## PG-06 Trip Form — FR-09–12

```text
[สร้าง/แก้เที่ยวรถ] [back]
[vehicle selector (read-only on edit)] | [vehicle capacity reference]
[origin label/coordinates]             | [map picker + attribution]
[destination label/coordinates]        | [own markers only]
[departure] [latest arrival] (Bangkok)
[advertised kg/m³] [optional known original load kg/m³]
[max detour km] [base THB] [THB/km]
[error summary] [บันทึกเที่ยวรถ]
```

Tablet/mobile map below coordinate fields, groups stacked; clear originalLoad option sends null เท่านั้น ไม่เปลี่ยนค่าที่ unknown เป็น0 Overlap/expired/blocked edits link back refreshed detail

## PG-07 My Trips — FR-10–13

```text
[เที่ยวรถของฉัน] [สร้างเที่ยวรถ]
[status filter]
[route | departure/arrival | remaining kg/m³ | status | view/edit/cancel]
[pagination]
[selected detail: original schedule, price policy, capacity, related bookings]
```

Tablet reduce optional columns; mobile cards route → time → capacity → status → actions Cancel confirm; edit only eligible OPEN/no outstanding booking, final server authority

## PG-08 Incoming Requests — FR-31–34

```text
[คำขอจองที่เข้ามา] [status=PENDING filter]
[booking list + pagination] | [selected booking snapshot]
                            | cargo/windows/approximate pickup/dropoff
                            | quoted amount + policy + source
                            | [ยืนยันรับงาน] [ปฏิเสธ] → confirmation
```

Tablet list above detail; mobile cards → detail route (PG-13 detail reusable) ไม่มี pending contacts/exact cross-party pins Accept success เปลี่ยน detail หลัง refetch; conflict ไม่แสดง success toast

## PG-09 Shipper Dashboard / Requests — FR-14–17/38/41/46

```text
[ภาพรวมผู้ส่งสินค้า] [สร้างคำร้อง]
[open requests*] [current bookings*] [completed shipments]
[own requests status filter + pagination]
[cargo | pickup/dropoff | pickup window | status | find match/edit/cancel]
[current booking link → tracking] [impact scope/assumptions]
```

Tablet summary2 columns; mobile cards; request detail expanded from row เก็บ full cargo/time/budget/detour OPEN เท่านั้นไป matching; expired ไม่เสนอจอง

## PG-10 Request Form — FR-14–17

```text
[สร้าง/แก้คำร้อง]
[cargo name] [GENERAL/AGRICULTURAL] [kg] [m³]
[declarations: ไม่อันตราย / ไม่ต้องควบคุมอุณหภูมิ]
[pickup label/lat/lon] [dropoff label/lat/lon] | [map picker]
[earliest/latest pickup] [delivery deadline]
[budget THB] [max detour km]
[บันทึกคำร้อง] [ยกเลิก]
```

Tablet/mobile field groups → map → time → budget, full labels; ไม่ส่ง negative declarations เป็น true; unsupported cargo error; nested replacement patch ส่ง object ครบตาม TC-08

## PG-11 Matching Results — FR-18–24

```text
[คำร้อง {id}: cargo/window/budget] [กลับคำร้อง]
[Balanced default | Distance | Cost] [วิธีคิดคะแนน]
[evaluatedAt + source + evaluated/eligible/unavailable counts]
[partial routing banner if applicable]
[ranked MatchCard: rank/type, score/100, price, detour, capacity, ETA]
[expand factors/weights/denominator] [เปรียบเทียบเส้นทาง → PG-12]
```

Desktop cards with side request summary; tablet summary above; mobile single cards/radio selector wraps Strategy changes clear stale selection/quote, latest response wins; empty successful search แตกต่างจาก all routing failed ไม่มี custom rank sort

## PG-12 Route Comparison — FR-25–30

```text
[กลับผลจับคู่] [request/trip + strategy]
[authorized map, original dashed/new solid] | [original/new/detour km]
[legend/source/privacy note/attribution]    | [pickup start/delivery complete ETA]
                                           | [base + detour×rate = quote THB]
                                           | [expiry time/countdown]
                                           | [ส่งคำขอจอง] → confirm
[textual route sequence + score explanation + routing limitations]
```

Tablet map → summary; mobile summary essentials → map → price/CTA sticky with reserved space Geometry null/redacted shows reason, no straight-line road fallback; source FIXTURE label stays visible; countdown expiry prevents submit but does not expire an already submitted booking

## PG-13 My Bookings / Detail — FR-30–36

```text
[การจองของฉัน] [status filter]
[id | cargo | route area | quoted amount | status | open] [pagination]
[detail: immutable cargo/windows/price snapshot]
[allowedActions controls] [ติดตามการขนส่ง → PG-14]
[contacts only if visibility permits] [cancel confirmation]
```

Tablet list then detail; mobile cards and dedicated detail view; Pending label “รอยืนยัน” ไม่ใช่ reserved Carrier pending มี reject/accept ไม่มี cancel; Shipper pending cancel ได้ตาม server allowedActions

## PG-14 Tracking — FR-37–40

```text
[Booking {id}] [current status] [รีเฟรช]
[manual update notice + latest fetched time]
[timeline PENDING → ACCEPTED → PICKED_UP → IN_TRANSIT → DELIVERED]
[actual events: actor/time/reason, paginated ascending event ID]
[authorized route/contact summary]
[carrier next permitted transition → confirmation]
```

แสดง future steps แบบ “ยังไม่ถึงขั้นตอน” แยกจาก audit events; cancelled/rejected terminal branch ใช้ actual events Tablet/mobile vertical timeline; no animated vehicle, live location, chat หรือ after-pickup recovery command

## PG-15 Analytics — FR-41–46/50

```text
[ผลกระทบโดยประมาณ] [from/to filter]
[scope + asOf + sourceKinds]
[completed] [success rate/cohort] [weight/volume utilization]
[cost savings THB] [CO₂ avoided kg / N/A]
[coverage + original-load known/unknown + baseline provenance/assumptions]
```

Desktop3 metric columns/table; tablet2; mobile1; ไม่มี speculative time-series endpoint จึงไม่ออกแบบ trend graph Null แสดง “ข้อมูลไม่เพียงพอ” และ missing assumption; negative estimate แสดง signed value ไม่ clamp

## PG-16 Admin Dashboard — FR-49–50

```text
[ภาพรวมระบบ] [system analytics → PG-15]
[read-only tabs: Trips | Requests | Bookings]
[status + pagination] [operational projection table/detail]
[approximate areas / no contacts] [source/coverage context]
```

Tablet tabs wrap, table scroll region; mobile resource cards; ไม่มี accept/cancel/edit shipment แทนสมาชิก Operational totals รอ contract เช่นเดียวกับ member dashboards

## PG-17 Users — FR-47–48

```text
[จัดการผู้ใช้]
[user list: name/email/role/status] [pagination]
[เลือกผู้ใช้ → profile information permitted by admin DTO]
[ระงับบัญชี | เปิดใช้งานอีกครั้ง] → confirmation
[blocker ACCOUNT_HAS_OPEN_WORK / success refetch]
```

Tablet compact table; mobile cards; ไม่มี role edit, delete account, impersonation หรือ search API ที่ยังไม่ได้ระบุ หากเพิ่ม status/search filter ต้องรอ contract confirmation ไม่ filter first page ให้ดูเหมือนผลครบ

## Universal states

ทุกหน้าใช้ [04-states-and-interactions.md](04-states-and-interactions.md): skeleton ตาม layout, first-use/no-results แยกกัน, scoped error พร้อม retry/read-only recovery, successful mutation จาก server response+refetch; protected 401/403/404 ใช้ safe states ไม่เผยข้อมูลเจ้าของอื่น
