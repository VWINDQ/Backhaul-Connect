# Owner commit / draft PR commands

Agent has not staged/committed/pushed. Review this exact file set, then run from repository root. Historical reports/test sources/frontend are excluded because unchanged.

```sh
cd /Users/phattaraphon/Documents/Backhaul_Connect
git branch --show-current
git status --short
git diff --check
git add -- .github/workflows/backend.yml
git add -- .gitignore
git add -- AGENTS.md
git add -- PLAN.md
git add -- PROGRESS.md
git add -- README.md
git add -- backend/pom.xml
git add -- backend/src/main/java/com/backhaulconnect/admin/application/AdminService.java
git add -- backend/src/main/java/com/backhaulconnect/admin/domain/AdminRepository.java
git add -- backend/src/main/java/com/backhaulconnect/admin/domain/SuspensionPolicy.java
git add -- backend/src/main/java/com/backhaulconnect/admin/infrastructure/JdbcAdminRepository.java
git add -- backend/src/main/java/com/backhaulconnect/demo/SyntheticDemoSeed.java
git add -- backend/src/main/java/com/backhaulconnect/demo/application/DemoSeedConfig.java
git add -- backend/src/main/java/com/backhaulconnect/demo/infrastructure/SyntheticDemoSeeder.java
git add -- backend/src/main/resources/openapi/phase5.json
git add -- backend/src/test/java/com/backhaulconnect/AdminSafetyHttpIT.java
git add -- backend/src/test/java/com/backhaulconnect/DemoSeedConfigTest.java
git add -- backend/src/test/java/com/backhaulconnect/SyntheticDemoSeedIT.java
git add -- compose.demo.yaml
git add -- docs/08-API-SPECIFICATION.md
git add -- docs/10-TEST-PLAN.md
git add -- docs/11-DECISIONS.md
git add -- docs/15-PHASE5-IMPLEMENTATION.md
git add -- docs/16-PHASE5-TRACEABILITY.md
git add -- docs/17-PHASE5-API-HANDOFF.md
git add -- docs/18-SYNTHETIC-DEMO.md
git add -- docs/19-PHASE5-REVIEW-PR-PLAN.md
git add -- docs/uml/03-domain-class.puml
git add -- docs/uml/05-application-class.puml
git add -- docs/uml/16-component.puml
git add -- docs/uml/rendered/03-domain-class.svg
git add -- docs/uml/rendered/05-application-class.svg
git add -- docs/uml/rendered/16-component.svg
git add -- scripts/init-demo-env.py
git add -- scripts/seed-synthetic-demo.py
git add -- tests/reports/phase5-independent-review/COMMIT-COMMANDS.md
git add -- tests/reports/phase5-independent-review/FILES.txt
git add -- tests/reports/phase5-independent-review/PROPOSED-PR-BODY.md
git add -- tests/reports/phase5-independent-review/REPORT.md
git add -- tests/reports/phase5-independent-review/actual-cli-data-counts.txt
git add -- tests/reports/phase5-independent-review/actual-cli-demo-manifest.json
git add -- tests/reports/phase5-independent-review/actual-cli-rerun-refused.txt
git add -- tests/reports/phase5-independent-review/contract-compatibility.json
git add -- tests/reports/phase5-independent-review/contract-validation.json
git add -- tests/reports/phase5-independent-review/jacoco.xml
git add -- tests/reports/phase5-independent-review/mysql-test-demo-manifest.json
git add -- tests/reports/phase5-independent-review/original-test-preservation.json
git add -- tests/reports/phase5-independent-review/python-tests.txt
git add -- tests/reports/phase5-independent-review/remote-ci-observed.json
git add -- tests/reports/phase5-independent-review/test-summaries.json
git add -- tests/reports/phase5-independent-review/verification-summary.json
git add -- tests/reports/phase5-independent-review/verified-source-sha256.json
git add -- tests/test_demo_scripts.py
git diff --cached --check
git diff --cached --stat
git diff --cached
git commit -m "fix: close Phase 5 review findings and add safe synthetic demo"
git push -u origin feature/matching-engine
```

After push, record the new head SHA and its passing GitHub Actions run. Check for an existing main-target PR before creating another. Optional GitHub CLI commands (not executed by agent):

```sh
gh pr list --repo VWINDQ/Backhaul-Connect --base main --head feature/matching-engine
gh pr create --repo VWINDQ/Backhaul-Connect --draft --base main --head feature/matching-engine --title "Complete Phase 5 backend with independent-review safety fixes" --body-file tests/reports/phase5-independent-review/PROPOSED-PR-BODY.md
```

If a PR already exists, update it rather than run create. If gh is unavailable, use GitHub compare/create UI with these same base/head/title/body. No merge/auto-merge/force-push/deployment command is included. Full plan: docs/19-PHASE5-REVIEW-PR-PLAN.md.
