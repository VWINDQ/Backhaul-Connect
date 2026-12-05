# Frozen NFR verification plan

> Owner-approved current MVP overlay2026-12-05: NFR-20=WAIVED (notPASS);no mandatory human study for MVP. Original target/table below remain frozen historical criteria;currentgenerator reads separateconfig/mvp-waivers.json. OtherNFRs/P8-001 unaffected. See [MVP-WAIVER.md](MVP-WAIVER.md).


| ID | Original target | Evidence required | Scope / insufficient evidence |
|---|---|---|---|
|NFR-01|General REST p95 <=1s|per-endpoint100 observations after10 warmups, statuses, wall latency|login separately; every measured primary endpoint independently assessed|
|NFR-02|Ready-route computation p95 <=2s at500 entering candidates|3 JVM forks ×30 samples/strategy, all500 reach computation loop|FF early stop explicit; generation/network excluded|
|NFR-03|Authenticated complete matching p95 <=10s with normally responding routing|actual HTTP100 searches/scenario, complete counts, declared1ms local provider|controlled synthetic HTTP only, external LIVE NOT_VERIFIED|
|NFR-04|20 independent concurrent users without data errors/unexpected load failures|distinct authenticated sessions; normal-workload status log and persisted invariants after each level|expected contention409 separate; latency separate|
|NFR-05|1000 persisted trips/2000 requests|MySQL exact counts, storage/EXPLAIN, paginated/owned retrieval, matching/booking/impact/admin|not derived from generated CSV alone|
|NFR-20|>=80% participant-level mandatory core task completion|10–15 real consenting humans, predeclared role tasks and denominator|missing humans = NOT_VERIFIED; never AI proxy|
|NFR-25|Domain/matching coverage>=80%|full clean verify172 tests+JaCoCo lines, modules independently reported|experiments excluded from runtime coverage|

PASS requires the target and sufficient declared evidence. FAIL preserves observed violations. NOT_VERIFIED identifies missing observations or unsupported external validity. No averaged endpoint masking or pooled seed pseudoreplication.
