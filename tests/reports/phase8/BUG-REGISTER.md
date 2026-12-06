# Phase 8 findings and failure history

<!-- PHASE8-FINAL-VERIFICATION -->
## P8-001 follow-up — 2026-12-06

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

[Hypothesis/evidence review](../phase8-final-verification/CAUSAL-REVIEW.md). Material production observability/behavior changes require a separate justified decision. Original negative observations are preserved; current incident status records explicit owner acceptance. Pre-acceptance report is archived unchanged.
<!-- /PHASE8-FINAL-VERIFICATION -->

Historical waiver overlay2026-12-05 (superseded only by current scoped owner decision above): NFR-20 **WAIVED for MVP**, not PASS;actualhumanN0/no usabilityvalidation. Humanstudy is no longer a mandatory MVP exit gate. P8-001/NFR-03 and independent review remain open. Originalcriterion/history/studykit retained;no production/benchmarkdata changes.


| ID | Severity / status | Actual evidence | Decision / remaining work |
|---|---|---|---|
|P8-001|ACCEPTED_RESIDUAL_RISK for MVP; root UNCONFIRMED; underlying incident not FIXED|http-v3 measured1000candidate search #70:HTTP200,999eligible,unavailable1,partialtrue,4972.349125ms,tracec1dfc0b6-21fe-49da-9354-c91925c38335;providerlogged200for2000calls. Previouscompleted20/100/500/login and all70measured1000 rows retained|No production change. v4new100measured1000+10warmup had0partial/unavailable; does not erase v3. Separateactual-adapterJFRprobe5000comparisons/10000providerHTTPcalls had0unavailable. Not reproduced within that probe; handledJDKexceptions do not prove cause. NFR03latency and completion/reliability reported separately; independent review/targeted causal diagnostics before closing gate|
|P8-002|P3 harness; RESOLVED|http-v1:41setup+19successfullogin consumed existing60/IP/min;next429.20measurementrows retained|Global1.1sarrival pacing including setup; no authlimit/security change, no request retry. Newv2/v3/runs separately identified|
|P8-003|P3 instrumentation; RESOLVED|Read-onlyMySQLmetadata confirmed invaliddiagnosticROWS_EXAMINED/ROWS_SENT names;v2explicitlyinterrupted during500scenario,complete20/100+partial500 preserved|Correct SUM_ROWS_EXAMINED/SUM_ROWS_SENT queries validated onownedMySQL beforev3;originalRUNNINGmetadata retained withABORTED.json. No data reset/rule change|
|P7-007|P3 owner documentation decision; OPEN|Approved historicalnavy/teal guidance differs from mergedblack/yellowUI|Owner palette-document alignment approval required; no UI redesign inPhase8|

P8-001 is not a confirmed security/booking/database defect. Application correctly disclosedpartial/unavailability according to its existing contract; the unexpected internal availability loss under a normallyresponding syntheticprovider needs causal evidence. Constantbody/HTTP200serverlogs do not establish complete successful client-side transport/parsing. Plausibletransport/connectionclosure/parser/runtime causes remain hypotheses, not conclusions. No fabricated root cause, version downgrade or production fix.

JFRdiagnosticclasscounts include handled IOException/ClosedChannelException/NoSuchMethodError/CancelledKeyException while all5000comparisons succeed. These events alone are not observed compatibility failures or proof ofP8-001. RawJFRprivate;publicclasscounts exclude arbitrarymessages/auth/session/credentials. Probe is instrumenteddiagnostic, not NFRlatency benchmark.

For a future owner-approved targeted investigation: correlate comparison IDs, client-side transport/parse exceptiontype/cause, provider request/response length/hash and timestamps under isolatedconditions; keep tokens/session/password/quote payload out. A material production change requires approval and unchanged-workload rerun, retaining originalnegativeevidence. Do not solve by weakeningvalidation/timeouts/CSRF or retrying requests to hidefailure.

Historical pre-acceptance scope limitation:humanusabilityWAIVEDforMVP,actualN0(not a blockinggate). Other evidence gaps:externalLIVEcapacity/trucksuitability;unmeasuredretrieval/scoring/queue/pool/lockwaitspans;primarycomputationGCtime;smallper-endpointnormal-writeN. No unconditionalPhase8approval, Phase9/10/deploy/automaticmerge.
