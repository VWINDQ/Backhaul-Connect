"""Publish current-state overlays from actual closure evidence, preserving dated source observations."""
import json
from pathlib import Path
import subprocess
import sys
ROOT=Path(__file__).resolve().parents[2]
EXP=ROOT/'experiments'
REPORT=ROOT/'tests/reports/phase8-final-verification'
START='<!-- PHASE8-FINAL-VERIFICATION -->'
END='<!-- /PHASE8-FINAL-VERIFICATION -->'


def load(path):return json.loads(path.read_text())
def dump(path,value):path.write_text(json.dumps(value,indent=2,ensure_ascii=False,allow_nan=False)+'\n')
def overlay(path,body):
    text=path.read_text()
    if START in text:
        before,rest=text.split(START,1);_,after=rest.split(END,1)
        path.write_text(before+START+'\n'+body.strip()+'\n'+END+after)
    else:
        first,rest=text.split('\n',1)
        path.write_text(first+'\n\n'+START+'\n'+body.strip()+'\n'+END+'\n'+rest)


def table(headers,rows):
    return '\n'.join(['| '+' | '.join(headers)+' |','|'+'|'.join(['---']*len(headers))+'|',*['| '+' | '.join(str(v) for v in row)+' |' for row in rows]])


def main():
    summary=load(REPORT/'verification-summary.json');http=summary['nfr03'];s1=summary['route_sensitivity'];reg=summary['regression']
    if reg['status']!='PASS':raise ValueError('Full regression PASS required before final handoff')
    measured=[r for r in http['cohorts'] if not r['warmup']]
    all_rows=http['cohorts']
    searches=sum(r['n'] for r in all_rows);partials=sum(r['partial_responses'] for r in all_rows)
    calls=sum(r['provider_calls'] for r in all_rows)
    p95=http['worst_uninstrumented_measured_p95_ms']
    status=f'PR #9 merged / main `610d0496562c41f07895f02b23e6c12c85a12f94`; Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS on exact merged head. Owner accepts Phase8 conditionally pending P8-001/NFR03.'
    outcome=f'Follow-up: {searches} complete1000-candidate searches (30warmup+300measured; diagnostic100 excluded from latency adjudication), {calls:,} providercalls, {partials} partials. Uninstrumented worstcohort p95={p95:.3f}ms; NFR03 latency-target **{http["latency_target_status"]}**. Original v3 partial999/1000 retained; cause **UNCONFIRMED**, reliability/exit **NOT_VERIFIED pending explicit owner residual-risk decision**. No automatic incident closure.'
    sensitivity=f'Separate S1 trip-fixed sensitivity: {s1["complete_runs"]}additionalruns/{s1["datasets"]}datasets/{s1["request_observations"]:,}requests/{s1["simulated_allocations"]:,}simulatedallocations; primary120/30/52000/18979 unchanged. V1 inconsistent baselines found in{s1["route_baselines"]["original_inconsistent_trips"]:,}/{s1["route_baselines"]["trips_assessed"]:,}trips. S1 audited{s1["route_baselines"]["route_pairs_audited"]:,}pairs: fixed originalkm/duration pertrip, unchanged signed increments/detours. Neither model establishes geographic/road validity.'
    checks=f'New full regression PASS: {reg["backend"]["tests"]}backend, {reg["frontend_unit_tests"]}frontendunit, 16realbackend browser+4public, {reg["contract_checks"]}contracts,18UML; no failures/errors/skips or hidden retries. Domain{reg["coverage"]["domain"]:.2f}%/matching{reg["coverage"]["matching"]:.2f}% coverage. Preserved {summary["preservation"]["protected_application_workflow_uml_files"]}protected files and all original raw evidence.'
    limits='NFR20 **WAIVED for MVP**, not PASS; actualhumanparticipants0. ExternalLIVEcapacity/trucksuitability and P7-007palette documentation remain limitations. No Phase9/10/deployment/automaticmerge. Current public exports use symbolic workstation paths; old archive paths are listed without rewriting historical evidence.'
    block='## Current Phase 8 independent-review follow-up — 2026-12-06\n\n'+status+'\n\n'+outcome+'\n\n'+sensitivity+'\n\n'+checks+'\n\n'+limits
    for name in ['README.md','PLAN.md','PROGRESS.md','docs/11-DECISIONS.md']:
        path=ROOT/name
        if name=='README.md':path.write_text(path.read_text().replace('## Current status — Phase 8 automated evidence ready','## Historical snapshot — Phase 8 automated evidence ready'))
        if name=='PROGRESS.md':path.write_text(path.read_text().replace('# Phase 8 independent-review follow-up — 2026-12-06 (in progress)','# Phase 8 independent-review initialization — historical snapshot'))
        overlay(path,block+'\n\nActual report: '+('[final verification](tests/reports/phase8-final-verification/REPORT.md)' if '/' not in name else '[final verification](../tests/reports/phase8-final-verification/REPORT.md)'))

    # Current summaries are mutable status views; original detailed regression folder/history remain intact.
    dump(ROOT/'tests/reports/phase8/regression-summary.json',reg)
    sys.path.insert(0,str(EXP/'scripts'))
    import analyze
    nfr=analyze.nfr()
    old=ROOT/'tests/reports/phase8/verification-summary.json'
    current=load(old)
    current.update(status='CONDITIONALLY_ACCEPTED_PENDING_P8_001_OWNER_DECISION',merged_baseline=summary['merged_baseline'],
        merged_pr=9,main_backend_ci=summary['main_backend_ci'],independent_review_status=summary['owner_review'],
        closure_evidence='tests/reports/phase8-final-verification/verification-summary.json',nfr=nfr,regression=reg,
        actual_human_participants=0,open_gates=['P8-001 causal/reliability residual-risk decision by owner; no automatic closure'],
        phase8_final_verification={'nfr03_latency_target_status':http['latency_target_status'],'nfr03_reliability':'NOT_VERIFIED_PENDING_OWNER_DECISION','causal_status':'UNCONFIRMED','sensitivity_model':s1['model_id']})
    sanitized=json.dumps(current,indent=2,ensure_ascii=False).replace(str(ROOT),'<repo>').replace(str(Path.home()),'<user-home>')
    old.write_text(sanitized+'\n')
    overlay(ROOT/'docs/23-PERFORMANCE-EVALUATION.md',block+'\n\n[Detailed follow-up report](../tests/reports/phase8-final-verification/REPORT.md). Sections below retain primary experiment results.')
    overlay(ROOT/'tests/reports/phase8/REPORT.md',block+'\n\n[Detailed follow-up report](../phase8-final-verification/REPORT.md). Original primary results below.')
    overlay(ROOT/'tests/reports/phase8/BUG-REGISTER.md','## P8-001 follow-up — 2026-12-06\n\n'+outcome+'\n\n[Hypothesis/evidence review](../phase8-final-verification/CAUSAL-REVIEW.md). Material production observability/behavior changes require a separate justified decision. Original incident row below is preserved.')
    overlay(EXP/'design/OWNER-ACTIONS.md','## Proposed owner decision — Phase 8 final verification\n\n'+outcome+'\n\nหากยอมรับ residual risk สำหรับ MVP ให้บันทึกคำอนุมัติชัดเจนว่า **ยอมรับ P8-001 เป็น known intermittent routing-unavailability risk ภายใต้ controlled local evaluation; root cause ยัง UNCONFIRMED; ยืนยัน NFR03 latency PASS เฉพาะ workload ที่วัด และอนุมัติ Phase8 exit พร้อม accepted risk**. ข้อความนี้เป็นข้อเสนอ ยังไม่ใช่ owner approval. อีกทางเลือกคือเก็บ gate ไว้แล้วอนุมัติ targeted diagnostics เพิ่ม; ไม่มี requirement/phase/deployment เปลี่ยนอัตโนมัติ. NFR20 waiver ไม่ต้องอนุมัติซ้ำ.')

    latency=table(['Cohort','MeasuredN','p50 ms','p95 ms','p99 ms','Partial / all110','Providercalls / all110','NFRtiming'],[
        [r['run_id'],r['n'],f'{r["latency_ms"]["p50"]:.3f}',f'{r["latency_ms"]["p95"]:.3f}',f'{r["latency_ms"]["p99"]:.3f}',
         sum(x['partial_responses'] for x in all_rows if x['run_id']==r['run_id']),sum(x['provider_calls'] for x in all_rows if x['run_id']==r['run_id']),
         'excluded: observer/JFR' if r['diagnostic'] else 'uninstrumented'] for r in measured])
    tradeoffs=table(['Scale','Strategy','V1 success %','S1 success %','Paired change pp (mean/10seeds)','95% paired-seed CI pp'],[
        [r['scale'],r['strategy'],f'{r["original_mean_success_pct"]:.3f}',f'{r["s1_mean_success_pct"]:.3f}',f'{r["paired_success_difference_pp"]:+.3f}',
         '['+', '.join(f'{x:+.3f}' for x in r['paired_seed_mean_difference_ci95_pp'])+']'] for r in s1['per_scale_strategy']])
    report='''# Phase 8 independent review — final verification report (2026-12-06)

งานตรวจตามขอบเขตที่อนุมัติเสร็จแล้ว ผลไม่ใช่การประกาศ incident fixed หรือ unconditional Phase8 approval.

## 1. Merged baseline and independent review

'''+status+'''

Independent review ยืนยัน120completeallocationexperiments/30deterministicdatasets/identicalpairedhashes/52000requestobservations/18979simulatedallocations/actualproductionJava reuse. [Remote baseline evidence](merged-baseline-ci.json) แยกจาก local follow-up; ยังไม่มี remote CI ของ focused branch ที่ยังไม่ push.

## 2. P8-001 causal findings

Root cause **UNCONFIRMED**. [Causal review](CAUSAL-REVIEW.md) แสดง original410searches/296400provider200logs, สมมติฐานtransport/EOF/parsing/deadline/pacing/queue/dataset/exceptionhandling และข้อจำกัดย้อนหลัง. Provider HTTP200/write ไม่ยืนยันclient completion. เวลา fullsearch4.97s ไม่ใช่หลักฐาน per-fetch5s timeout. ไม่มีหลักฐานให้เปลี่ยน production algorithm/security/guard/dependency version.

Evaluation-only observer ใช้ actual adapter/HttpClient/future/limited subscriber เดิม;เพิ่ม callback counters และ JFR แบบไม่บันทึก messages/headers/URI/body/credentials/session/CSRF/signedquotes. Fault controls normal/malformed/truncated/timeout ให้ผลเดิมถูกต้อง;ไม่รวมกับ workloadปกติและไม่ใช่ proof ของ root causeเดิม. [TCP environment](transport-environment.json) เป็น global read-only observation ระหว่างcohortB; countersส่วนใหญ่0แม้มีtraffic จึงไม่ใช่หลักฐานว่าไม่มี network errors หรือว่า ephemeral ports เป็นสาเหตุ.

## 3. NFR-03 measurements and status

'''+latency+'\n\n'+outcome+'''

แต่ละsearch ตรวจeligible/unavailable/returned/partial/providerattemptsจริง โดยไม่truncate. Quantilesใช้linearinterpolation;แยก10warmupsออกจาก100measuredในแต่ละcohort. Raw counts/latencies, sourcecommit,providerbodyhashes,HTTPstatus/trace และ environment อยู่ใน [NFR03follow-up](nfr03-follow-up.json) และ experiments/results/closure-http-*. ก่อน/หลังแต่ละcohortตรวจ16persistedinvariants; countsและviolationsดูraw integrity.csv. Provider1ms/HTTP1.0/Content-Length และ adapterconnect2000/request5000/comparison15000/queue1000ms/concurrency4/mininterval0/retries0/2MB เท่าเดิม. Actual local MacM4/16GiB/JDK21.0.13.1+2/heap512MiB–2GiB/MySQLpinneddigest. Diagnosticcohortไม่ใช้ตัดสินlatencytargetเพราะobserver/JFR overhead. Shared development machine;ไม่อ้างexternalLIVEหรือproductioncapacity.

## 4. Synthetic route consistency and S1 sensitivity

ยืนยันv1 `Evaluation.route(seed,trip,request)` ทำให้tripเดียวกันมี originaldistance/durationต่างกันข้ามrequests. Algorithmsภายในpairedblockยังได้hashเดียวกันจึงfairภายใต้syntheticrecipe แต่ไม่มีfixedphysicalbaseline: timefeasibility/coverage/impactและexternalvalidityได้รับผล. ปัญหานี้ไม่ใช่ productionroutingbehavior.

'''+sensitivity+'\n\n'+tradeoffs+'''

S1 เลือก originalจากrequest0คงที่ต่อtrip;คงsigneddistanceincrementของทุกpairรวมnegative และคำนวณnewduration/3legsใหม่60s/km. ตรวจallroutepairsและpairedhash/stateisolation. Original120runsไม่ได้overwrite. เวลารวม/ETAและeligibilityเปลี่ยนได้แม้detour/freightของpairเดิมไม่เปลี่ยน; success/tradeoffsจึงต้องดูpairedseedและcommonmatchedrequests. Conditionalmetricsเก็บknown/null/negativeและintersectionใน [per-seed](sensitivity-per-seed.csv), [conditional metrics](sensitivity-conditional-metrics.csv), [common matches](sensitivity-common-matches.csv), [S1summary](route-sensitivity.json). ไม่ใช้allocationsเป็นindependentreplicates ไม่บังคับBalancedชนะ;ยังเป็นplaceholdergeography/greedyfixedorder ไม่ใช่roadmodel/realemissions.

## 5. Full regression and preservation

'''+checks+'''

[Full regression commands/results](regression-summary.json) และ datedlogsอยู่ในfolderที่อ้างในsummary. Existing172backendtestsรวมbooking/adminconcurrency, actualMySQL/Flyway/security/CSRF. ไม่มีtestdeleted/skipped/retried. Pythonexperimenttests17, originalJava22assertions +196sensitivitypairchecks +4observerfaultcontrols. Demo3/bootstrap9, frontendlint/typecheck/build/generatedtypes check. [Preservation audit](preservation-audit.json) เทียบ345protectedapplication/workflow/UML filesและoriginalrawinputs/results/testlogsกับ610d049. Historicalreports/v3/v4/5000probeอยู่ครบ. [Privacy review](privacy-review.json) ตรวจknownprivatecredentialvaluesโดยไม่แสดงค่า; currentexportsไม่มีhomepaths แต่originalarchivesบางไฟล์ยังมีpathsและGit historyไม่ได้purge.

## 6. Actual commands and changed files

```
python3 experiments/run.py test
python3 experiments/scripts/final_verification.py --run-id closure-http-a
python3 experiments/scripts/final_verification.py --run-id closure-http-b
python3 experiments/scripts/final_verification.py --run-id closure-http-diagnostic --diagnostic
python3 experiments/scripts/trip_fixed_sensitivity.py --run-id sensitivity-trip-fixed-v1
python3 experiments/scripts/final_regression.py
python3 experiments/scripts/final_analysis.py
python3 experiments/scripts/final_documentation.py
python3 experiments/scripts/final_privacy_review.py
```

Performancecohortsรันก่อนsensitivity/fullregression ไม่รันหนักพร้อมกัน. Existingregressionrunnerเรียก `python3 scripts/backend.py clean verify`, Pythondemo/bootstrap,60contracts,18UML และ frontendnpm/Playwrightครบ; rawcommand/exitsอยู่ในnewsummary. Actual Chrome executableใช้environmentตามเครื่อง. [Modifiedfiles](modified-files.txt): evaluation-onlyJava/Python/tests/design, newclosure/S1evidence, currentREADME/PLAN/PROGRESS/DecisionLog/NFR/report overlays;ไม่มีproduction/frontend/workflow/UML/dependencysourcechanges.

## 7. Remaining limits and proposed Phase 8 exit decision

'''+limits+'''

เสนอให้ owner ตรวจผลและตัดสิน **accept scoped residual risk for MVP** หรือคงP8-001/NFR03readinessgateเพื่อเก็บtargeteddiagnosticsเพิ่ม. การไม่reproduceในfinitecorrelatedsearchesไม่พิสูจน์zerofailureprobabilityหรือrootcause;ยังไม่ตั้งP8-001เป็นFIXED/CLOSEDและยังไม่เปลี่ยนNFR03เป็นunqualifiedPASS. หากownerยอมรับต้องบันทึกacceptedriskแยกจากlatencytargetPASS. No automaticmerge/Phase9/10/deployment. [Review/PRplan](PR-PLAN.md).
'''
    (REPORT/'REPORT.md').write_text(report)
    (REPORT/'PR-PLAN.md').write_text('''# Focused review/PR plan

Branch `fix/phase8-final-verification` → `main`; baseline610d049/PR9. Suggested title: `test: verify Phase 8 complete-search reliability and route sensitivity`.

Review evaluation observer delegates exact requests/handlers/futures and remains outside production JAR; diagnostic timings excluded; originalrawhistory preserved; source/hash boundaries and actualregression evidence; syntheticS1 pair consistency/externalvalidity; currentdocs/NFR20waiver. See REPORT.md and modified-files.txt.

Source/design committed before eachmeasurement; evidence commits remain separate because rawrunmetadata references exact sourcecommits. No squash/rewrite assumed. Owner reviews/authorizes publication and checks exactnewhead CI before merge; agent does not automaticallymerge. After owner merge verify mergedmainchecks separately. No claim currentlocalregression equals unpublishedremoteCI. P8-001/NFR03residualrisk requires explicitownerdecision; PRmerge alone is not incidentclosure.
''')
    changed=subprocess.check_output(['git','diff','--name-only',summary['merged_baseline']],cwd=ROOT,text=True).splitlines()+subprocess.check_output(['git','ls-files','--others','--exclude-standard'],cwd=ROOT,text=True).splitlines()
    (REPORT/'modified-files.txt').write_text('\n'.join(sorted(set(changed)))+'\n')
    print('Updated current status, decision/NFR overlays and focused report; causal/owner gate remains open')


if __name__=='__main__':main()
