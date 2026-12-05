# Owner actions / phase boundary

<!-- PHASE8-FINAL-VERIFICATION -->
## Proposed owner decision — Phase 8 final verification

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ reliability/exit ยัง **NOT_VERIFIED รอ owner ตัดสิน residual risk** ไม่ปิด incident อัตโนมัติ.

หากยอมรับ residual risk สำหรับ MVP ให้บันทึกคำอนุมัติชัดเจนว่า **ยอมรับ P8-001 เป็น known intermittent routing-unavailability risk ภายใต้ controlled local evaluation; root cause ยัง UNCONFIRMED; ยืนยัน NFR03 latency PASS เฉพาะ workload ที่วัด และอนุมัติ Phase8 exit พร้อม accepted risk**. ข้อความนี้เป็นข้อเสนอ ยังไม่ใช่ owner approval. อีกทางเลือกคือเก็บ gate ไว้แล้วอนุมัติ targeted diagnostics เพิ่ม; ไม่มี requirement/phase/deployment เปลี่ยนอัตโนมัติ. NFR20 waiver ไม่ต้องอนุมัติซ้ำ.
<!-- /PHASE8-FINAL-VERIFICATION -->

1. Review actual automated evidence, failure history, original NFR thresholds, raw-source/figure hashes and limitations. No requirement automatically relaxed on failed observations. Request any material runtime improvement separately with unchanged-workload rerun plan.
2. NFR-20 is WAIVED for MVP by explicitownerapproval2026-12-05. No humanstudy action is required for this MVP;retain actualN0/no usabilityPASS. Studykit remains optionalfuturework;never use unit-test rows as participant evidence.
3. Resolve/reviewP8-001 and independentlyreviewremainingPhase8evidence. Do not requirehumanstudy for the waivedMVPscope;futureactualstudy,ifseparatelyrequested,mustretainoriginaldenominator/consent/provenance rules.
4. Decide P7-007 palette documentation alignment separately; current UI unchanged. ExternalLIVEprovidercapacity/truck-routing evidence still unavailable without permitted provisioned infrastructure; no publicOSRMload.
5. Review focusedPhase8branch/commitplan targetingmain, run independent review, then ownerdecidesmerge. Agent doesnotmerge. Do not beginPhase9hosting/deployment orPhase10report/slides from this authorization.
6. PrivatebenchmarkDB/volume retained; no automaticreset/drop/cleanup. After review ownermaychoose explicitvolume removal. Ownedtemporarybackend/provider arestopped at end oftheirrun; existingdev/demo services preserved.
