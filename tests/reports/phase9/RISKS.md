# Open risks and owner actions

| ID | Status | Evidence / next action |
|---|---|---|
| P9-001 permanent hosting | BLOCKED | Owner has no account/server. Owner must establish eligible account/VM, verify zero-cost quotas/capacity/region/spending controls and ownership. Any card/billing/DNS/material risk step requires owner action; no secrets in chat. |
| P9-002 temporary online demonstration | BLOCKED | Cloudflare Quick Tunnel provisioning2026-12-06T08:13:51Z returned429/[10000]. No URL, no automatic retry, no active connector. A later authorized provider attempt must preserve failed evidence and new security gates. |
| P9-003 proxy advisories | OPEN / security review required | Hardened Caddy has2 High dependency advisories. No confirmed exploit/reachability conclusion, remediation or owner waiver. See SECURITY-REVIEW.md before public release. |
| P9-004 NFR-12 | NOT_VERIFIED publicly | Explicit local CA/leaf pin is local TLS proof only. Need actual default-trusted public certificate/hostname, HTTPS browser, renewal and staged HSTS decision. |
| P9-005 host-loss recovery | NOT_VERIFIED | Encrypted backup and isolated restore verified locally; offsite artifact/key custody and daily schedule are only proposed. |
| P9-006 session availability | APPROVED_LIMITATION | One in-memory backend; restart logs users out, no HA/SLA claim. Re-login/CSRF/quote refresh required. |
| P9-007 browser/accessibility scope | PARTIAL | Actual Chrome/Playwright local evidence; Safari, Edge, VoiceOver and external network not executed. Human participants0; NFR-20 WAIVED. |
| P9-008 development dependency | OPEN LOW | minimatch11.0.9 dev-only advisory; frontend lockfile preserved. Follow-up reviewed maintenance change, no automatic npm audit fix. |
| P9-009 host configuration | NOT_VERIFIED externally | Linux VM/SSH/provider firewall/DNS absent. Local loopback/private-network tests do not prove cloud security. |
| P9-010 demo lifecycle | OPERATIONAL | Fresh synthetic seed departure2026-12-13; review schedule on actual presentation date. Create new explicit instance/resources if expired/consumed; never reset shared data automatically. |
| P7-007 palette documentation | OWNER_DECISION_PENDING | Historical palette discrepancy retained; no frontend redesign or new requirement approval. |
| P8-001 / external LIVE | ACCEPTED_MVP_SCOPE / NOT_VERIFIED | Original root cause UNCONFIRMED/notFIXED; local latency target only. No Phase9 reinterpretation or public provider load test. |

No risk is automatically waived by a green CI run. Phase9 exit and Phase10 remain gated by independent review/owner approval.
