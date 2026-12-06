# Owner actions / phase boundary

<!-- PHASE8-FINAL-VERIFICATION -->
## Recorded owner acceptance — 2026-12-06

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

Owner อนุมัติ commit/push และ focused PR ไป main แล้ว ขั้นต่อไปคือ independent GitHub review กับ final merge approval โดยไม่ auto-merge, deploy หรือเริ่ม Phase 9/10. Machine-readable decision: experiments/config/owner-acceptances.json. NFR-20 WAIVED สำหรับ MVP; actual human participants 0.
<!-- /PHASE8-FINAL-VERIFICATION -->

1. Review actual automated evidence, failure history, original NFR thresholds, raw-source/figure hashes and limitations. No requirement automatically relaxed on failed observations. Request any material runtime improvement separately with unchanged-workload rerun plan.
2. NFR-20 is WAIVED for MVP by explicitownerapproval2026-12-05. No humanstudy action is required for this MVP;retain actualN0/no usabilityPASS. Studykit remains optionalfuturework;never use unit-test rows as participant evidence.
3. Resolve/reviewP8-001 and independentlyreviewremainingPhase8evidence. Do not requirehumanstudy for the waivedMVPscope;futureactualstudy,ifseparatelyrequested,mustretainoriginaldenominator/consent/provenance rules.
4. Decide P7-007 palette documentation alignment separately; current UI unchanged. ExternalLIVEprovidercapacity/truck-routing evidence still unavailable without permitted provisioned infrastructure; no publicOSRMload.
5. Review focusedPhase8branch/commitplan targetingmain, run independent review, then ownerdecidesmerge. Agent doesnotmerge. Do not beginPhase9hosting/deployment orPhase10report/slides from this authorization.
6. PrivatebenchmarkDB/volume retained; no automaticreset/drop/cleanup. After review ownermaychoose explicitvolume removal. Ownedtemporarybackend/provider arestopped at end oftheirrun; existingdev/demo services preserved.
