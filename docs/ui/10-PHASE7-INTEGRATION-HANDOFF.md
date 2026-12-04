# Phase7 frontend/backend coordination

Owner authorizes sequential7.0–7.7 from merged2be4b1e, no Phase8 experiments/deployment/automatic merge. Backend/docs/evidence work on fix/phase7-backend; frontend/browser/accessibility/CI corrections on fix/phase7-frontend in this separate worktree. Do not overwrite teammate changes or edit approved API fields independently.

7.0 real local Spring Boot/MySQL/FIXTURE runs8081; Vite5174 proxies8081; Chrome158.0.8127.91 actual login/protected-route check PASS. Private .env.demo is generated for this new isolated instance only, ignored0600, not shared in repo/logs. Existing databases/credentials unchanged.

7.1 backend actual HTTP contract probe covers42/42 operations; schema/source parity and canonical/error semantics PASS. Generated frontend phase5.ts differed only in suspendAccount description after PR#5; regenerated in this branch (P7-001/P3), no type shape or approved contract change. Work blocker is ACCOUNT_HAS_OPEN_WORK; self/last-active Administrator remains INVALID_STATE. Typescript typecheck and fresh independent generation comparison PASS.

7.2 PASS scoped local:13 real HTTP security cases,2 preserved real-browser auth cases,new cross-tab/late-response2,stored-input escaping1,real idle-expiry recovery1. Two dev dependency advisories fixed:cross-spawn7.1.2;Tailwind4.1.18 patch cohort removes old oxide tar installer entirely. Rejected tar8 override after real compatibility failure; no incompatible override remains. Native scanner regression+all original tests=8 PASS;lint PASS;audit0. No app dependency/contract field change. Cross-tab stale write403/no replay and manual reload recovery verified;automatic cross-tab broadcast absent. HTTPS/manual screen-reader/cross-browser verification not claimed here. Full failures/evidence on backend phase7 report;remaining milestones proceed sequentially.

## Phase7.3–7.7 actual follow-up

LIVEauthorizedgeometryverifiedinactualChrome(onebounded6calljourney)whilecomparisonredacted. LIVEOSRM/ODbL/fixmaplinksaddedonlyLIVE;FIXTUREnevermisattributed. MatchingUIpreservesserverorderforall3strategies;unrounded/tiesremainserver-owned. NullimpactN/Aisdistinct0;noestimatedimpactclaimasobservedbenefit. Quoteexpiry/stale409requiresfreshquoteandreconfirmation;tokeninitializationawaitedafterlogin,no403mutationretry,cross-tabfailclosedthenmanualreload.

Full16/16actualChrome/Chromium/WebKitPASS0skip/retry;realMySQL/FIXTURE. ActualSafariRemoteAutomationdisabled/Edgeabsent/manualVoiceOver/nativezoomunverified.CSS200%/responsive375-768-1440/keyboard/dialogfocus/mapresize/longThai/loading/errorcasesverified.Selectedscreenshotsinspected.CIworkflowmain/contracttriggerandisolatedrealbackendjobadded;exact-headremoteCIstillpendinguntilpublished.Independentreviewrequiredbeforemerge.NoPhase8/deploy.

PRCIincident:Impactdefaultperiodishistoricalandcanexcludejust-completedfixtures.Precisepastreportfiltersnowacceptseconds(withoutchangingdefault/backend/rules);AdminbrowsertestusesactualdeliveredAt/asOf.Noarbitrarysleepsorretries.Fullincident/resultsonbackendPhase7report.Newfrontendunitcount11;onlyaffectedImpactbrowsercasesrerunlocallyafterpatch.
