# Design System Specification

Draft tokens สำหรับ Phase 6 review ไม่ใช่ Tailwind configuration ที่ติดตั้งแล้ว

## Foundations

| Token | Value | Usage |
|---|---|---|
| color.brand.navy | #10263C | sidebar, heading, dark brand surface |
| color.brand.teal | #0C927F | brand accent/large graphic; ไม่ใช้ small white text บนสีนี้ |
| color.action | #087568 | primary button background with white text |
| color.action.hover | #065F55 | hover/pressed |
| color.canvas | #F5F7FA | workspace |
| color.surface | #FFFFFF | cards/forms |
| color.text | #10263C | body/heading |
| color.text.muted | #526277 | secondary text |
| color.border | #D8E0E8 | decorative separators |
| color.control.border | #728196 | input boundary on white |
| color.focus | #1D4ED8 | 3px keyboard outline, offset 2px |
| color.success | #166534 on #DCFCE7 | accepted/delivered + icon/text |
| color.warning | #854D0E on #FEF9C3 | pending, partial routing |
| color.danger | #B91C1C on #FEE2E2 | destructive/error |
| color.info | #1E40AF on #DBEAFE | transit/informational |

ตรวจ contrast ตาม WCAG AA: normal text ≥4.5:1, large text ≥3:1, essential controls/focus ≥3:1 กับ adjacent surface ก่อนใช้งานจริง Badge ทุกแบบใช้ label และ icon/shape ไม่อาศัยสี อย่าง pending ใช้ clock, delivered ใช้ check, cancelled/rejected ใช้ explicit label

Typography: `Noto Sans Thai`, `system-ui`, sans-serif (verify font license/package เมื่อ implementation; ไม่โหลด remote font ในงานนี้) body 16/26px, secondary 14/22px, label 14/22px medium, page title 28/38px semibold desktop และ 24/34px mobile, section 20/30px, metric 32/42px tabular numerals ไม่บังคับ letter spacing ภาษาไทย; ไม่ตัดวรรณยุกต์จาก fixed-height text boxes

Spacing scale 4,8,12,16,24,32,48,64px; control height min 44px; text area min 112px; card padding 24px desktop/16px mobile; radius input 8px/card 12px/dialog 16px; shadow เบาเฉพาะ floating surfaces; dense table row min 56px แต่รองรับข้อความหลายบรรทัด

Layout: 12-column desktop grid gap24, tablet 8 columns gap16, mobile 4 columns gap16; content max1440px; form max800px; readable text max72ch. Desktop sidebar 240px/topbar64px; tablet collapsed rail72px; mobile topbar56px พร้อม menu drawer ใช้ modal focus management ไม่เพิ่ม bottom navigation ซ้ำ

## Component inventory and contracts

| Component | Variants / content | Interaction / accessibility |
|---|---|---|
| Button | primary, secondary, ghost, destructive; default/loading/disabled | explicit verb, busy label, no repeat dispatch; disabled มีเหตุผลข้าง control |
| FormField | text/email/password/tel/decimal/date-time/select | visible label + unit/help/error IDs; required text; autocomplete ตาม field |
| DecimalField | kg/m³/km/THB | เก็บ raw string, decimal inputmode; ไม่ใช้ binary float คำนวณราคา; precision ตาม TC-02 |
| DateTimeField | Bangkok label + timezone | local input → explicit UTC; preserve six-digit server timestamps ที่ไม่ได้แก้ |
| LocationPicker | label/lat/lon + map | เลือก pin หรือกรอก coordinates ด้วย keyboard; ไม่บังคับ drag; no geocoding service assumed |
| CapacityPair | weight/volume, advertised/remaining | unit ทุกค่า; ไม่สรุป remaining เป็น vehicle maximum |
| StatusBadge | all server enums | Thai label + enum mapping; UNKNOWN แสดงข้อมูลไม่รองรับ ไม่เดา state |
| DataTable / ResourceCard | paginated, status, actions | caption/headers, focusable row link; mobile card เก็บ critical fields |
| StrategySelector | Balanced/Distance/Cost | radio group มีชื่อ/คำอธิบาย; selected ตรง response; Arrow keys |
| MatchCard | server rank, score, price, detour, ETA, capacity | whole-card ไม่เป็น nested button; dedicated detail link |
| ScoreBreakdown | factors, weights, denominator, total | textual table รองรับ chart equivalent; “คะแนนความเหมาะสม ไม่ใช่โอกาสสำเร็จ” |
| RouteLegend / MapPanel | original dashed navy, new solid teal | legend/text source LIVE/FIXTURE, attribution; geometry-null state |
| QuoteSummary | amount/base/rate/detour, expiry | token opaque in memory; no token in URL/log/storage; expired blocks submit |
| ConfirmationDialog | accept/reject/cancel/deactivate/suspend | title, consequence, cancel/confirm; focus trap/Escape/return focus; no auto-confirm |
| BookingTimeline | event list ordered server event ID | status/time/actor/reason; SYSTEM label; no fabricated event |
| MetricCard / CoverageDetails | value/unit/N/A, scope, asOf | null ≠0; negative supported; assumptions visible, no invented trend chart |
| Feedback | inline alert, error summary, persistent result, toast | aria-live polite success; urgent errors alert once; toast ไม่เป็นหลักฐานเดียว |
| AppShell / Drawer / Tabs | role-specific | skip link, landmark, one h1; nav current page; keyboard and route focus |

Motion ใช้สั้น 120–180ms สำหรับ overlay/feedback และเคารพ reduced-motion; ไม่ animate marker ให้เหมือน live GPS Icon buttons ต้องมี accessible name; status changes ไม่แย่ง focus เว้น navigation หรือ error summary

## Content and validation

Money display `1,800.00 THB`, input/API `1800.00`; capacities สูงสุด 3 decimal, coordinate 6, money/rate 2. IDs/versions เก็บ strings เสมอ ไม่แปลง Number; ไม่มี client-side re-ranking หรือ capacity reservation math

Date display ใช้ `th-TH-u-ca-gregory`, timezone `Asia/Bangkok` พร้อมปี ค.ศ. และเขตเวลา; ไม่พึ่ง OS timezone Password ≥8 Unicode code points และ ≤72 UTF-8 bytes, ไม่ trim; phone/email/plate normalization ตาม TC-08 ไม่สร้าง rule เข้มกว่า backend ข้อผิดพลาด field path ตรง nested input; focus first invalid field และเก็บค่าที่ไม่เป็น secret ระหว่าง recover
