# UI/UX Guidelines — Backhaul Connect
Phase 3 approved frontend handoff, not implemented UI. Phase 6 owns detailed visual design. Modern professional logistics SaaS, Thai labels with English technical identifiers, navy #10263C, teal #0C927F, off-white surfaces, semantic status indicators with text not color alone. Consistent typography (Thai-readable), spacing, controls, keyboard focus and WCAG-oriented contrast. Responsive 375/768/1440 px. Do not use placeholder actions or fake results in functional pages.

| Page | Core content / interaction | API / FR |
|---|---|---|
| PG-01 Landing | value proposition, role onboarding, illustrative not proven impact | public |
| PG-02 Auth | register Carrier/Shipper, login, validation | auth FR-01–03 |
| PG-03 Profile | edit own name/phone | me FR-04 |
| PG-04 Carrier Dashboard | trip/booking summaries, create trip, completed count | trips/bookings/impact |
| PG-05 Vehicles | list, form, active flag, edit/deactivate | FR-05–08 |
| PG-06 Trip form | vehicle, locations/map, times, capacity, price, detour | FR-09–12 |
| PG-07 Trips | own trip list, edit/cancel only allowed state, expiry | FR-10–13 |
| PG-08 Incoming | pending requests, quote/cargo, accept/reject confirmation | FR-31–34 |
| PG-09 Shipper Dashboard | open requests, current booking, completed count | requests/bookings/impact |
| PG-10 Request form | cargo, capacity, locations/time, budget/detour | FR-14–17 |
| PG-11 Matching | strategy tabs, ranked cards, factors, partial/error states | FR-18–24 |
| PG-12 Route Comparison | original/new map, source label, detour, ETA/cost, submit | FR-25–30 |
| PG-13 My Bookings | status, details, actions per role | FR-30–36 |
| PG-14 Tracking | timeline/history, carrier allowed transition buttons | FR-37–40 |
| PG-15 Analytics | completed count, metrics, assumptions/coverage, N/A | FR-41–46 |
| PG-16 Admin | read-only operational summaries, system analytics | FR-49–50 |
| PG-17 Users | list, suspend/reactivate with blocker message | FR-47–48 |

Display local Bangkok dates; send ISO timestamps. Map picker coordinate order verified; route geometry redacted if required. Loading/skeleton, empty, partial routing failure, 503 retry, validation, stale quote and 409 conflict states distinct. After mutation refetch trip/request/booking instead of optimistic capacity arithmetic. No private details beyond API permission. Disable repeat action while pending but backend remains authority. Quote expiry shown with refresh; price changes require explicit rematch. Fixture mode labeled on map and results. Use confirmation for destructive actions; no color-only status. No fake CTA buttons, no payment/GPS/multi-shipper screens. Usability test core tasks and record actual results.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).
