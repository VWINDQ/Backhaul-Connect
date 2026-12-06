# Phase 8 independent-review follow-up design — 2026-12-06

Owner authorizes `fix/phase8-final-verification` from merged PR9/main `610d0496562c41f07895f02b23e6c12c85a12f94`. Main Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) independently queried: completed/success, exact head610d049. Phase8 conditionally accepted; P8-001 and NFR03 remain open. No Phase9/10/deploy/merge.

Freeze this supplement/source in git before final observations; original v1 design/config, all120 allocation runs, v3/v4/probe and original reports remain intact. No production/frontend/workflow/UML/dependency or security/rule change. Record new run IDs and exact source commits. Run performance cohorts alone, regression and sensitivity afterwards.

## P8-001 and NFR-03 separately requested checks

Predeclared independent cohorts: `closure-http-a`, `closure-http-b` each fresh uninstrumented application JVM; `closure-http-diagnostic` fresh diagnostic JVM. Each10warmup+100recorded sequential complete1000-candidate searches, rotating20authenticated Shippers and original requests61–80. Original benchmark DB retained (1000OPENtrips/2000OPENrequests,47COMPLETED lifecycle records in each table); original future schedules remain valid. No reseed/reset or mutations. Requestsweight700 excludes later capacity600 lifecycle additions; no candidate limit/truncation. Record actual prefilter/evaluated population as returned, postfilter1000/eligible/unavailable/returned/partial,2000provider calls on complete searches, HTTP status/trace and body size, p50/p95/p99 linear interpolation. Counts cover warmups and measured observations separately. Preserve any partial/failure, no retry or favorable replacement. HTTP errors abort with negative evidence.

Same frozen normally-responding provider body/protocol: HTTP/1.0, fixedContent-Length, explicitwrite/flush completion recorded,1ms service delay,100kmoriginal/105kmnew,6000/6300s,2/4points, canonical3legs. Same production adapter bounds: connect2000ms/request5000ms/comparison15000ms/queue1000ms/max2MB/concurrency4/minimuminterval0/retries0. Same512MiB–2GiBJVM. Login1.1s and per-actor matching5.1s arrival pacing outside measured request latency. Only loopback8084/8096 and ownedMySQL13329. Record current hardware/runtime/JAR/resources/DB counts and provider hashes. Shared local machine and later-date/process effects are explicit limitations; no external capacity claim.

Diagnostics are evaluation-only: a BeanPostProcessor decorates the actual final adapter and reflectively installs an observing delegate around its **existing** HttpClient. It passes original requests/body handlers/subscribers/futures/errors unchanged and never retries, replaces bodies, changes deadlines or runs policy itself. Observe status/header/declared/received bytes/onComplete/onError/future exceptions and comparison outcomes, plus private JFR exception events. Export class names, bounded application-frame names, counts and numeric times only. No request URI/body/headers/session/CSRF/password/quote or arbitrary exception messages. Diagnostic overhead/JFR means this cohort is excluded from NFR03 latency-target adjudication. Separate local malformed/truncated/timeout controls verify observability and retain actual ROUTING_UNAVAILABLE behavior; they are not normal-workload measurements and cannot establish the original incident cause.

The original5000-comparison probe did not reproduce failure. Historical providerHTTP200 does not prove client body completion or parsing. Investigate timeout/pacing/transport/truncation/parse/dataset/consistency branches; absence in new cohorts is evidence of non-reproduction, never proof fixed. If unconfirmed, recommend explicit owner acceptance of scoped residual reliability risk or further diagnostics; do not self-close P8-001/NFR03readiness. NFR03 latency target remains p95<=10000ms when provider normally responds.

## Synthetic route consistency check

V1 original distance uses seed+trip+request; consequently the same trip can have different baselinekm/duration across requests, inconsistent with a fixed physical trip. Pair hashes remain fair **within** each algorithm block, but route realism, time eligibility, allocation coverage and impact external validity are limited. Freeze S1 sensitivity as **additional**120runs/30identicaldatasets with originalkm/duration=`route(seed,trip,0)`, preserving every v1 signed pair increment (including negative), recomputing new duration/leg fractions at60s/km. No change to production scoring/weights/policies/capacity/request order. All4strategies use identical S1 routehash and independent state. Audit baseline constancy for allpairs; publish per-seed/scale/strategy matched coverage, detour/freight and known/null/negative modeled impacts, paired differences and common-matched intersections. Follow-up paired success difference intervals use10000pairedseed bootstraps/seed7301/n10datasets per scale, not requests/allocations; exploratory finite-synthetic sensitivity, no confirmatory algorithm-win claim. S1 remains artificial/non-geographic, and changes total-duration/time eligibility; do not interpret it as a road-valid replacement or force an algorithm win.

## Commands and exit

```
python3 experiments/run.py test
python3 experiments/scripts/final_verification.py --run-id closure-http-a
# Commit retained cohort evidence before starting a separately identified cohort.
python3 experiments/scripts/final_verification.py --run-id closure-http-b
python3 experiments/scripts/final_verification.py --run-id closure-http-diagnostic --diagnostic
python3 experiments/scripts/trip_fixed_sensitivity.py --run-id sensitivity-trip-fixed-v1
```

Full application regression follows measured cohorts, with existing172backend/11frontendunit/16realbrowser/4public/60contracts/coverage>=80%/18UML/demo/bootstrap/experiment checks. Preserve old reports; place new logs/results under `tests/reports/phase8-final-verification`. Review public current reports for personal paths; sanitized new log copies use `<repo>`/`<user-home>`, raw private logs/JFR stay ignored. Preserve historical evidence hashes rather than silently editing old logs. NFR20 staysWAIVEDforMVP, actualparticipants0, no usabilityPASS. Owner independently decides final acceptance.
