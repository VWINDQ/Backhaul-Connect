"""Summarize explicitly identified closure cohorts/S1 without changing the primary experiment analysis."""
import csv
import datetime as dt
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import numpy as np
import pandas as pd
ROOT=Path(__file__).resolve().parents[2]
EXP=ROOT/'experiments'
REPORT=ROOT/'tests/reports/phase8-final-verification'
BASELINE='610d0496562c41f07895f02b23e6c12c85a12f94'
COHORTS=['closure-http-a','closure-http-b','closure-http-diagnostic']
SENSITIVITY='sensitivity-trip-fixed-v1'
sys.path.insert(0,str(EXP))
from owner_acceptances import phase8_acceptance


def load(p):return json.loads(p.read_text())
def dump(p,v):p.write_text(json.dumps(v,indent=2,ensure_ascii=False,allow_nan=False)+'\n')
def quantiles(values):
    return {f'p{p}':float(np.quantile(values,p/100,method='linear')) for p in [50,95,99]}


def http_summary():
    acceptance=phase8_acceptance()
    result=[]
    for name in COHORTS:
        folder=EXP/'results'/name
        meta=load(folder/'run.json')
        if meta['status']!='COMPLETE':raise ValueError('Incomplete closure cohort: '+name)
        rows=load(folder/'searches.json')
        for warmup in [True,False]:
            group=[r for r in rows if r['warmup']==warmup]
            d={'run_id':name,'diagnostic':meta['diagnostic'],'warmup':warmup,'n':len(group),
               'expected_candidates_per_search':1000,'evaluated_count_values':sorted({r['evaluated_count'] for r in group}),
               'eligible_count_values':sorted({r['eligible_count'] for r in group}),
               'unavailable_comparisons':sum(r['unavailable_count'] for r in group),
               'partial_responses':sum(bool(r['partial']) for r in group),
               'provider_calls':sum(r['provider_calls'] for r in group),
               'provider_calls_per_search_values':sorted({r['provider_calls'] for r in group}),
               'provider_completed_writes':sum(r['provider_completed_writes'] for r in group),
               'provider_write_errors':sum(r['provider_write_errors'] for r in group),
               'http_errors':sum(r['http_status']!=200 for r in group),
               'latency_ms':quantiles([r['elapsed_ms'] for r in group])}
            if d['n']!=(10 if warmup else 100):raise ValueError('Cohort sample count mismatch')
            result.append(d)
    primary=[r for r in result if not r['diagnostic'] and not r['warmup']]
    diagnostic=load(EXP/'results/closure-http-diagnostic/run.json')
    jfr_path=EXP/'results/closure-http-diagnostic/jfr-summary.json'
    jfr=load(jfr_path) if jfr_path.exists() else None
    observer=diagnostic.get('observer_final') or load(EXP/'results/closure-http-diagnostic/observer-final-supplement.json')['counters']
    if not observer or observer['completed_comparisons']!=110000:
        raise ValueError('Missing/incomplete actual diagnostic observation')
    summary={'cohorts':result,'quantile_method':'numpy linear interpolation; ms; per-cohort not independent road/provider replications',
        'latency_target_ms':10000,'latency_target_status':'PASS' if all(r['latency_ms']['p95']<=10000 for r in primary) else 'FAIL',
        'worst_uninstrumented_measured_p95_ms':max(r['latency_ms']['p95'] for r in primary),
        'complete_search_reliability_status':acceptance['nfr03_reliability_gate'] if acceptance else 'NOT_VERIFIED_PENDING_OWNER_DECISION',
        'causal_status':'UNCONFIRMED','incident_status':acceptance['incident_status'] if acceptance else 'OPEN_PENDING_OWNER_RISK_ACCEPTANCE_OR_FURTHER_INVESTIGATION',
        'underlying_incident_fixed':False,'external_live_routing_scalability':'NOT_VERIFIED',
        'owner_acceptance':acceptance,
        'observer_final':observer,
        'diagnostic_surfaced_parsing_or_route_validation_failures':0 if observer['unavailable']==0 else None,
        'parsing_error_interpretation':'All successful actual compare returns completed production JSON/geometry/metric/dataset validation. Handled internal JFR throws are reported separately, not treated as failed parses. With any unavailable comparison, category requires per-failure review.',
        'jfr_export_status':'RETAINED' if jfr else 'MISSING_DUE_DIAGNOSTIC_SHUTDOWN_FAILURE',
        'jfr_routing_stack_event_count':len(jfr['routing_stack_events']) if jfr else None,
        'jfr_routing_exception_classes':{k:int(v) for k,v in pd.Series([r['exception_class'] for r in jfr['routing_stack_events']],dtype='str').value_counts().items()} if jfr else None,
        'original_partial_retained':{'run':'http-v3','measured_1000_search':70,'eligible':999,'unavailable':1,'partial':True,'provider_attempts':2000},
        'residual_risk':'Non-reproduction in finite local cohorts cannot prove zero failure rate, original cause or external LIVE capacity. Requests are correlated; no independent-binomial confidence guarantee.'}
    dump(REPORT/'nfr03-follow-up.json',summary)
    return summary


def sensitivity_summary():
    folder=EXP/'results'/SENSITIVITY
    meta=load(folder/'run.json')
    rows=[]
    allocations=[]
    changes=[]
    common=[]
    for p in sorted(folder.glob('*/summary.json')):
        s=load(p);old=load(EXP/'results/allocation-v1'/p.parent.name/'summary.json')
        manifest=load(EXP/'data'/s['dataset_id']/'manifest.json')
        old_manifest=manifest['dataset_sha256']
        if s['route_sha256']==old['route_sha256']:raise ValueError('Sensitivity route model unexpectedly unchanged')
        row={k:s[k] for k in ['dataset_id','strategy','matched','requests','route_sha256']}
        row.update(seed=manifest['seed'],scale=manifest['scale'],dataset_sha256=old_manifest,
            original_route_sha256=old['route_sha256'],
            original_matched=old['matched'],matched_difference=s['matched']-old['matched'],
            success_pct=s['matched']/s['requests']*100,original_success_pct=old['matched']/old['requests']*100)
        rows.append(row)
        a=pd.read_csv(p.parent/'allocations.csv');old_a=pd.read_csv(EXP/'results/allocation-v1'/p.parent.name/'allocations.csv')
        for model,frame in [('V1_PAIR_DEPENDENT_ORIGINAL',old_a),('S1_TRIP_FIXED_ORIGINAL',a)]:
            metric={'dataset_id':s['dataset_id'],'scale':manifest['scale'],'seed':manifest['seed'],'strategy':s['strategy'],'model':model,'allocated':len(frame)}
            for col in ['detour_km','freight_thb','modeled_cost_saving_thb','modeled_co2_avoided_kg']:
                metric[col+'_mean']=None if not frame[col].notna().any() else float(frame[col].mean())
                metric[col+'_known']=int(frame[col].notna().sum());metric[col+'_null']=int(frame[col].isna().sum());metric[col+'_negative']=int((frame[col]<0).sum())
            allocations.append(metric)
        joined=old_a.merge(a,on='request_id',suffixes=('_v1','_s1'))
        item={'dataset_id':s['dataset_id'],'strategy':s['strategy'],'common_matched_requests':len(joined)}
        for col in ['detour_km','freight_thb']:
            item[col+'_paired_mean_difference_s1_minus_v1']=None if joined.empty else float((joined[col+'_s1']-joined[col+'_v1']).mean())
        common.append(item)
    df=pd.DataFrame(rows)
    if len(df)!=120 or meta['status']!='COMPLETE':raise ValueError('Sensitivity not complete')
    if (df.groupby('dataset_id').route_sha256.nunique()!=1).any():raise ValueError('Unequal sensitivity route hashes within paired groups')
    df.to_csv(REPORT/'sensitivity-per-seed.csv',index=False)
    pd.DataFrame(allocations).to_csv(REPORT/'sensitivity-conditional-metrics.csv',index=False)
    pd.DataFrame(common).to_csv(REPORT/'sensitivity-common-matches.csv',index=False)
    for (scale,algorithm),g in df.groupby(['scale','strategy']):
        delta=(g.sort_values('seed').success_pct-g.sort_values('seed').original_success_pct).to_numpy()
        rng=np.random.default_rng(7301)
        boot=rng.choice(delta,(10000,len(delta)),replace=True).mean(axis=1)
        changes.append({'scale':scale,'strategy':algorithm,'seed_count':len(g),'original_mean_success_pct':float(g.original_success_pct.mean()),
            's1_mean_success_pct':float(g.success_pct.mean()),'mean_matched_difference':float(g.matched_difference.mean()),
            'min_matched_difference':int(g.matched_difference.min()),'max_matched_difference':int(g.matched_difference.max()),
            'paired_success_difference_pp':float(delta.mean()),'paired_seed_mean_difference_ci95_pp':[float(x) for x in np.quantile(boot,[.025,.975])],
            'ci_method':'10000pairedseed bootstrap; seed7301; n10 within-scale datasets, not requests/allocations'})
    result={'model_id':meta['model_id'],'complete_runs':len(df),'datasets':30,'request_observations':int(df.requests.sum()),
        'simulated_allocations':int(df.matched.sum()),'original_simulated_allocations':int(df.original_matched.sum()),
        'route_baselines':{k:meta[k] for k in ['original_inconsistent_trips','trips_assessed','route_pairs_audited']},'per_scale_strategy':changes,
        'interpretation':'S1 fixes per-trip original distance/duration and retains signed increments; changed new total durations affect time feasibility and allocations. This is synthetic sensitivity, not geographic validation or a replacement for120primary runs. Conditional means retain known/null/negative counts and common-request intersections; not independent allocation-level inference.'}
    dump(REPORT/'route-sensitivity.json',result)
    return result


def preservation():
    tree=subprocess.check_output(['git','ls-tree','-r','-z',BASELINE],cwd=ROOT).decode().rstrip('\0').split('\0')
    blobs={entry.split('\t',1)[1]:entry.split('\t',1)[0].split()[2] for entry in tree}
    paths=list(blobs)
    protected=[p for p in paths if p.startswith(('backend/','frontend/','.github/workflows/','docs/uml/'))]
    evidence=[p for p in paths if p.startswith(('experiments/results/','experiments/data/')) or (p.startswith('tests/reports/phase8/regression-') and '/regression-' in p and p.count('/')>3) or p in ['experiments/config/experiment-config.json','experiments/config/seeds.json','experiments/java/Evaluation.java','experiments/java/BenchmarkSeed.java','experiments/scripts/generate.py','experiments/scripts/http_evaluation.py']]
    selected=protected+evidence
    actual=subprocess.check_output(['git','hash-object','--stdin-paths'],cwd=ROOT,text=True,input='\n'.join(selected)+'\n').splitlines()
    if len(actual)!=len(selected):raise ValueError('Incomplete evidence hash inventory')
    changed=[p for p,h in zip(selected,actual) if h!=blobs[p]]
    result={'baseline':BASELINE,'protected_application_workflow_uml_files':len(protected),'immutable_evidence_files':len(evidence),'changed_paths':changed,'status':'PASS' if not changed else 'FAIL'}
    dump(REPORT/'preservation-audit.json',result)
    if changed:raise ValueError('Protected source or immutable evidence changed')
    return result


def main():
    REPORT.mkdir(parents=True,exist_ok=True)
    http=http_summary();sensitivity=sensitivity_summary();audit=preservation()
    acceptance=phase8_acceptance()
    dump(REPORT/'verification-summary.json',{'status':'OWNER_ACCEPTED_MVP_PENDING_INDEPENDENT_GITHUB_REVIEW' if acceptance else 'CONDITIONALLY_ACCEPTED_PENDING_P8_001_OWNER_DECISION','generated_utc':dt.datetime.now(dt.timezone.utc).isoformat(),
        'merged_baseline':BASELINE,'main_backend_ci':{'run_id':47551045034,'head_sha':BASELINE,'conclusion':'success'},
        'owner_review':'OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK' if acceptance else 'CONDITIONAL_ACCEPTANCE_PENDING_P8_001_NFR03','owner_acceptance':acceptance,'nfr03':http,'route_sensitivity':sensitivity,
        'preservation':audit,'nfr20':{'status':'WAIVED','scope':'MVP','actual_human_participants':0,'usability_validated':False},
        'regression':load(REPORT/'regression-summary.json') if (REPORT/'regression-summary.json').exists() else {'status':'PENDING'},
        'phase8_exit_recommendation':'Owner accepted scoped MVP residual risk; stop for independent GitHub review and final merge approval. Root cause UNCONFIRMED, not FIXED; no Phase9/10/deploy.' if acceptance else 'Owner decision required on unconfirmed P8-001 residual risk; no automatic closure/merge/Phase9/10/deploy.'})


if __name__=='__main__':main()
