# Frontend Acceptance Criteria and E2E Plan

**เกณฑ์และแผนทดสอบ** ผลที่รันจริงและข้อจำกัดของ Phase 6 อยู่ใน [รายงานส่งมอบ](../../frontend/reports/phase6/completion/REPORT.md). FE-AC/E2E identifiers เป็น trace labels ภายใน frontend ไม่แทน AC-01–76 หรือเพิ่ม business rules ใช้ docs/04/10/11/12 เป็น expected outcome

## Frontend acceptance criteria

| ID | Given / When / Then | Pages | Baseline |
|---|---|---|---|
| FE-AC-01 | guest สมัคร Carrier/Shipper valid → แสดง registration success แล้ว login; duplicate/password errors ไม่สร้าง success | PG-02 | AC-01–04,70; TC-08 |
| FE-AC-02 | authenticated login/logout/expired session → role navigation ถูกต้อง, fresh CSRF, clear private cache; no mutation replay | PG-02–17 | AC-03–06,69–70; DD-04 |
| FE-AC-03 | own profile/vehicle edits → server-confirmed update; negative capacity/non-owner/blocked deactivate/version conflict แสดง errorและrefetch | PG-03/05 | AC-07–11,22 |
| FE-AC-04 | trip create/edit → valid OPEN; overcapacity/past/overlap rejected, expired unavailable, no client capacity adjustment | PG-06/07 | AC-12–15,20–22; DT-06/08 |
| FE-AC-05 | request valid → OPEN; zero/non-MVP invalid; pending/active edit blocked, version conflict preserves draft | PG-09/10 | AC-16–19,21–23 |
| FE-AC-06 | matching → server constraints exclude invalid vehicles; strategy calls independent; preserve server rank and factors, score not probability | PG-11 | AC-24–38; DR-07; DT-01/12 |
| FE-AC-07 | routes available/null/failed → authoritative values, distinguish partial/503/empty, no invented geometry/distance; source visible | PG-11/12 | AC-39–43; DT-11/17 |
| FE-AC-08 | quote submit valid → PENDING not reserved; expiry/stale/duplicate → explicit recovery, no client price/status payload | PG-12/13 | AC-44–45,49,54–55; DT-07/14 |
| FE-AC-09 | carrier accept/reject → confirmed state after refetch; competing pending reset; 409/500 never false success | PG-08/13 | AC-46–49,52–56; DT-02/03/04/16 |
| FE-AC-10 | legal cancellation before pickup → refetch accurate release; repeat/after-pickup rejected; pending no release | PG-13/14 | AC-50–51,61; DT-09/10 |
| FE-AC-11 | tracking commands → sequential status/events from server; illegal/terminal command denied, manual tracking clearly labeled | PG-14 | AC-57–64 |
| FE-AC-12 | analytics response → completed count/success cohort/utilization faithful; N/A not0, negative allowed, baseline/scope/source/asOf visible | PG-04/09/15/16 | AC-65–68,73–75; DT-13 |
| FE-AC-13 | admin monitor/users → read-only operations, suspend blockers unchanged, reactivation works, no public admin registration | PG-16/17 | AC-69–72,76; DT-05/18 |
| FE-AC-14 | any page at375/768/1440 + keyboard/zoom → content/actions readable, labeled, focus visible/trapped/restored appropriately, no color-only meaning | PG-01–17 | NFR-18–21 |
| FE-AC-15 | pending→active→terminal or logout → contacts/precise geometry follow projection, forbidden fields absent DOM/cache/log/URL; owner404 safe | PG-08/11–17 | AC-09,22,53,63,69; NFR-11; TC-04 |

## E2E scenario matrix

| ID | Setup / actions / observable assertion | Trace |
|---|---|---|
| E2E-01 | new synthetic Carrier/Shipper register; duplicate canonical email; bad credentials; correct login; logout then deep-link denied; each write has CSRF | FE-AC-01/02; AC-01–06 |
| E2E-02 | Carrier A create vehicle/trip; overcapacity/overlap rejected; Carrier B direct URL/API ownership404; profile update; deactivate blocker | FE-AC-03/04; AC-07–15,20–22 |
| E2E-03 | Shipper create request; zero capacity/unsupported flags invalid; OPEN edit allowed, pending edit blocked; conflict reload flow | FE-AC-05; AC-16–23 |
| E2E-04 | explicit fixture candidate set includes failures for weight/volume/category/time/detour/budget and varying detour limits; strategies produce contract order; tie order from server; rapid switching ignores stale responses | FE-AC-06; AC-24–38; DT-01/12 |
| E2E-05 | real API fixture routing: all fail503 vs some fail200 partial vs no eligible200 empty; geometry-null retains metrics; tile failure textual fallback | FE-AC-07; AC-36,39–43 |
| E2E-06 | full journey: trip→request→matching→route→submit PENDING→Carrier accept→pickup→in transit→delivered→impact; verify resource states/history and displayed values | FE-AC-08–12; AC-44–46,57–65 |
| E2E-07 | quote before exact expiry submit valid; at expiry blocked/server409; pending after token expiry still accepts if material/time valid; changed price/revision accept409 commits rejection and request recovery | FE-AC-08/09; AC-49/54; DT-03 |
| E2E-08 | two shipper requests pending same trip, independent carrier contexts accept concurrently using synchronized backend test setup; one winner, loser rejected, requests reflect OPEN/EXPIRED | FE-AC-09; AC-48/52/55/56; DT-16 |
| E2E-09 | valid pending route timeout leaves pending503; timeout coinciding effective expiry returns committed409; force backend rollback test mode then verify no partial UI/resource state | FE-AC-09; AC-42/52/54; DT-02/04 |
| E2E-10 | cancel pending no release; accepted cancel restores once; repeat cancel409; pickup vs cancel race one permitted outcome; delivered cannot transition | FE-AC-10/11; AC-50/51/60/61/64 |
| E2E-11 | exact clock boundaries: trip now=departure expired, request now=latest pickup valid then +1μs expired; accepted not auto-expired; Bangkok UI independent OS timezone | FE-AC-04/05/08; AC-14/21; TC-10; DT-08/10 |
| E2E-12 | pending party sees approximate cross-party/no contacts; accepted exact permitted; delivered no contacts; cancelled/rejected redacted; unrelated404; Admin approximate/no command; inspect DOM/network/cache after transitions | FE-AC-15; AC-22/53/63/69; DT-17 |
| E2E-13 | synthetic analytics examples completed6 of10; savings3500−1800=1700; missing factor N/A; negative CO₂ stays negative; cohort24/30=80%, known load700/1000=70%; no unknown-load total invention | FE-AC-12; AC-65–68,73–75 |
| E2E-14 | Admin suspend open-work account blocked; no-work account suspended then existing session denied; reactivate permits login; wrong-role admin route/API rejected | FE-AC-13; AC-69–72/76; DT-05/18 |
| E2E-15 | every PG viewport snapshot and keyboard route/form/dialog flow; reduced motion/zoom200%; map coordinate order asymmetry test; no hidden CTA/attribution | FE-AC-14/15; NFR-18–21 |

## Test execution design

Primary integration suite ใช้ Playwright + real backend + isolated seeded MySQL ผ่านทีม backend test harness; account contexts CarrierA/B, ShipperA/B, Admin แยก cookie/session. Clock deterministic ใน server (รวม microsecond boundaries), RNG seeded, dates relative to Clock. FIXTURE routing ชัดเจนและไม่ fallback LIVE; server-side seed/signing setup ไม่เพิ่ม public test quote endpoint Frontend network stubs ใช้ component/error-state tests แยก report ห้ามนับเป็น real end-to-end integration

Unit/component tests ที่มีประโยชน์: timestamp/decimal formatting and string preservation, lon/lat adapter, nested error→field mapping, selector stale response race, modal keyboard behavior, privacy-state cleanup. Backend owns formula/constraint/locking correctness tests; browser verifies visible response and independent API reads ไม่อ้างว่า screenshot พิสูจน์ SQL rollback/concurrency ได้

Viewport/browser matrix: Chromium375/768/1440 ทุก PG; core role journeys Firefox/WebKit; record actual browser/OS versions. NFR-19 Safari/Edge ต้องตรวจ actual Safari/Edge ตาม environment ที่มีด้วย ไม่เรียก WebKit run ว่า actual Safari passed. Accessibility automated scan + manual keyboard/screen-reader smoke, labels/error focus/map text equivalent/contrast. Usability Phase8: proposed10–15 proxy users, ≥80% task completion target, report actual sample/limitations ไม่สร้าง survey results

On failure เก็บ screenshot/trace/network safe errors + traceId โดย redact password/token/contact/coordinates; record test ID/AC/env/browser/dataset/provider/seed/Clock/command/pass/fail/skip reason. Reports ใน approved future test report location ต้องแยก real infra, component stub, fixture routing, live verified, unverified

Planned exit: required FE checks pass against implemented contracts, unresolved skips blocked with reason, responsive/accessibility evidence reviewed, no false success/private leak; performance NFR-01–05 และ backend coverage NFR-25 ใช้ respective backend/performance evidence ไม่อนุมานจาก browser happy path ผล Chrome ในรายงานครอบคลุมบางส่วนของ scenario matrix โดยแยกสิ่งที่ยังต้องยืนยันใน Phase 7
