# Unslop Design Review — Shipper Flow

2026-11-28 · Draft for review; design preparation only

## Installation and provenance

ติดตั้ง project-local skill ที่ `.agents/skills/unslop/` ด้วย official skill-installer helper (`--repo heydamir/unslop --path skills/unslop --ref 620163eedb3529d9cd23a3994ed8d287d06f760d --dest <project>/.agents/skills`) รวม upstream scripts/references/agents และ LICENSE โดยไม่แก้เนื้อหา upstream ต้นฉบับ https://github.com/heydamir/unslop โดย Damir Sokolovsky (@heydamir), CC BY 4.0 คง attribution ใน skill และต้นแบบ Skill discovery ใช้ได้ใน turn ถัดไป; turn นี้อ่านและใช้คำแนะนำด้วยตนเอง

## Audit and direction

ยังไม่มี rendered application ให้ audit จึงไม่อ้างว่าพบ slop ใน UI จริง ตรวจ existing wireframes/design system แล้วคง brand navy/teal, Thai-readable type และ spacing scale เดิม ความเสี่ยงที่แก้ในต้นแบบ: equal KPI cards แย่งงานหลัก, score ไม่มีคำอธิบาย, route visual อาจเผยข้อมูลก่อน accept, success copy อาจทำให้เข้าใจว่า pending=confirmed

- Product: ผู้ส่งสินค้าเลือกเที่ยวรถกลับ จอง และติดตามงาน
- Character: สุขุม ชัดเจน ตรวจสอบได้
- World: ใบงานขนส่ง จุดรับส่ง ตารางเวลา
- Moments: งานที่ต้องดำเนินการต่อ และ score breakdown
- Signature: two-stop route connector เป็นสัญลักษณ์ข้อความ ไม่ใช่ geometry/road evidence

ผู้ใช้ให้เริ่มออกแบบแล้ว จึงดำเนินตาม direction นี้โดยใช้ข้อยกเว้น skip wait ของ unslop; ไม่เปิด phase implementation เพิ่ม

## Preview artifacts

เปิด [dashboard.html](mockups/dashboard.html) ใน browser แล้วใช้ review navigation ไปยัง [request.html](mockups/request.html), [matches.html](mockups/matches.html), [route.html](mockups/route.html), [tracking.html](mockups/tracking.html)

ไฟล์ HTML standalone สำหรับ design review ไม่ใช่ frontend application: ไม่มี React, API calls, quote signer, routing, map tiles, persistent state หรือ submit จริง Form read-only/commands disabled; links และ native score details ใช้ได้เพื่อ review เท่านั้น ไม่มี UI แสร้งว่าบันทึกสำเร็จ

Matching example 60.30 = 100 × (0.45×0.90 + 0.35×0.28 + 0.20×0.50); ทั้งหมด synthetic ไม่ใช่ผล server/benchmark Route example700/705km และ1800THB เป็นตัวอย่าง arithmetic ไม่ใช่ route จริง Tracking BK-038 เป็นอีกงาน แยกจาก draft REQ-042/TRIP-101 ไม่สื่อว่า pending กลายเป็นขนส่งเอง

## Nine design passes

| Pass | Applied |
|---|---|
| Spacing | 4px rhythm, control44px, card24/16px; summary ห่างจาก operational list |
| Color | navy shell, neutral canvas, accessible dark teal CTA; semantic badgesมี text |
| Icons | งด decorative icon/emoji; ใช้ two-stop connector เฉพาะ route labels |
| Copy | task-specific headings, pending explanation, source/fixture/privacy labels |
| Type | Thai system fallback, body16, h1 28/24, weights400–600, tabular figures |
| Layout | sidebar240 desktop, list+next-job column, tablet/mobile stacked; linked review pages |
| Details | focus rings, skip link, labeled inputs, native details, disabled commands |
| Visuals | content-led score table/timeline; no generated image required, no fake map |
| Motion | static; no pulsing/animated truck/shimmer |

## Validation and limits

รัน `python docs/ui/mockups/build_mockups.py` สร้าง5 pages ตรวจ local links, unique input IDs/label targets, no remote scripts/forms/API requests และ `git diff --check` ตรวจ whitespace พร้อมตรวจเนื้อหา installed skill กับ source checkout (normalize CRLF/LF จาก git checkout ก่อนเปรียบเทียบ) โดยยกเว้น LICENSE ที่คัดลอกเพิ่ม

Render ใช้ installed Edge/Chrome headless กับ local file: Dashboard1440×1100, Dashboard375×1300, Matching768×1300; screenshots เป็น viewport captures ไม่ใช่ full-page evidence พบ root CSS selector พิมพ์ผิดจาก generation และ mobile grid min-width ทำให้ content ล้น จึงแก้ก่อน final render; จึงมี correction render เพิ่มจากจำนวนที่ skill แนะนำ ยังไม่ใช่ comprehensive responsive/accessibility/E2E pass ทุกหน้า

ภาพสำหรับ review: [desktop](mockups/dashboard-desktop.png), [mobile](mockups/dashboard-mobile.png), [tablet matching](mockups/matches-tablet.png) ฟอนต์ใช้ fallback ที่มีในเครื่อง ยังไม่ download Noto Sans Thai; manual keyboard/screen-reader/overflow automation และ backend integration ยังไม่ทดสอบ

Backend Phase5 ที่เพื่อนแจ้งยังไม่มี reviewed commit ใน local snapshot นี้ จึงยังไม่ประกาศว่าข้อสงสัย API-FE ปิดแล้ว รายงาน157 tests/coverage/LIVE smoke เป็นข้อมูลที่เพื่อนส่งมา ไม่ใช่ผลที่ frontend ตรวจซ้ำ
