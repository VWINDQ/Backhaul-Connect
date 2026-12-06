# P8-001 causal review — 2026-12-06

<!-- PHASE8-FINAL-VERIFICATION -->
## Recorded owner acceptance — 2026-12-06

ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.

วัดเพิ่ม 330 searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม 660,000 provider calls พบ 0 partial responses. Worst measured p95 ของสอง uninstrumented cohorts = 4714.547 ms; NFR-03 latency target **PASS**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.

[Owner decision](OWNER-ACCEPTANCE.md). Historical causal evidence below remains unchanged; acceptance does not confirm a cause or fix.
<!-- /PHASE8-FINAL-VERIFICATION -->

สถานะ causal finding: **UNCONFIRMED**. เอกสารนี้ไม่ประกาศ incident fixed หรือเปลี่ยน production behavior.

## Original observation and preserved evidence

`experiments/results/http-v3/searches.csv`: search row410 (1000-candidate measured search70), request80, trace `c1dfc0b6-21fe-49da-9354-c91925c38335`. HTTP200, evaluated1000, eligible999, routingUnavailable1, partialtrue, providerattempts2000, returned999, latency4972.349125ms. `http.csv` มี response1299027bytes. ทั้ง v3 มี410searches/296400provider log rows, status200ทุกrow, payload291/445bytesอย่างละครึ่ง; provider-side elapsed1.026958–103.483208ms. Original observations/failed run metadata remain untouched. Subsequent v4 cohort100measured and separate5000-comparison probe did not reproduce; neither erases the incident.

Original provider logs record a successful `wfile.write`/status and service elapsed, not client EOF/onComplete, parsing outcome, comparison identity or per-call UTC boundaries. Exact original backend private log is unavailable in retained local working files; no underlying exception was publicly recorded. Safe outward `ROUTING_UNAVAILABLE` intentionally collapses detail. Retrospective exact-cause attribution is therefore unavailable from these artifacts.

## Investigated hypotheses

| Hypothesis | Source/actual evidence | Finding / remaining uncertainty |
|---|---|---|
| HTTP status/auth/CSRF | Original outer GET200, one specific routing-unavailable count; session initialized sequentially; search GET has no mutating CSRF check. Provider status200. | No observed401/403/HTTP-status failure. Original transport completion remains unknown. |
| Database transaction/admin policy | Matching search calls validation.acquire outside transaction; no booking/admin mutation involved. Existing guard preserved. | No observed DB/admin exception and no evidence this caused P8-001. Complete regression/invariant evidence reported separately. |
| Connection/response completion | HTTP/1.0 Python provider closes each connection; original write/status is server-side only. Actual Java LimitedBodySubscriber maps onError to failed future. | Premature EOF/transport cancellation remains possible; cannot establish it from HTTP200 logs. New observer records declared/received/onComplete/onError/future types. |
| JSON/geometry/metric parsing | OsrmRoutingService validates JSON, code, waypoint/leg counts, numeric ranges, sum consistency, geometry and dataset equality. Runtime exceptions collapsed at compare. Provider emits a constant recipe with291/445byte bodies. | Malformed/invalid/truncated input would be reported unavailable. No original client-side byte/hash/parse exception retained; not proven. |
| Request/comparison deadlines |5000ms per provider request;15000ms comparison includes queue and both fetches;1000ms queue;connect2000ms. Original full-search4972ms sums1000comparisons. | The full-search latency being near5000ms is not evidence of a per-fetch5000ms timeout. No original individual fetch timings/deadline event. |
| Provider pacing/queue/overload | Concurrency4/minimuminterval0/retries0 on loopback; search loops candidates synchronously. Provider service max103.48ms in v3, no non200 logs. | No demonstrated provider overload or queue timeout. Provider attempt counts lack original per-call timestamps/comparison IDs, so do not over-exclude late completion/misattribution. |
| Adapter exception handling | fetch catches ExecutionException/TimeoutException and cancels future; compare catches InterruptedException/RuntimeException into safe DomainFailure. LimitedBodySubscriber validates2MB bound and completes onError/onComplete. | Diagnostic loss explains why cause cannot be inferred; not evidence the safe exception contract is itself defective. No production code change proposed without a finding. |
| JDK/internal exception events | Earlier successful5000-comparison JFR contains handled internal exceptions. New diagnostic cohort exports class/application-frame events only. | Thrown/handled JFR events alone are not failed requests or proof of incompatibility. No version downgrade justified. |

## Evaluation-only controls and observability

Actual adapter exercised against normal, malformed JSON, truncated Content-Length and delayed response controls: normal succeeds; all3faults retain ROUTING_UNAVAILABLE. Observer sees successful body completion and transport onError; no response substitution or retries. Fault controls are not included in normal latency/reliability denominators and do not identify the old incident cause.

Normal complete-search cohorts and a separate diagnostic cohort use the unchanged conditions frozen in `experiments/design/PHASE8-FINAL-VERIFICATION.md`. Observer decorates existing HttpClient callbacks/futures and preserves original limits/handlers; private JFR and backend logs stay ignored. Public export excludes arbitrary messages, URI, headers, bodies, coordinates, credentials, sessions, CSRF and signed quotes. Diagnostic overhead excluded from NFR03 latency decision. Actual results and owner recommendation are in REPORT.md/nfr03-follow-up.json after execution.

## Historical pre-acceptance follow-up observations — 2026-12-06

A/B fresh uninstrumented JVM cohorts: each10warmups+100measured complete1000-candidate searches, measuredp95=4689.93725445/4714.54726040ms. Diagnostic cohort:10+100complete searches;110000actualadaptercomparisons/220000clientfutures and completedbodies/80960000receivedbytes; providercompletedwrites220000/bytes80960000. No bodyerror/HTTPerror/lengthmismatch/unavailablecomparison. Across all3cohorts330searches/660000providerattempts,0partials; originalv3failure preserved.

New diagnostic JFR export was not retained: shutdown IllegalStateException. Final counter snapshot recovered intact and hash-recorded in observer-final-supplement.json. Class/stack values are unavailable, not0. Lifecycle-only legacy control reproduced stop/dump race; destination+dumpOnExit control exported one valid parsed marker. No application search cohort was retried or replaced to recover JFR. See instrumentation-incident.json and fullregressionexperiment log. Historical5000-comparisonprobe unchanged.

All172backend/60contract/11frontendunit/16realbrowser+4public/18UML checks passed in new fullregression; domain98.7705%/matching96.2199% coverage. Protected345files and651immutableevidencefiles unchanged. These checks support observed functional/integrity correctness, not the old routing failure cause.

P8-001 cause remains **UNCONFIRMED**;NFR03latencytargetPASSunderdeclaredlocalconditions;complete-searchreliabilitygate **NOT_VERIFIED_PENDING_OWNER_DECISION**. Proposed decision is explicit scoped residual-risk acceptance forMVP or further targeted investigation, not a claim fixed/zero-failure/productioncapacity. No material production change justified from current evidence.
