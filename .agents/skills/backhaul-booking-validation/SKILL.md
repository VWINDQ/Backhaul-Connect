---
name: backhaul-booking-validation
description: Implement transactional booking and tracking validation.
---

# Workflow

Read AGENTS.md and verify phase approval first.

Read 03, 05, 06, 07, 08, 11. Apply approved guard protocol, quote revalidation and unique active keys. Pending no reservation; accept atomic; reject others; cancel release once; guarded transitions and audit. Test AC-44–64 and DT concurrency/expiry/quote cases using real MySQL.

Report actual validation, unresolved issues and stop at the approved scope.
