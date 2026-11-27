# AGENTS.md — Backhaul Connect

## Authority and phase gate
Read PLAN.md, PROGRESS.md, docs/11-DECISIONS.md, then relevant docs/01–10 and UML. Phase 0–3 baseline, DR-07–12 and DD-01–09 are approved by the user on 2026-11-27. Phase 4 milestones 4.0–4.8 are explicitly authorized sequentially; complete implementation-blocking contract work in 4.0 before application source/scaffold. See docs/12-PHASE4-CONTRACTS.md. Phase 5, React, live OSRM, public matching and deployment remain unauthorized. Work one approved phase at a time. If requirements conflict, report and stop affected work, do not silently change scope. Decision overlay resolves only documented issues. Keep IDs traceable. Explain decisions in Thai, code/identifiers English.

## Architecture
Java/Spring Boot, React/TypeScript/Tailwind, MySQL, Leaflet/OSRM as specified in 06 after approval. Feature modular monolith. Domain owns invariants; use cases coordinate transactions; controllers handle DTOs; adapters implement ports. Strategy selected per call. No empty inheritance or unjustified patterns. Do not put rules in UI or rely on ORM entities alone. No microservices/ML/payment/GPS/multi-shipper scope.

## Critical business rules
Enforce role and ownership server-side. Filter all hard constraints before scoring. Distance-only common request denominator per DR-07, Balanced shared minimum, no rounded-score sorting. Never fabricate routes, pricing evidence or test results. Quote authoritative server-side, revalidate at submit/accept. Pending does not reserve; one active booking per request and one confirmed active per trip; reject competing pending atomically. Guard state changes, prevent overbooking and duplicate capacity release. Do not call routing while holding write locks. Audit status changes. Never bypass rules for admin. Expiry and stale-quote behavior per decisions and API. Secrets never in git; demo fixtures explicit and separate.

## Quality
Implement only approved scope. Add unit/integration tests with AC/DT references; real MySQL for locking/migrations, Playwright for real user flows; run build/lint/tests and report actual output. Maintain docs/diagrams/RTM and update PROGRESS.md each milestone. Never claim success if tests not run. No external deploy, purchase or destructive action without explicit permission. Inspect installed tools before choosing versions or third-party skills. Skills under .agents/skills are local guidance; read manually if discovery unavailable.
