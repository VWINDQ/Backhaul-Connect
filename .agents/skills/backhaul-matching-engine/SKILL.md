---
name: backhaul-matching-engine
description: Implement and verify Backhaul Connect matching strategies and constraints.
---

# Workflow

Read AGENTS.md and verify phase approval first.

Read 03, 04, 05, 08, 11. Check availability, weight, volume, cargo, time, detour and budget before score. Route outside write locks. Use DR-07 distance denominator, Balanced weights 45/35/20 and deterministic tie break. No fabricated route. Test AC-24–43, DT-01/12.

Report actual validation, unresolved issues and stop at the approved scope.
