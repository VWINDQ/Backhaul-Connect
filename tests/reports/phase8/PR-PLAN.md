# Phase 8 focused pull request plan

Current owner overlay2026-12-05: NFR-20 **WAIVED for MVP**, not PASS;actualhumanN0/no usabilityvalidation. Humanstudy is no longer a mandatory MVP exit gate. P8-001/NFR-03 and independent review remain open. Originalcriterion/history/studykit retained;no production/benchmarkdata changes.


สถานะ: local branch `feature/phase8-evaluation`, target `main`. เตรียมแผนและ body แล้ว ยังไม่ได้ push/openPR/merge ในงานนี้. เจ้าของตัดสินใจ publication และ independent review ตาม phase gate

## Concrete scope

- Experimental infrastructure/data/results/statistics/charts/usability kit in experiments/.
- Current README/PLAN/PROGRESS/decision overlay plus docs22–24 and tests/reports/phase8.
- No production/frontend/schema/API/security/write-guard/business-rule/UML changes. All172baselinebackend/11frontendunit/16browser/60contracts preserved.
- Raw120primaryruns,30datasets,3computationforks,actual1000/2000DB,20users/peak20,source/hash/failurehistory and currentfullregression are reviewable.

## Publication and review sequence

1. Inspect source/evidence/privacy/scope audit, exact commit history and clean working tree. Use PR-BODY.md as the concrete description; no need to install gh (not present in the inspected environment).
2. Owner may publish with `git push -u origin feature/phase8-evaluation` then open a **Draft** PR targetingmain through GitHub or the connected GitHub tool. Suggested title: `test: add reproducible Phase 8 evaluation and evidence`.
3. Review experiments/design/config first, then Java Evaluation/SelfTest/BenchmarkSeed and Python runners/safety tests; trace representative rawrows/manifests/sourcecommits through analysis/figurehashes and actualreport.
4. Verify backend/frontend GitHub Actions on the exact publishedhead. Current Phase8 results are local; no new remoteCI result is claimed. Existing CI workflow/version/checksum/cache behavior unchanged. Do not compare CIhost timings as the same local experiment environment.
5. Independently review P8-001partialresponse/provider-condition evidence and the explicitNFR20MVPwaiver (actualhumans0,no validationclaim). Later5000comparisonprobe/v4successes do not erase the originalfailure. Owner may choose to merge evaluation evidence with documented opengates; such a merge does not approvePhase8/NFRs.
6. Owner alone decides merge. If merged, inspect actual merged-main checks before reporting them. No automaticmerge/Phase9/10/deployment. Causal/reliability and independent review remain Phase8approvalactions;humanstudy is waived for MVP.

## Validation and limits

Backend172/60contracts,Python3+9+12/22Javaassertions/UML18,frontend11unit/public4/full16 allPASS;coverage98.7705%/96.2199%. Local synthetic/controlled1ms provider scope only. No actualexternalLIVEcapacity/trucksuitability/measuredCO2/humanusability claim. P7-007palette documentation ownerdecision remains;UIunchanged. Benchmarkcontainer stopped withvolume/dataretained;privatecredentialsignored.

## Exact commits already recorded

Verified source/evidence commit: `349db6945eb091efe8562f72a8e2153cd3ecab02`. This commit contains the complete experimental tooling, measured rawresults, pairedanalysis,charts andfullregression evidence. Finalfollowup only refreshes report/source references and handoff metadata;no application changes or new measurements.

```text
5f8f037f25085e18cbb0c38d1ee02ed1a932736c docs: freeze Phase 8 evaluation design and authorization
5031274b4f4a59716ac33ab1fbcf7a4430de2dca test: add deterministic Phase 8 datasets and production Java evaluation harness
95df961b488ab1321896e7b3b69d743c4fbca546 test: preserve 120 primary Phase 8 allocation runs
f61aecd110894ff5a64008825dbd655955a27a78 test: preserve computation forks and prepare isolated HTTP evaluation
fd9ac8c2d76eb71e007cd2a837d71f1ac84ca218 test: preserve HTTP admission failure and pace benchmark login arrivals
24a62c51601af98549ee3a1ebeec75ad55961169 test: validate MySQL diagnostics and preserve interrupted HTTP evidence
d22801952f990c653bce08b3873ff9e78664493b test: preserve partial routing finding and continue remaining evaluation scenarios
d7c40ccd4004a96d9486ae4a6fcd01d33362169f test: preserve full-stack load results and add isolated routing diagnostics
45990629926df0ea37196a8b40c375f2c77024fe test: record finite fixture concurrency pagination and persisted integrity checks
38743ce0f499e2e990481c993d57c474ed00d4db test: preserve routing probe and cover concurrent full-search workload
229f8028e263e4068a782383443c4e20831afb52 test: align concurrent search arrivals after admission pacing
f33fd39cc13089888fae69a2d33f2de4babe9a17 test: record concurrent search coverage and paired evidence audit
349db6945eb091efe8562f72a8e2153cd3ecab02 test: finalize Phase 8 analysis charts and verified regression evidence
```

Final clean handoff HEAD is reported in the owner message; `git rev-parse HEAD` and `git log --oneline 42de829c8b47567a5f317f235b9d1891902a2b29..HEAD` reproduce it. Preserve experimental sourcecommit references when deciding merge/squash/branchretention; do not rewrite archived run metadata to a newer commit. No history rewriting/result replacement is planned.
