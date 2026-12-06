# Phase 9 handoff / review gate

Scope: owner-approved deployment-only work from merged mainbe561e3328d93a8aea602ac791f88c2e5d33a128 onfeature/phase9-deployment,0THB newcloudbudget. NoPhase10,automaticmerge,paidresourcesorapprovedbehaviorchanges. See current `tests/reports/phase9/REPORT.md` for exact measured status and limitations; this runbook does not independently mark milestones PASS.

Reviewer should inspect pinned Docker stages/context, immutable image/source/config inventory, nonroot/readonly/resource controls, fresh synthetic import/environment isolation, runtime/migration privileges, actual TLS/session/CSRF/proxy tests, API versus SPA routing, real production browser evidence, backup HMAC/empty-target restore/refusal/tamper behavior, persistent-volume release rollback and unchanged baseline hashes.

Hosting: no owner cloudaccount/server. Temporary local tunnel can demonstrate onlineHTTPS only for its measured lifetime; permanenthosting/region/quota/DNS/SSH/firewall/offsiteownershipgates remain external. No confirmed productionSLA/minimumcapacity/publicLIVEscalability. Owner must manually create an eligible account/server and approve any identity/card/billing/DNS/materialinfrastructurerisk step before permanent provisioning; do not sendsecretsinchat.

Regression inventory:172backend,11unitfrontend,60contract,all16existingbrowsercasesinreal-backendmode(includes4public),plus4publicseparately;derivedproductionjourneysrecordedseparatelywithnoAPIinterception. Historical “16real+4public” wording is clarified by actual test inventory, not by removing/skipping tests. Coverage>=80%domain/matching. UML18syntaxandaffecteddeploymentrenderrequired. No automatictestretries.

Preserve Phase8 original observations: P8-001ACCEPTED_RESIDUAL_RISK,rootUNCONFIRMED/notFIXED;NFR03controlledlocalPASS/reliabilityowneraccepted,externalLIVENOT_VERIFIED;NFR20WAIVED/humans0;failedJFRshutdownexportandunexecuteddiagnosticrerunsremainhistorical. P7-007palette documentationdiscrepancyawaitsownerapproval;nofrontendredesign.

Phase9exitrequiresactualtrustedpublicHTTPS,allrequiredlocal/deployedchecks,evidence,independentreviewandownerapproval. Ifa prerequisitecannotbeverified,reportPARTIAL/BLOCKEDspecificscopeinstead ofmarkingPhase9fullycomplete. PRtargetsmain;ownercontrolsthemergeandPhase10authorization.

## GitHub review handoff

[Draft PR #11](https://github.com/VWINDQ/Backhaul-Connect/pull/11) targets main. First review head `0e0250e0381244c6a0b44a9aaae2c0deb4d3245b` passed all four remote runs, attempt1: push Backend [47658748588](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47658748588), push Deployment preparation [47658748612](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47658748612), PR Backend [47658817901](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47658817901), PR Deployment preparation [47658817939](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47658817939).

Remote logs confirm74 unit+98 integration=172 backend tests,0 failures/errors/skips,60 contracts,11 frontend unit tests and16 browser cases. Packaging's explicit skipTests step is separate from the successful Backend regression job. Operator-safety also passed on push and PR. Machine-readable first-head evidence: `tests/reports/phase9/ci-evidence.json`. The final documentation-only handoff commit is checked separately on its exact current PR head; inspect current PR checks, not just these historical run links. No automatic merge or Phase9 full approval follows a green check. Public hosting429/no URL and2 High Caddy advisories remain open.
