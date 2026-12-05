Phase 8 lacked a reproducible evaluation package. This change adds 30 deterministic datasets, an evaluation-only First Feasible baseline using the production Java policies/strategies, 120 complete allocation runs, three JVM benchmark forks, isolated real-MySQL HTTP/load evidence, paired statistics, 15 PNG/SVG figures and Thai usability materials.

Current owner overlay2026-12-05: NFR-20 **WAIVED for MVP**, not PASS;actualhumanN0/no usabilityvalidation. Humanstudy is no longer a mandatory MVP exit gate. P8-001/NFR-03 and independent review remain open. Originalcriterion/history/studykit retained;no production/benchmarkdata changes.


Production/frontend source, API contracts, schema, security, write guard and business rules are unchanged. Raw failed/aborted HTTP runs remain in the evidence history. Full-search latency met the declared controlled-provider target, but one preserved 999/1000 partial response has an unconfirmed cause (P8-001); readiness is reported NOT_VERIFIED rather than claiming unconditional approval. The owner explicitly waived NFR-20 for MVP; no human usability PASS is claimed. No public routing/tile load or deployment occurred.

Validation:

- Backend172, contracts60, frontend unit11, public browser4/full real-backend suite16: PASS; no failures/errors/skips/flaky outcomes or test retries.
- Domain98.7705% / matching96.2199% coverage; Python demo3/bootstrap9/experiment12; Java evaluation22 assertions; UML18 PASS.
- Actual1000trips/2000requests;705normal mixed-workload HTTP operations plus36concurrent full searches;20independent sessions/peak20;144contemporaneous invariants0violations. Supplementary fixture/concurrent accept/cancel/admin/pagination/cohort audits PASS.
- All30datasets/90files regenerate byte-identically; all15PNG/15SVG figures regenerate byte-identically; paired input/route hashes and arithmetic/scope/privacy audits PASS.

Review entry points: docs/22-EXPERIMENTAL-DESIGN.md, docs/23-PERFORMANCE-EVALUATION.md, docs/24-USABILITY-EVALUATION.md, tests/reports/phase8/REPORT.md, nfr-evaluation.json, BUG-REGISTER.md and experiments/results/STUDY-INDEX.json.

Request independent review of methods, provenance, preserved failures and open gates. Merging evaluation evidence is an owner decision and does not itself approve Phase8 or unresolved NFRs. Do not merge automatically; do not begin Phase9/10/deployment.
