# Phase 8 final owner acceptance — 2026-12-06

ผู้ใช้อนุมัติอย่างชัดเจนจาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`:

> I approve the scoped residual risk acceptance for P8-001 at the MVP level, based on the reported additional verification evidence.

| Decision | Recorded status / scope |
|---|---|
| P8-001 | **ACCEPTED_RESIDUAL_RISK** for MVP |
| Original root cause | **UNCONFIRMED** |
| Underlying incident | **ไม่ใช่ FIXED** |
| NFR-03 latency target | **PASS** เฉพาะ tested controlled local routing environment |
| NFR-03 reliability gate | **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** |
| External LIVE routing scalability | **NOT_VERIFIED** |
| NFR-20 | **WAIVED for MVP**, ไม่ใช่ PASS |
| Actual human usability participants | **0** |

Machine-readable approval: [owner-acceptances.json](../../../experiments/config/owner-acceptances.json). ไม่เปลี่ยน NFR target, business rule, matching algorithm, security, database schema หรือ approved application behavior.

## Preserved experimental evidence

Primary120runs/30deterministicdatasets/52000requestobservations/18979simulatedallocations; additional S1 sensitivity120runs/52000observations/18955allocations; all5260000routepairs audited with6200trip baselines fixed per trip. Additional330searches (30warmups+300measured;200uninstrumented+100diagnostic measurements),660000providercalls,0newpartials. Uninstrumented cohort p95=4689.93725445/4714.54726040ms. Originalv3negative999/1000/unavailable1/partialtrue remains unchanged and is not reclassified as fixed.

## JFR and tooling correction boundary

Diagnostic110000comparisons/220000completedbodies/80960000receivedbytes retained in counters; JFR shutdown export **unsuccessful**, observed IllegalStateException. New class/stack evidence is **unavailable**, not zero. Lifecycle-only legacy control reproduced stop/dump shutdown race; destination+dumpOnExit control exported a valid parsed marker. Tooling correction verification is limited to those controls. **Diagnostic cohort was not rerun after the correction.** [Instrumentation incident](instrumentation-incident.json), original negative observations and historical reports remain intact.

Pre-acceptance derived reports are preserved byte-for-byte under [history manifest](history/pre-owner-acceptance-7cc020c/manifest.json), in addition to Git history. [Acceptance verification](owner-acceptance-validation.json) checks protected345files, raw primary/S1/search/diagnostic artifacts and historical reports against reviewed commits.

## Publication and review gate

Owner authorizes commit/push of `fix/phase8-final-verification` and a focused PR targeting main. Exact new commit SHA, PR URL and actual Actions results are recorded in GitHub PR/final handoff after publication, separately from existing local regression172backend/60contracts/11frontendunit/16realbrowser+4public/18UML. Do not infer remote success before observing it. No new experiments or application regression measurements are fabricated for this acceptance-only update.

Stop for **independent GitHub review and final merge approval**. No automatic merge, Phase9/10 or deployment. Remaining limits include local synthetic/provider conditions, external LIVE capacity/truck suitability, human usability waiver, missing diagnostic JFR export and P7-007palette documentation decision.
