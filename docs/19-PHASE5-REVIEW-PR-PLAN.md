# Phase5 independent-review commit / PR plan

Target base `main`, head `feature/matching-engine`. Reviewed remote baseline87b8f29ea8b33cff97b3ca562161dcfbdc66f09e passed Actions46020869218. This patch contains only the user-authorized review fixes. Frontend source/historical milestone reports unchanged. No automatic merge/deploy/Phase6 implementation

Owner retains commit/push control from earlier instructions; no agent stage/commit/push is required to review these concrete files. New report FILES.txt lists every changed/new file, and COMMIT-COMMANDS.md supplies explicit staging commands. Recommended one focused review-fix commit: `fix: close Phase 5 review findings and add safe synthetic demo`. Inspect staged diff/secrets/source tests before commit; do not include ignored .env*, .local-tools, backend/target, Python caches or raw logs

After owner commits/pushes, open a draft PR with base main/head feature/matching-engine, verify the exact new head SHA and its own remote CI/artifacts, then request independent review. Prior successful CI proves87b8f29 only. No force push, main update, auto-merge or deployment. Compare the PR's full Phase5 delta to main, while reviewing this follow-up commit separately from the previously reviewed baseline

Proposed PR title: `Complete Phase 5 backend with independent-review safety fixes`

Concrete proposed body (actual local results; ready-to-use body file: tests/reports/phase5-independent-review/PROPOSED-PR-BODY.md):

> Implements the approved Phase5 backend and closes the independent review's Administrator lockout gap. Suspension now rejects the current Administrator and the last active Administrator under the existing global write guard; MySQL concurrency tests preserve at least one active Administrator.
>
> Adds an explicit synthetic demo seed for a fresh local backhaul_demo_* schema, environment-supplied credentials, future schedules and actual FIXTURE matching/booking/impact examples. Nonempty/production/remote targets are refused; no automatic seed/reset or public OSRM load testing. Updates current remote status, API/Decision Log/UML and frontend handoff without frontend source changes or requirement renumbering.
>
> Validation:166 backend tests passed (all157 originals +9 additions),3 Python tests,60/60 contracts,97.88% domain/matching coverage,18 UML syntax/3 affected renders, actual isolated CLI seed and refused rerun. Evidence/limits: tests/reports/phase5-independent-review/REPORT.md. Reviewed baseline87b8f29 has successful Actions46020869218; verify this PR's new head CI separately.
>
> Scope: no frontend/Phase6 implementation, performance result fabrication, deployment or automatic merge. Full-search latency and provider capacity remain explicit Phase7–8 verification work.

Reviewer checklist: atomic current-actor/target/count ordering; both safety branches and cross-suspension race; unchanged existing BR54/quote/capacity/privacy behavior; seed target/environment/schema safeguards and synthetic provenance; all157 original test identities retained; raw historical reports unchanged; exact-head remote CI before merge consideration

Current diff is unstaged for owner review. Run gh pr list --base main --head feature/matching-engine first if using GitHub CLI, so an existing PR is updated rather than duplicated. gh CLI is optional; GitHub compare/create UI can use the same base/head/title/body. No PR was created or merged by this patch task


Publication update2026-11-28: the owner explicitly requests agent commit/push for this verified patch using the existing VWINDQ Git identity. This supersedes the earlier owner-only publication preference for this action. Earlier staging instructions describe the preparation snapshot. PR remains a plan only; no merge/deployment.
