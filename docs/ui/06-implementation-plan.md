# Frontend Implementation Plan — Proposed, Not Authorized Execution

เอกสารนี้เตรียม Phase6 ให้ Member2; Member1 รับผิดชอบ backend/database/matching/security/transaction tests การออกแบบไม่เริ่ม implementation อัตโนมัติ ไม่ให้เวลาประมาณเป็นผลการทำงานจริง

## Work packages and gates

| Package | Work / pages | Dependency | Exit evidence เมื่อได้รับอนุมัติ |
|---|---|---|---|
| FE-0 Review | review documents, resolve API-FE register, approve design scope | team review/user Phase6 approval | approved choices, available API list, no silent contract change |
| FE-1 Foundation | inspect tooling; compatible version pins/lockfile; React TS Vite Tailwind; shell/tokens, routing, forms, typed API/session/errors | Phase6 authorization; Phase4 schema | typecheck/lint/build, keyboard shell, CSRF/login/logout integration |
| FE-2 Identity/resources | PG-01–07/09–10 profile/auth/vehicle/trip/request | FE-1 + core APIs | validation/edit conflict/ownership/expiry flows, 375/768/1440 screenshots |
| FE-3 Matching/maps | PG-11/12 selectors/cards/factors, Leaflet, quote review | Phase5 APIs, API-FE-01/04/05/08 resolution where relevant | real API rank/partial/503/privacy/source/quote tests; coordinate adapter tests |
| FE-4 Booking/tracking | PG-08/13/14 actions/dialog/history/refetch | FE-2/3 + booking APIs + public quote path | multi-actor lifecycle + stale/race/repeat command E2E, no optimistic capacity |
| FE-5 Impact/admin | dashboard completed count; PG-15–17 | impact/admin contract API-FE-02/03/07/08/09 | scoped metrics/N/A/negative values + suspend guard tests |
| FE-6 Integration review | responsive/browser/accessibility, full journey and evidence | all required packages + real test infra | E2E/report/RTM, known gaps and review; broader Phase7/8 work separately gated |

FE-2 parts can proceed without Phase5 after Phase6 approval but complete product gate waits public matching/quotes and required completed counts/assumptions. Do not ship mock-only journey as integrated UI; 10 Should requirements stay in baseline even when sequenced after Must work

## Proposed source organization

```text
frontend/                      # future, not created in preparation
  src/app/                     # routes, providers, role shell
  src/shared/api/              # transport, generated Phase4 types, error mapping
  src/shared/ui/               # design-system components
  src/shared/lib/              # date/decimal formatting, map adapter
  src/features/auth|profile|vehicles|trips|requests/
  src/features/matching|routing|bookings|tracking|impact|admin/
  tests/e2e/                   # real backend scenarios; synthetic seed fixtures
```

Server-state layer/library และ form tooling เลือกหลังตรวจ dependencies; ไม่เพิ่ม Redux/state framework โดยไม่มีความจำเป็น Domain state ไม่ duplicate ใน UI Keep form drafts local; server owns permissions/invariants/quote/scoring. Shared query layer handles request cancellation and invalidation; no offline writes/service worker caching private data

## Collaboration and review discipline

ใช้ frontend feature branch; ก่อนเริ่ม package ตรวจ git status/diff และ backend contract revision ไม่แก้ backend source/migrations หรือ approved documents independently หากพบ incompatibility เพิ่มหลักฐานใน handoff register และให้ Member1 แก้ contract/implementation ตามสิทธิ์ ก่อน commit review เฉพาะ frontend/docs diff ไม่ overwrite unrelated changes ไม่ push/deploy โดยไม่มี explicit instruction

Definition of ready: approved package scope, DTO/error/privacy examples, future-valid synthetic accounts/Clock, deterministic fixture provenance, accessible component behavior. Definition of done: relevant frontend acceptance checks + actual command/browser evidence, no fake actions, no private data retained, updated docs and remaining dependencies. ไม่ใช้ backend Phase4 test report เป็นหลักฐานว่า frontend tests ผ่าน

Proposed future commands ต้องกำหนด scripts หลัง scaffold: `npm ci`, `npm run typecheck`, `npm run lint`, `npm run test -- --run`, `npm run build`, `npx playwright test` ทั้งหมด **ยังไม่ได้รันและยังไม่มี frontend package.json** ใช้ installed package manager ที่ตรวจสอบแล้วใน phaseนั้น ไม่ติดตั้ง versions จากความจำ

## Review stop

งานเตรียมจบเมื่อ PG-01–17 มี wireframes, role journeys, tokens/components, state/responsive specification, API register และ test traceability พร้อม review ปัจจุบันยังไม่ให้ผ่าน Phase6 gate จากเอกสารนี้ ไม่เริ่ม scaffold หรือเปลี่ยน backend phase status
