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
    sys.path.insert(0,str(EXP))
    from owner_acceptances import phase8_acceptance
    acceptance=phase8_acceptance()
    if reg['status']!='PASS':raise ValueError('Full regression PASS required before final handoff')
    measured=[r for r in http['cohorts'] if not r['warmup']]
    all_rows=http['cohorts']
    searches=sum(r['n'] for r in all_rows);partials=sum(r['partial_responses'] for r in all_rows)
    calls=sum(r['provider_calls'] for r in all_rows)
    p95=http['worst_uninstrumented_measured_p95_ms']
    status=f'PR #9 merge เข้า main `610d0496562c41f07895f02b23e6c12c85a12f94` แล้ว ตรวจ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) ว่า PASS บน exact merged head จริง ผู้ใช้ยอมรับ Phase 8 แบบ conditional โดยยังรอ P8-001/NFR-03.'
    outcome=f'วัดเพิ่ม {searches} searches ที่ประเมินครบ 1,000 candidates ต่อครั้ง: 30 warmups + 300 measured searches โดยแยก diagnostic 100 measured searches ออกจากการตัดสิน latency target รวม {calls:,} provider calls พบ {partials} partial responses. Worst measured p95 ของสอง uninstrumented cohorts = {p95:.3f} ms; NFR-03 latency target **{http["latency_target_status"]}**. เก็บ v3 partial 999/1,000 เดิมไว้ สาเหตุยัง **UNCONFIRMED** และ reliability/exit ยัง **NOT_VERIFIED รอ owner ตัดสิน residual risk** ไม่ปิด incident อัตโนมัติ.'
    if acceptance:
        status='ผู้ใช้อนุมัติ Phase 8 scoped residual risk สำหรับ MVP เมื่อ 2026-12-06 จาก reviewed commit `7cc020c2ed1a9262b616b333026464230c9e3731`. P8-001 = **ACCEPTED_RESIDUAL_RISK**, root cause = **UNCONFIRMED**, underlying incident **ไม่ใช่ FIXED**. Baseline main `610d049` / PR #9 และ Backend CI [47551045034](https://github.com/VWINDQ/Backhaul-Connect/actions/runs/47551045034) PASS คงเดิม รอ independent GitHub review และ final merge approval สำหรับ branch นี้.'
        outcome=outcome.replace('และ reliability/exit ยัง **NOT_VERIFIED รอ owner ตัดสิน residual risk** ไม่ปิด incident อัตโนมัติ.','และ NFR-03 reliability gate = **OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK** ตาม owner decision เฉพาะ MVP. External LIVE routing scalability = **NOT_VERIFIED**. ไม่มีการอ้างว่า incident ถูกแก้หรือทดสอบ production scalability แล้ว.')
    sensitivity=f'S1 sensitivity แยกเพิ่ม {s1["complete_runs"]} runs / {s1["datasets"]} datasets / {s1["request_observations"]:,} requests / {s1["simulated_allocations"]:,} simulated allocations เก็บ primary 120 runs / 30 datasets / 52,000 requests / 18,979 allocations เดิมครบ พบ v1 baseline แปรตาม request ใน {s1["route_baselines"]["original_inconsistent_trips"]:,}/{s1["route_baselines"]["trips_assessed"]:,} trips. ตรวจ S1 ครบ {s1["route_baselines"]["route_pairs_audited"]:,} pairs ว่าตรึง original distance/duration ต่อ trip และคง signed increments/detours ทั้งสอง model ยังไม่ยืนยัน geographic/road validity.'
    checks=f'Full regression รอบใหม่ PASS: Backend {reg["backend"]["tests"]}, Frontend unit {reg["frontend_unit_tests"]}, real-backend browser 16 + public browser 4, contracts {reg["contract_checks"]}, UML 18 ไม่มี failures/errors/skips หรือ hidden retries ในรอบนี้ Coverage: domain {reg["coverage"]["domain"]:.2f}% / matching {reg["coverage"]["matching"]:.2f}%. ตรวจ protected files {summary["preservation"]["protected_application_workflow_uml_files"]} รายการและ original raw evidence ว่าคงเดิม.'
    if acceptance:checks=checks.replace('Full regression รอบใหม่ PASS:','ผล full regression ที่เก็บไว้ก่อน owner acceptance (dated logs) PASS:')
    limits='NFR-20 คง **WAIVED for MVP** ผู้เข้าร่วมจริง 0 คน ไม่มี usability PASS. JFR ของ diagnostic cohort ใหม่ export ไม่สำเร็จตอน shutdown จึงไม่มี class/stack evidence ส่วนนั้น แต่เก็บ callback counter snapshot ครบ แก้ future dumpOnExit และตรวจผ่าน lifecycle controls โดยไม่รัน cohort ซ้ำ External LIVE capacity/truck suitability และ P7-007 palette documentation ยังเป็นข้อจำกัด ไม่เริ่ม Phase 9/10, deploy หรือ automatic merge. Current public exports ใช้ symbolic paths; ระบุ paths ใน archive เก่าโดยคง historical evidence เดิม.'
    block=('## Current Phase 8 owner acceptance — 2026-12-06' if acceptance else '## Current Phase 8 independent-review follow-up — 2026-12-06')+'\n\n'+status+'\n\n'+outcome+'\n\n'+sensitivity+'\n\n'+checks+'\n\n'+limits
    for name in ['README.md','PLAN.md','PROGRESS.md','docs/11-DECISIONS.md']:
        path=ROOT/name
        if name=='README.md':path.write_text(path.read_text().replace('## Current status — Phase 8 automated evidence ready','## Historical snapshot — Phase 8 automated evidence ready'))
        if name=='PROGRESS.md':
            text=path.read_text().replace('# Phase 8 independent-review follow-up — 2026-12-06 (in progress)','## Historical Phase 8 initialization — 2026-12-06')
            if not text.startswith('# Backhaul Connect — Progress\n'):text='# Backhaul Connect — Progress\n\n'+text
            path.write_text(text)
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
    current['publication']={'primary_phase8':{'pull_request':9,'merged':True,'main_commit':summary['merged_baseline'],'main_backend_ci_run':47551045034,'main_backend_ci':'PASS'},
        'focused_follow_up':{'branch':'fix/phase8-final-verification','published':False,'new_head_remote_ci':'NOT_RUN','automatic_merge':False}}
    if acceptance:
        current.update(status=summary['status'],owner_acceptance=acceptance,
            open_gates=['Independent GitHub review and final owner merge approval; no automatic merge'],
            phase8_final_verification={'nfr03_latency_target_status':http['latency_target_status'],'nfr03_reliability':acceptance['nfr03_reliability_gate'],
                'p8_001_status':acceptance['incident_status'],'causal_status':'UNCONFIRMED','underlying_incident_fixed':False,
                'external_live_routing_scalability':'NOT_VERIFIED','sensitivity_model':s1['model_id']})
        current['publication']['focused_follow_up']={'branch':'fix/phase8-final-verification','publication_authorized':True,
            'exact_head_ci_evidence_location':'GitHub pull request and final handoff, verified after push; no unpublished CI result inferred',
            'independent_review_and_final_merge_approval_required':True,'automatic_merge':False}
    current['primary_report_generation_parent']=current.get('report_generation_parent')
    current['follow_up_report_generation_parent']=subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip()
    sanitized=json.dumps(current,indent=2,ensure_ascii=False).replace(str(ROOT),'<repo>').replace(str(Path.home()),'<user-home>')
    old.write_text(sanitized+'\n')
    overlay(ROOT/'docs/23-PERFORMANCE-EVALUATION.md',block+'\n\n[Detailed follow-up report](../tests/reports/phase8-final-verification/REPORT.md). Sections below retain primary experiment results.')
    overlay(ROOT/'tests/reports/phase8/REPORT.md',block+'\n\n[Detailed follow-up report](../phase8-final-verification/REPORT.md). Original primary results below.')
    overlay(ROOT/'tests/reports/phase8/BUG-REGISTER.md','## P8-001 follow-up — 2026-12-06\n\n'+outcome+'\n\n[Hypothesis/evidence review](../phase8-final-verification/CAUSAL-REVIEW.md). Material production observability/behavior changes require a separate justified decision. Original incident row below is preserved.')
    overlay(EXP/'design/OWNER-ACTIONS.md','## Proposed owner decision — Phase 8 final verification\n\n'+outcome+'\n\nหากยอมรับ residual risk สำหรับ MVP ให้บันทึกคำอนุมัติชัดเจนว่า **ยอมรับ P8-001 เป็น known intermittent routing-unavailability risk ภายใต้ controlled local evaluation; root cause ยัง UNCONFIRMED; ยืนยัน NFR03 latency PASS เฉพาะ workload ที่วัด และอนุมัติ Phase8 exit พร้อม accepted risk**. ข้อความนี้เป็นข้อเสนอ ยังไม่ใช่ owner approval. อีกทางเลือกคือเก็บ gate ไว้แล้วอนุมัติ targeted diagnostics เพิ่ม; ไม่มี requirement/phase/deployment เปลี่ยนอัตโนมัติ. NFR20 waiver ไม่ต้องอนุมัติซ้ำ.')
    if acceptance:
        overlay(EXP/'design/OWNER-ACTIONS.md','## Recorded owner acceptance — 2026-12-06\n\n'+status+'\n\n'+outcome+'\n\nOwner อนุมัติ commit/push และ focused PR ไป main แล้ว ขั้นต่อไปคือ independent GitHub review กับ final merge approval โดยไม่ auto-merge, deploy หรือเริ่ม Phase 9/10. Machine-readable decision: experiments/config/owner-acceptances.json. NFR-20 WAIVED สำหรับ MVP; actual human participants 0.')
        bug=ROOT/'tests/reports/phase8/BUG-REGISTER.md'
        text=bug.read_text().replace('|P8-001|P2 provisional verification blocker; cause UNCONFIRMED|','|P8-001|ACCEPTED_RESIDUAL_RISK for MVP; root UNCONFIRMED; underlying incident not FIXED|')
        text=text.replace('Original incident row below is preserved.','Original negative observations are preserved; current incident status records explicit owner acceptance. Pre-acceptance report is archived unchanged.')
        text=text.replace('Current owner overlay2026-12-05:','Historical waiver overlay2026-12-05 (superseded only by current scoped owner decision above):')
        text=text.replace('Scope limitation:humanusability','Historical pre-acceptance scope limitation:humanusability')
        bug.write_text(text)
        overlay(REPORT/'CAUSAL-REVIEW.md','## Recorded owner acceptance — 2026-12-06\n\n'+status+'\n\n'+outcome+'\n\n[Owner decision](OWNER-ACCEPTANCE.md). Historical causal evidence below remains unchanged; acceptance does not confirm a cause or fix.')
        causal=REPORT/'CAUSAL-REVIEW.md'
        causal.write_text(causal.read_text().replace('## Final follow-up observations — 2026-12-06','## Historical pre-acceptance follow-up observations — 2026-12-06'))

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

Evaluation-only observer ใช้ actual adapter/HttpClient/future/limited subscriber เดิม;เพิ่ม callback counters และพยายามเก็บ privateJFR แบบไม่export messages/headers/URI/body/credentials/session/CSRF/signedquotes. Fault controls normal/malformed/truncated/timeout ให้ผลเดิมถูกต้อง;ไม่รวมกับ workloadปกติและไม่ใช่ proof ของ root causeเดิม. [TCP environment](transport-environment.json) เป็น global read-only observation ระหว่างcohortB; countersส่วนใหญ่0แม้มีtraffic จึงไม่ใช่หลักฐานว่าไม่มี network errors หรือว่า ephemeral ports เป็นสาเหตุ.

**Instrumentation limitation:** JFR exportของcohortนี้หายจากshutdown IllegalStateException;ไม่มีclass/stackresultsใหม่ให้ตีความ. [Instrumentation incident](instrumentation-incident.json) และ recovered finalsnapshotบันทึก110000completedcomparisons/220000successfulclientfuturesและbodycompletions/80960000receivedbytesตรงกับprovidertotal; bodyerror/lengthmismatch/HTTPerror/unavailableทั้งหมด0 จึงไม่มีsurfacedparse/routevalidationfailure. Customstop/dump hook raceทำซ้ำได้ในlifecycle-onlycontrol;แบบdestination+dumpOnExitอ่านmarkerได้จริง. ไม่retryหรือแทนที่cohort;ไม่ได้ใช้instrumentationbugนี้อธิบายP8-001. Historical5000comparisonJFRprobeเดิมยังอยู่.

## 3. NFR-03 measurements and status

'''+latency+'\n\n'+outcome+'''

แต่ละsearch ตรวจeligible/unavailable/returned/partial/providerattemptsจริง โดยไม่truncate. Quantilesใช้linearinterpolation;แยก10warmupsออกจาก100measuredในแต่ละcohort. Raw counts/latencies, sourcecommit,providerbodyhashes,HTTPstatus/trace และ environment อยู่ใน [NFR03follow-up](nfr03-follow-up.json) และ experiments/results/closure-http-*. ก่อน/หลังแต่ละcohortตรวจ16persistedinvariants; countsและviolationsดูraw integrity.csv. Provider1ms/HTTP1.0/Content-Length และ adapterconnect2000/request5000/comparison15000/queue1000ms/concurrency4/mininterval0/retries0/2MB เท่าเดิม. Actual local MacM4/16GiB/JDK21.0.13.1+2/heap512MiB–2GiB/MySQLpinneddigest. Diagnosticcohortไม่ใช้ตัดสินlatencytargetเพราะobserver/JFR overhead. Shared development machine;ไม่อ้างexternalLIVEหรือproductioncapacity.

## 4. Synthetic route consistency and S1 sensitivity

ยืนยันv1 `Evaluation.route(seed,trip,request)` ทำให้tripเดียวกันมี originaldistance/durationต่างกันข้ามrequests. Algorithmsภายในpairedblockยังได้hashเดียวกันจึงfairภายใต้syntheticrecipe แต่ไม่มีfixedphysicalbaseline: timefeasibility/coverage/impactและexternalvalidityได้รับผล. ปัญหานี้ไม่ใช่ productionroutingbehavior.

'''+sensitivity+'\n\n'+tradeoffs+'''

S1 เลือก originalจากrequest0คงที่ต่อtrip;คงsigneddistanceincrementของทุกpairรวมnegative และคำนวณnewduration/3legsใหม่60s/km. ตรวจallroutepairsและpairedhash/stateisolation. Original120runsไม่ได้overwrite. เวลารวม/ETAและeligibilityเปลี่ยนได้แม้detour/freightของpairเดิมไม่เปลี่ยน; success/tradeoffsจึงต้องดูpairedseedและcommonmatchedrequests. Conditionalmetricsเก็บknown/null/negativeและintersectionใน [per-seed](sensitivity-per-seed.csv), [conditional metrics](sensitivity-conditional-metrics.csv), [common matches](sensitivity-common-matches.csv), [S1summary](route-sensitivity.json). ไม่ใช้allocationsเป็นindependentreplicates ไม่บังคับBalancedชนะ;ยังเป็นplaceholdergeography/greedyfixedorder ไม่ใช่roadmodel/realemissions.

ผลเฉลี่ย success เปลี่ยนตั้งแต่ -0.14 ถึง +0.20 percentage points ใน scale/strategy groups; rankingตามmean successยังเรียงแบบเดิมในแต่ละscale (SMALL: FF=Distance>Balanced>Cost; MEDIUM: Balanced>Distance>FF>Cost; LARGE: FF>Distance>Balanced>Cost). นี่คือ descriptive robustness ต่อ perturbationแบบเดียว ไม่ใช่หลักฐานว่าmodelไม่มีผล: LARGE Distance/FFมีpaired-seed intervalsต่ำกว่า0 และcoverage/conditionalimpactsยังเปลี่ยนได้. Bootstrap10000ครั้ง/seed7301/n10datasetsต่อscaleเป็นexploratory ไม่ใช่confirmatory testหรือreal-worldgeneralization.

## 5. Full regression and preservation

'''+checks+'''

[Full regression commands/results](regression-summary.json) และ datedlogsอยู่ในfolderที่อ้างในsummary. Existing172backendtestsรวมbooking/adminconcurrency, actualMySQL/Flyway/security/CSRF. ไม่มีtestdeleted/skipped/retried. Pythonexperimenttests17, originalJava22assertions +196sensitivitypairchecks +4observerfaultcontrols +2JFRlifecyclecontrols. Demo3/bootstrap9, frontendlint/typecheck/build/generatedtypes check. [Development validation history](targeted-validation-history.json) เก็บ2failuresที่แก้ก่อนfullregression: newcontrolvariable compilecollision และการตีความlegacy0-byteJFRเป็นunexpectedparsefailure. หลังแก้sourceแล้วtargetedchecksผ่าน;ไม่มีautomaticretryและไม่มีผลbenchmarkถูกแทนที่. [Preservation audit](preservation-audit.json) เทียบ345protectedapplication/workflow/UML filesและoriginalrawinputs/results/testlogsกับ610d049. Historicalreports/v3/v4/5000probeอยู่ครบ. [Privacy review](privacy-review.json) ตรวจknownprivatecredentialvaluesโดยไม่แสดงค่า; currentexportsไม่มีhomepaths แต่originalarchivesบางไฟล์ยังมีpathsและGit historyไม่ได้purge.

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
    if acceptance:
        report=report.replace('งานตรวจตามขอบเขตที่อนุมัติเสร็จแล้ว ผลไม่ใช่การประกาศ incident fixed หรือ unconditional Phase8 approval.','บันทึก owner acceptance สำหรับ MVP แล้ว โดยยังคง original root cause UNCONFIRMED และไม่จัด underlying incident เป็น FIXED. Independent GitHub review และ final merge approval ยังจำเป็น.')
        report=report.replace('ยังไม่มี remote CI ของ focused branch ที่ยังไม่ push.','owner อนุมัติ publication แล้ว ตรวจ exact pushed commit CI และบันทึกผลใน GitHub PR/ final handoff โดยไม่อนุมานผลจาก local tests.')
        report=report.replace('## 7. Remaining limits and proposed Phase 8 exit decision','## 7. Remaining limits and recorded Phase 8 owner acceptance')
        start=report.index('เสนอให้ owner ตรวจผลและตัดสิน **accept scoped residual risk for MVP**')
        report=report[:start]+status+'\n\n'+outcome+'\n\nการไม่ reproduce ใน finite correlated searches ไม่พิสูจน์ zero-failure probability หรือ root cause. Owner ยอมรับ residual risk เฉพาะ MVP และอนุญาต publication/PR แล้ว ยังต้อง independent GitHub review กับ final merge approval. No automatic merge/Phase 9/10/deployment. [Owner acceptance](OWNER-ACCEPTANCE.md), [review/PR plan](PR-PLAN.md).\n'
    (REPORT/'REPORT.md').write_text(report)
    (REPORT/'PR-PLAN.md').write_text('''# Focused review/PR plan

Branch `fix/phase8-final-verification` → `main`; baseline610d049/PR9. Suggested title: `test: verify Phase 8 complete-search reliability and route sensitivity`.

Review evaluation observer delegates exact requests/handlers/futures and remains outside production JAR; diagnostic timings excluded; originalrawhistory preserved; source/hash boundaries and actualregression evidence; syntheticS1 pair consistency/externalvalidity; currentdocs/NFR20waiver. See REPORT.md and modified-files.txt.

Source/design committed before eachmeasurement; evidence commits remain separate because rawrunmetadata references exact sourcecommits. No squash/rewrite assumed. Owner reviews/authorizes publication and checks exactnewhead CI before merge; agent does not automaticallymerge. After owner merge verify mergedmainchecks separately. No claim currentlocalregression equals unpublishedremoteCI. P8-001/NFR03residualrisk requires explicitownerdecision; PRmerge alone is not incidentclosure.
''')
    if acceptance:
        (REPORT/'PR-PLAN.md').write_text('''# Focused review/PR plan — owner acceptance recorded

Branch `fix/phase8-final-verification` → `main`; merged baseline610d049/PR9; owner-reviewed verification head7cc020c. Owner acceptance authorizes commit/push and a focused PR.

Review [OWNER-ACCEPTANCE.md](OWNER-ACCEPTANCE.md), [REPORT.md](REPORT.md), policy overlay and current NFR matrix. P8-001 ACCEPTED_RESIDUAL_RISK for MVP; root UNCONFIRMED, underlying incident not FIXED. NFR03 latency PASS in controlled local routing only; reliability OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK. External LIVE scalability NOT_VERIFIED, NFR20 WAIVED, humans0. Unsuccessful JFR export preserved; tooling correction verified only by lifecycle controls, diagnostic cohort not rerun.

Preserve source/evidence commits because raw run metadata references exact source SHAs; retain120primary+120S1+330searches and all negative/historical evidence. Verify protected345files and all7cc020c immutable observations by hash. No production/frontend/workflow/UML/schema/security/algorithm changes.

Verify actual push and PR GitHub Actions on the exact new SHA and report URLs/results in PR and final handoff. Frontend workflow has path filters; absence of a frontend run is not a new frontend test PASS. Full local172/60/11/16+4/18 results remain separately dated evidence. Stop for independent GitHub review and final owner merge approval; no automatic merge, Phase9/10 or deployment. After any later owner merge, main checks need separate verification.
''')
    changed=subprocess.check_output(['git','diff','--name-only',summary['merged_baseline']],cwd=ROOT,text=True).splitlines()+subprocess.check_output(['git','ls-files','--others','--exclude-standard'],cwd=ROOT,text=True).splitlines()
    (REPORT/'modified-files.txt').write_text('\n'.join(sorted(set(changed)))+'\n')
    print('Updated current status/decision/NFR/report; owner acceptance recorded, independent GitHub review/final merge approval pending' if acceptance else 'Updated current status, decision/NFR overlays and focused report; causal/owner gate remains open')


if __name__=='__main__':main()
