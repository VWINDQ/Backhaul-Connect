# Frontend Design Preparation

สถานะ: **Draft for review — 2026-11-28 (Asia/Bangkok)** บน branch `codex/frontend-design-preparation` ผู้ใช้อนุมัติงานเตรียมออกแบบคู่ขนานกับ backend เท่านั้น ยังไม่อนุมัติ Phase 6 implementation

## Deliverables

| เอกสาร | สิ่งที่ใช้ review |
|---|---|
| [01-product-and-journeys.md](01-product-and-journeys.md) | scope, navigation, Carrier/Shipper/Admin journeys |
| [02-design-system.md](02-design-system.md) | visual direction, tokens, typography, component behavior, accessibility |
| [03-wireframes.md](03-wireframes.md) | annotated wireframes PG-01–17, desktop/tablet/mobile |
| [04-states-and-interactions.md](04-states-and-interactions.md) | loading/empty/error/success, lifecycle, maps, quotes |
| [05-api-integration-handoff.md](05-api-integration-handoff.md) | available/planned APIs, dependencies, backend review register |
| [06-implementation-plan.md](06-implementation-plan.md) | future work packages, dependencies, review gates |
| [07-acceptance-and-e2e.md](07-acceptance-and-e2e.md) | frontend criteria and traceable test scenarios |
| [09-unslop-design-review.md](09-unslop-design-review.md) | installed skill provenance + rendered Shipper flow mockups |

## Authority and boundaries

อ่าน AGENTS.md, PLAN.md, PROGRESS.md, docs/01–06,08–12 และ UML use-case/booking-state ประกอบ เอกสาร approved FR/BR/AC และ DD/DR/TC เป็น source of truth; UI identifiers ในชุดนี้เป็น review/test references ไม่เพิ่ม business requirements หรือเปลี่ยน baseline IDs

Repository snapshot ระบุ Phase 4 complete เมื่อ 2026-11-27 ต่างจากบริบทที่ผู้ใช้บอกว่ากำลังทำ Phase 4; ไม่แก้ประวัติหรือถือว่า Phase 5/6 ได้รับอนุมัติ Public matching/route quotes, impact/admin ยังเป็น integration dependencies

ใช้ project skills `backhaul-ui-design`, `backhaul-testing`, `backhaul-documentation` ตรวจ local skill catalog และ plugin cache แล้วไม่พบ standalone `frontend-design` หรือ `Playwright` skill จึงใช้ project testing guidance; ไม่ติดตั้งเพิ่ม งานนี้ไม่มี React scaffold, package installation, backend/migration changes, network deployment, commit/push หรือการส่งข้อความหาเพื่อน

## Review decisions

ขอ review visual direction/tokens, page layout และ copy, privacy/quote recovery flow, API gaps ใน handoff และลำดับ implementation ก่อนเปิด Phase 6 งานที่ยังรอ contract ต้องคงเป็น dependency ห้ามเติม endpoint/ตัวเลขเอง

Wireframes เป็นแบบโครงสร้างใน Markdown ไม่ใช่ running application ไม่มี geometry, metrics, customer data หรือผลทดลองจริง ตัวแปร `{...}` เป็น data slots ไม่ใช่ข้อมูลทดสอบที่ผ่านแล้ว

## Validation status

ตรวจเอกสารกับ PG-01–17 และ OpenAPI Phase 4 จากไฟล์ใน repository; ผลตรวจลิงก์/coverage/scope บันทึกใน [08-review-report.md](08-review-report.md) ยังไม่ได้รัน frontend build, Playwright, browser/accessibility/usability tests และไม่มีการยืนยัน API ผ่าน server ที่กำลังรัน
