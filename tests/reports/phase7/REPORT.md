# Phase7 — actual execution report

Baseline2be4b1e1dc93da38253ec524d2185d8ecf740b9a; user authorizes7.0–7.7 on2026-12-04 Asia/Bangkok. This report is updated as checks actually complete, not a completion claim. Backend branch fix/phase7-backend; frontend fix/phase7-frontend uses separate worktree. Historical reports unchanged. No Phase8–10 implementation or automatic merge.

| Milestone | Actual result | Evidence / limitations |
|---|---|---|
|7.0|PASS real MySQL/Spring Boot/React/Chrome with FIXTURE|7.0/readiness.json,7.0/carrier-login.png,7.0/environment.json; new isolated DB/Flyway1–4, health/proxy200, login/role/protected-route redirect verified|
|7.1|PASS actual HTTP42/42|7.1/api-operations.json,7.1/live-openapi.json; schemas/types/time/IDs/decimal/version/error/pagination/privacy checks; generated comment refreshed on frontend branch|
|7.2|PASS scoped local security|7.2/security-http.json13 cases;preserved real auth2,new cross-tab/late2,stored-input1,idle-expiry1;frontend unit8/lint PASS;dependency audit0;cross-tab/no-production-HTTPS limits explicit|
|7.3|PASS scoped FIXTURE + bounded LIVE|7.3/matching-mysql.json19 IT;12 unit;Chrome matching1;live-provider-requests.json6/6 and live-geometry.json/screenshot;no performance claim|
|7.4|PASS realMySQL/browser|43 targetedtransaction/adminIT;original2 browserjourneys+newworkflow1;exactcapacityrestore/duplicate409/rebook/deliver/history|
|7.5|PASS scoped engines|Chrome/Chromium/WebKit final16/16each0failure/skip/retry;screenshots inspected;actualSafari/Edge/manualVoiceOver/nativezoom limits explicit|
|7.6|PASS scoped matrix|76individualACrows+DT01–18+NFR26;backend/browser/controlled/FIXTURE/LIVE/NOTVERIFIED distinguished|
|7.7|PASS_SOURCE_HEAD_PUSH_PR_CI|172backend,60contracts,Python3+9,frontend11/lint/types/build/audit0,UML18;freshcoverage>=80%;verified code-headPush/PRCI,see7.7/ci-evidence.json|

Two npm dev-tool dependency advisories were fixed during7.2;final audit0. Preserve evidence of failures/limitations and classify confirmed defects P0–P3 before exit. Final complete case/command/source lists, bug register, AC/DT/NFR evidence, coverage and CI identifiers will be recorded from actual runs.

## Final local gate commands and results

| Command | Actual result | Evidence |
|---|---|---|
| `python3 scripts/backend.py clean verify` | PASS172/172=74unit+98IT;0failure/error/skip;171originalpreserved+AC40controlledHTTPcase | 7.7/backend-tests.json |
| `python3 scripts/validate-contract-artifacts.py` | PASS60/60 | 7.7/contract-validation.json,contracts.txt |
| `python3 -m unittest discover -s tests -p 'test_demo_scripts.py' -v` | PASS3 | 7.7/demo-scripts.txt |
| `python3 -m unittest discover -s tests -p 'test_maven_bootstrap.py' -v` | PASS9 with localnetworkpermission;initialsandbox4binderrorsrecorded | 7.7/maven-bootstrap.txt,failure-history.json |
| `npm ci` | PASS,audit0 | 7.7/frontend-npm-ci.txt |
| `npm run lint`, `npm run typecheck`, `npm run test`, `npm run build` | PASS;9unit(7original+2regression) | 7.7/frontend-checks.json |
| `node node_modules/openapi-typescript/bin/cli.js ../backend/src/main/resources/openapi/phase5.json -o src/api/generated/phase5.ts --check` | PASS;APIshapesunchanged | 7.7/frontend-checks.json |
| `BACKHAUL_REAL_DEMO=1 [engineenvironment] ... playwright test --workers=1` | Full16/16eachChrome158/Chromium140/WebKit26;0skip/retry | 7.7/*-browser.json;5new+11original |
| `java -Djava.awt.headless=true -jar .local-tools/downloads/plantuml.jar -checkonly docs/uml/*.puml` | PASS18unchangeddiagrams;initialsandbox134recorded | 7.7/uml-validation.json |

FreshJaCoCo:domain482/488=98.7705%,matching280/291=96.2199%,union692/707=97.8784%;all>=80%.SafeenvironmentrunnerstartedfinalJAR8081successfullybeforefinalChromejourney;noapplicationJava/security/businessAPIchange.

## Findings, failures and limits

BugregisterP7-001–006fixedorCIpending;noobservedP0/P1.P7-007P3historicalnavy/tealguidancediffersmergedblack/yellowdesign;ownerreviewneeded,nosilentapprovedrequirementchange.Allfailed/abortedharnessruns,rejectedtar8proposal,WebKitIPv4andkeyboardplatformdiagnostics,localtoolpermissionsrecordedinfailure-history.json. Finalsuccessfulrunsareexplicitnotautoretried.

ActualSafari27.2NOT_VERIFIED:RemoteAutomationdisabled;Edgenotinstalled;manualVoiceOver/nativebrowsermenuzoomnotverified.CSS200%reflowandaccessiblelabels/keyboardchecked.WebKitnotSafari.NoHTTPSproduction/load/capacity/trucksuitability/usabilityexperimentclaim.BoundedexternalLIVEonly6actualpublicBerlincalls;noautomaticLIVErerunCI.Cross-tabstale403failclosed/manualreload,noautomaticbroadcast.NFR01–05/20Phase8;HTTPSPhase9;Phase8–10notstarted.

## Publication / independent review

Main2be4b1eunchanged;MainCI47292913000successverifiedthroughGitHubAPI.Separatefix/phase7-backendandfix/phase7-frontendworktrees;nooverwrittenteammatechanges.RemoteCIfornewcommitsstillPENDINGuntilactualGitHubexecution.Noautomaticmerge.Updatedfilesandsource/evidenceinventoryrecordedseparatelybeforepublication;privateenv/runtime/logsnotcommitted.

## PR CI incident and focused correction

Initialfrontendpush47345945687passed16browsercases,butPR47346267493oneAdminImpactassertionfailed(15PASS/1FAIL).Thedefaultreporthistoricalcutoffcanexcludefreshseeddata;backendcorrectlyappliesdeliveredAtin[from,to).Existing7.4freshShipperreportalsoverifieddefault0afterDELIVERED.Noretry/sleep/datarewriteorbackendrulechange.Impact-onlysecondprecisionfiltersnowselectexactpastserver-asOfcutoff;testassertsreal200/completed>0/FIXTUREandretainsoriginalheadingassertion.2newtimeunitregressionsincreasefrontend9→11;affectedChrome2/2andWebKit2/2PASSafterzero-secondnativecanonicalizationfix.Newfrontendheadf1c3be0CIpendingbeforeexit.Incidentandallfailedrunsretainedin7.7/ci-impact-window-incident.json/failure-history.json.

Modifiedfileinventory:modified-files.json(groupedbyseparatereviewbranches);sourcehashesinsource-inventory.json.BackendapplicationJava,approveddocs01–04/APIfieldshapes/writeguardunchanged.RootREADMEcurrentlocalfrontendcountissupersededbythisincidentfollow-upuntilfinalstatusrefresh.

## Independent review / merge plan

DraftPR#6backendand#7frontendtargetmain;reviewbothasonePhase7acceptancepackage.Eachbranchpreservesteammatebaselineandsharedcontracts.Mergeremainsownercontrolled;noneperformed.Reviewerchecksactualruns/incident,matrixscopesandbrowserlimitations/P3palettealignment;donotinterpretcontrolled/FIXTUREasexternalLIVEorperformanceevidence.Afterownermerges,mainfrontendworkflowshouldrunforrelevantpaths;nomerged-mainCIofnewworkflowcanbeclaimedbeforethat.Phase8requiresseparateauthorization.

## Phase7 exit result — ready for independent review

ครบ7.0–7.7ตามscope;no unresolvedP0/P1.All171backendtestsandoriginalfrontendcasespreserved.Backend172/contracts60/domain98.77%/matching96.22%;frontendfinal11unit,fullremote16browserbothpushandPRPASSonf1c3be0.AfterImpactfollow-uplocalonlyaffectedChrome/WebKit2casesrerun;priorfull16eachengineevidenceretained,notmisrepresentedassame-headfullrerun.

Backend143f66e:Push47346052406/PR47346253165success.Frontendf1c3be0:FrontendPush47347948580/PR47347956218andBackendPush47347948773/PR47347956363success.Rootfinalfollowupisdocs/evidenceonly;latestPR6CIcheckedafterpublication.FinalcurrentCIlinkswillalsobereportedinreviewhandoff.

DraftPR[6](https://github.com/VWINDQ/Backhaul-Connect/pull/6)and[7](https://github.com/VWINDQ/Backhaul-Connect/pull/7)targetmainforindependentreview;nomergeperformed.Phase8–10notstarted.AllknownlimitationsandP3palettealignmentremainexplicit.Stopatthisgate.
