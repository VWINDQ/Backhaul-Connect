"""Reproduce seed-level analyses/plots from immutable observations, preserving missingness."""
import hashlib
import itertools
import json
from pathlib import Path
import warnings
import numpy as np
import pandas as pd
from scipy import stats
ROOT=Path(__file__).resolve().parents[2];EXP=ROOT/'experiments';OUT=EXP/'analysis';CHARTS=EXP/'charts'
import sys
sys.path.insert(0,str(EXP))
from mvp_waivers import nfr20_waiver
from owner_acceptances import phase8_acceptance
ALG=['FIRST_FEASIBLE','DISTANCE','COST','BALANCED'];SCALES=['SMALL','MEDIUM','LARGE']
COLORS=['#0072B2','#E69F00','#009E73','#CC79A7']
METRICS=['detour_km','freight_thb','weight_share_pct','volume_share_pct','weight_utilization_pct','volume_utilization_pct','modeled_cost_saving_thb','modeled_co2_avoided_kg']

def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def dump(p,x):p.write_text(json.dumps(x,indent=2,allow_nan=False)+'\n')
def ci(values,seed=802024):
    v=np.asarray(values,dtype=float);v=v[np.isfinite(v)]
    if not len(v):return [None,None]
    rng=np.random.default_rng(seed);sample=rng.choice(v,(10000,len(v)),replace=True).mean(axis=1)
    return [float(x) for x in np.quantile(sample,[.025,.975])]
def describe(v,independent=True):
    v=np.asarray(v,dtype=float);v=v[np.isfinite(v)]
    return {'n':len(v),'mean':float(v.mean()) if len(v) else None,'median':float(np.median(v)) if len(v) else None,'sd':float(v.std(ddof=1)) if len(v)>1 else None,'min':float(v.min()) if len(v) else None,'max':float(v.max()) if len(v) else None,'iqr':float(np.quantile(v,.75)-np.quantile(v,.25)) if len(v) else None,'p50':float(np.quantile(v,.5)) if len(v) else None,'p95':float(np.quantile(v,.95)) if len(v) else None,'seed_mean_ci95':ci(v) if independent else None}

def export():
    OUT.mkdir(exist_ok=True);summaries=[];allocations=[];requests=[];rejected=[]
    base=EXP/'results/allocation-v1';meta=json.loads((base/'run.json').read_text())
    for path in sorted(base.glob('*/summary.json')):
        s=json.loads(path.read_text());m=json.loads((EXP/'data'/s['dataset_id']/'manifest.json').read_text());s.update(sum_timed_search_and_transition_ns=s['total_ns'],scale=m['scale'],seed=m['seed'],source_commit=meta['source_commit'],dataset_sha256=m['dataset_sha256'],success_rate_pct=100*s['matched']/s['requests']);summaries.append(s)
        for file,container in [('allocations.csv',allocations),('requests.csv',requests),('rejections.csv',rejected)]:
            df=pd.read_csv(path.parent/file);df['scale']=m['scale'];df['seed']=m['seed'];df['strategy']=s['strategy'];df['dataset_sha256']=m['dataset_sha256'];df['source_commit']=meta['source_commit'];container.append(df)
    pd.DataFrame(summaries).to_csv(OUT/'runs.csv',index=False)
    for file,dfs in [('allocations',allocations),('requests',requests),('rejections',rejected)]:pd.concat(dfs,ignore_index=True).to_csv(OUT/f'{file}.csv',index=False)
    timing=pd.concat([pd.read_csv(p) for p in sorted((EXP/'results/computation-v1').glob('fork-*.csv'))],ignore_index=True);timing['source_commit']=json.loads((EXP/'results/computation-v1/run.json').read_text())['source_commit'];timing.to_csv(OUT/'computation.csv',index=False)
    files=list((EXP/'results').rglob('*'))+list((EXP/'data').rglob('*'))
    dump(OUT/'raw-manifest.json',{'files':[{'path':str(p.relative_to(ROOT)),'sha256':sha(p),'bytes':p.stat().st_size} for p in sorted(files) if p.is_file()],'scope':'immutable observations and realized input manifests, includes failed HTTP runs; no private credentials'})

def analysis():
    runs=pd.read_csv(OUT/'runs.csv');alloc=pd.read_csv(OUT/'allocations.csv');desc=[];tests=[];common=[];effects=[]
    perseed=alloc.groupby(['scale','seed','strategy'])[METRICS].mean().reset_index()
    for scale in SCALES:
        d=runs[runs.scale==scale]
        for alg in ALG:
            x=d[d.strategy==alg];a=alloc[(alloc.scale==scale)&(alloc.strategy==alg)]
            for metric in ['success_rate_pct','total_ns']:
                desc.append({'scale':scale,'strategy':alg,'metric':metric,'unit':'percent' if metric=='success_rate_pct' else 'ns',**describe(x[metric])})
            for metric in METRICS:
                seedmeans=perseed[(perseed.scale==scale)&(perseed.strategy==alg)][metric]
                desc.append({'scale':scale,'strategy':alg,'metric':metric,'replication':'seed-level conditional mean; n10; not individual allocations',**describe(seedmeans),'allocated_observations':len(a),'known_observations':int(a[metric].notna().sum()),'total_over_known_allocations':float(a[metric].sum()) if a[metric].notna().any() else None})
        for metric in ['success_rate_pct',*METRICS[:6]]:
            source=d if metric=='success_rate_pct' else perseed[perseed.scale==scale]
            table=source.pivot(index='seed',columns='strategy',values=metric).reindex(columns=ALG).dropna()
            row={'scale':scale,'metric':metric,'complete_seed_blocks':len(table),'method':'Friedman paired4','inference_limit':'n10/k4;chi-square asymptotic p-values exploratory;tie/small-sample limitations;Holm within6posthocpairs only,not across all outcomes'}
            if len(table)<3 or all(np.array_equal(table[a].to_numpy(),table[ALG[0]].to_numpy()) for a in ALG):row.update(p_value=None,statistic=None,note='Insufficient blocks or all tied; not applicable')
            else:
                with warnings.catch_warnings(record=True) as ws:
                    result=stats.friedmanchisquare(*[table[a] for a in ALG])
                row.update(p_value=float(result.pvalue),statistic=float(result.statistic),warnings=[str(w.message) for w in ws])
                if result.pvalue<.05:
                    pairresults=[]
                    for a,b in itertools.combinations(ALG,2):
                        diff=(table[a]-table[b]).to_numpy();nonzero=diff[diff!=0]
                        if not len(nonzero):pairresults.append({'a':a,'b':b,'p_raw':None,'note':'all zero paired differences'});continue
                        with warnings.catch_warnings(record=True) as ws:wr=stats.wilcoxon(diff,zero_method='wilcox',method='auto')
                        ranks=stats.rankdata(abs(nonzero));effect=(ranks[nonzero>0].sum()-ranks[nonzero<0].sum())/ranks.sum()
                        pairresults.append({'a':a,'b':b,'p_raw':float(wr.pvalue),'median_difference':float(np.median(diff)),'mean_difference_ci95':ci(diff),'rank_biserial':float(effect),'warnings':[str(w.message) for w in ws]})
                    valid=sorted([p for p in pairresults if p['p_raw'] is not None],key=lambda p:p['p_raw']);last=0
                    for i,p in enumerate(valid):last=max(last,min(1,p['p_raw']*(len(valid)-i)));p['p_holm']=last
                    row['posthoc']=pairresults
            tests.append(row)
        # Pairwise matched-request intersections within each identical realized dataset.
        for seed in sorted(d.seed.unique()):
            sd=alloc[(alloc.scale==scale)&(alloc.seed==seed)]
            for a,b in itertools.combinations(ALG,2):
                ab=sd[sd.strategy==a].merge(sd[sd.strategy==b],on='request_id',suffixes=('_a','_b'))
                r={'scale':scale,'seed':int(seed),'a':a,'b':b,'common_matched_requests':len(ab),'matched_a':int((sd.strategy==a).sum()),'matched_b':int((sd.strategy==b).sum())}
                for metric in ['detour_km','freight_thb']:
                    r[metric+'_a_mean']=float(ab[metric+'_a'].mean()) if len(ab) else None;r[metric+'_b_mean']=float(ab[metric+'_b'].mean()) if len(ab) else None;r[metric+'_paired_mean_difference']=float((ab[metric+'_a']-ab[metric+'_b']).mean()) if len(ab) else None
                common.append(r)
    pooled=[]
    for (scale,algorithm),group in alloc.groupby(['scale','strategy']):
        for metric in [*METRICS,'original_km','new_km']:
            pooled.append({'scale':scale,'strategy':algorithm,'metric':metric,'replication':'nested allocations, descriptive distribution only; CI not calculated',**describe(group[metric],False),'total_known':float(group[metric].sum()) if group[metric].notna().any() else None,'missing':int(group[metric].isna().sum())})
    dump(OUT/'conditional-allocation-distributions.json',pooled)
    agg=alloc.groupby(['scale','seed','strategy'])[[*METRICS,'original_km','new_km']].sum(min_count=1).reset_index();agg.to_csv(OUT/'per-seed-totals.csv',index=False)
    dump(OUT/'descriptive-statistics.json',desc);dump(OUT/'paired-tests.json',tests);pd.DataFrame(common).to_csv(OUT/'common-matched-intersections.csv',index=False)
    # Explicit nested timings, not independent dataset replicates.
    timing=pd.read_csv(OUT/'computation.csv');t=timing[~timing.warmup]
    time_summary=t.groupby(['entering','strategy','fork']).elapsed_ns.agg(n='size',p50=lambda x:x.quantile(.5),p95=lambda x:x.quantile(.95),p99=lambda x:x.quantile(.99),maximum='max',total_timed_ns='sum').reset_index();time_summary['active_computations_per_second']=time_summary.n*1e9/time_summary.total_timed_ns;time_summary.to_csv(OUT/'computation-summary.csv',index=False)
    paths=sorted([*(EXP/'results').glob('http-*/run.json'),*(EXP/'results').glob('fixture-*/run.json')]);httpframes=[];searchframes=[]
    for path in paths:
        if (path.parent/'http.csv').exists():
            df=pd.read_csv(path.parent/'http.csv');df['experiment_id']=path.parent.name;metadata=json.loads(path.read_text());df['run_status_original']=metadata['status'];df['run_status']='ABORTED' if (path.parent/'ABORTED.json').exists() else metadata['status'];df['source_commit']=metadata['source_commit'];df['route_provenance']=metadata['route_provenance'];httpframes.append(df)
        if (path.parent/'searches.csv').exists():
            df=pd.read_csv(path.parent/'searches.csv');df['experiment_id']=path.parent.name;searchframes.append(df)
    if httpframes:
        allhttp=pd.concat(httpframes,ignore_index=True);allhttp.to_csv(OUT/'http-all-history.csv',index=False)
        full=allhttp[(allhttp.run_status=='COMPLETE')|(allhttp.experiment_id=='http-v3')];full=full[~full.scenario.str.contains('warmup')]
        if len(full):
            summary=full.groupby(['experiment_id','scenario','level','endpoint','method']).agg(n=('status','size'),p50_ms=('elapsed_ms',lambda x:x.quantile(.5)),p95_ms=('elapsed_ms',lambda x:x.quantile(.95)),p99_ms=('elapsed_ms',lambda x:x.quantile(.99)),max_ms=('elapsed_ms','max'),unexpected_statuses=('status',lambda x:sum((x<200)|(x>=400))),response_bytes_median=('response_bytes','median')).reset_index();summary.to_csv(OUT/'http-summary.csv',index=False)
    if searchframes:pd.concat(searchframes,ignore_index=True).to_csv(OUT/'search-completeness.csv',index=False)


def nfr():
    rows=[]
    def add(id,status,evidence,limits):
        targets={'NFR-01':'General REST API p95 <=1 second','NFR-02':'Matching computation p95 <=2 seconds for500trips with route metrics ready','NFR-03':'Full matching results p95 <=10 seconds on defined test set when routing responds normally','NFR-04':'20concurrentusers without data errors or load-related failures','NFR-05':'Test1000persistedtrips and2000persistedrequests','NFR-20':'>=80%testers complete defined core tasks (participant-level frozen role tasks)','NFR-25':'>=80%linecoverage fordomainandmatchinglogic'}
        methods={'NFR-01':'RealHTTP perendpoint10warmup+100measured plus separate normal-load endpoints/statuses','NFR-02':'ActualJava policy/strategies/ranking,3JVMforks x30measured at500entering;8warmups excluded;FFprefix explicit','NFR-03':'RealSpring/MySQL/session completecandidate search; controlledlocalHTTP1ms/concurrency4/0retries; v3/v4cohorts retained separately','NFR-04':'Independent sessions/readinessbarriers; mixedjourneys1/5/10/20clients and supplemental fullsearch36operations,peak20;per-levelintegrity','NFR-05':'ActualMySQL initialcounts/config/storage/EXPLAIN + realowned/adminpagination/filter and booking/tracking/impactworkflows','NFR-20':'Actualconsentinghumanstudy required;Thai protocol/importer prepared,ownerconfirmedunavailable','NFR-25':'Completebackendcleanverify/JaCoCo XML;domainandmatching independentlycomputed;allpreservedregressions'}
        paths={'NFR-01':['experiments/analysis/http-summary.csv','experiments/results/http-v4/http.csv'],'NFR-02':['experiments/analysis/computation-summary.csv','experiments/results/computation-v1'],'NFR-03':['experiments/results/http-v3/searches.csv','experiments/results/http-v4/searches.csv','experiments/results/STUDY-INDEX.json','tests/reports/phase8/BUG-REGISTER.md'],'NFR-04':['experiments/results/http-v4/load-levels.csv','experiments/results/http-v4/integrity.csv','experiments/results/http-search-load-v1/search-load-levels.csv','experiments/results/http-search-load-v1/integrity.csv','tests/reports/phase8/persisted-cohort-audit.json'],'NFR-05':['experiments/results/http-v4/database-before.tsv','experiments/results/http-v4/seed-manifest.json','experiments/results/http-v4/explain.tsv','experiments/results/fixture-v1/pagination-integrity.json'],'NFR-20':['experiments/usability/PROTOCOL-TH.md','docs/24-USABILITY-EVALUATION.md'],'NFR-25':['tests/reports/phase8/regression-summary.json']}
        followup='Owner independent review;localdeclaredscope only,no productioncapacity extrapolation'
        if id=='NFR-03':followup='Original latency target observed PASS;P8-001partialresponse causal/provider-condition evidence unresolved;no zero-failure/externalLIVEclaim or businessrulechange'
        elif id=='NFR-20':
            methods[id]='Owner-approved MVP waiver; no human usability measurement or substitute success claim' if status=='WAIVED' else methods[id]
            paths[id]=['experiments/config/mvp-waivers.json','experiments/design/MVP-WAIVER.md','docs/24-USABILITY-EVALUATION.md']
            followup='No mandatory human study for this MVP; retain original target and optional study kit; waiver is not PASS' if status=='WAIVED' else 'Actual human evidence required absent an approved waiver'
        rows.append({'id':id,'approved_target':targets[id],'status':status,'method':methods[id],'environment_evidence':'tests/reports/phase8/ENVIRONMENT-RUNTIME.json and per-run source/environment metadata','dataset':'30syntheticprimarydatasets foralgorithm;separateactual1000/2000MySQL forHTTP;humanN0','evidence':evidence,'evidence_paths':paths[id],'limitations':limits,'follow_up':followup})
    hs=OUT/'http-summary.csv'
    if hs.exists():
        http=pd.read_csv(hs);rest=http[http.scenario.isin(['rest','write'])]
        normal_general=http[(http.scenario=='normal-load')&~http.endpoint.str.contains('/matches')]
        assessed=pd.concat([rest,normal_general]);ok=len(rest)>0 and (rest.n>=100).all() and (assessed.p95_ms<=1000).all() and (assessed.unexpected_statuses==0).all()
        add('NFR-01','PASS' if ok else 'FAIL',{'per_endpoint_rows':len(rest),'worst_p95_ms':float(assessed.p95_ms.max()) if len(assessed) else None,'normal_load_endpoint_groups_with_n_below100':int((normal_general.n<100).sum()),'threshold_ms':1000},'Declared primary general REST and profile PATCH100 observations each; normal-load lifecycle writes have lower per-endpoint N, reported separately. Local shared hardware only.')
        matching=http[http.scenario.str.fullmatch(r'matching-\d+-measured')]
        enough=all((matching[matching.scenario==f'matching-{count}-measured'].n>=100).any() for count in [20,100,500,1000])
        latency_ok=enough and (matching.p95_ms<=10000).all() and (matching.unexpected_statuses==0).all()
        search_path=OUT/'search-completeness.csv';unavailable=0
        if search_path.exists():
            search=pd.read_csv(search_path);search=search[search.experiment_id.isin(['http-v3','http-v4'])]
            unavailable=int(pd.to_numeric(search.routing_unavailable_count,errors='coerce').fillna(0).sum())
        status='FAIL' if not latency_ok else 'NOT_VERIFIED' if unavailable else 'PASS'
        add('NFR-03',status,{'scenario_rows':len(matching),'measured_cohorts':matching[['experiment_id','scenario','n','p95_ms']].to_dict(orient='records'),'latency_target_status':'PASS' if latency_ok else 'FAIL','routing_unavailable_comparisons_in_v3_v4':unavailable,'worst_p95_ms':float(matching.p95_ms.max()) if len(matching) else None,'threshold_ms':10000},'Controlled1ms loopback provider, concurrency4/retries0; complete20/100/500/1000 searches. Observed v3 partial999/1000 remains unresolved P8-001; latency target reported separately, completion/reliability gate NOT_VERIFIED until causal review. Completed v3 scenarios and v4 remaining work have separate run provenance. External LIVE NOT_VERIFIED; no production-capacity claim.')
    else:
        add('NFR-01','NOT_VERIFIED',{},'No complete HTTP run');add('NFR-03','NOT_VERIFIED',{},'No complete HTTP run; failures preserved')
    timing=pd.read_csv(OUT/'computation-summary.csv');five=timing[timing.entering==500];ok=len(five)==12 and (five.p95<=2e9).all() and (five.n>=30).all()
    add('NFR-02','PASS' if ok else 'FAIL',{'fork_strategy_groups':len(five),'worst_p95_ms':float(five.p95.max()/1e6),'threshold_ms':2000,'entering_candidates':500},'3separate JVM forks;FF short-circuit explicit;precomputed synthetic metrics, no HTTP/DB. Warmups not replications; GC count recorded, GC-time not captured in primary harness.')
    complete=[]
    for path in (EXP/'results').glob('http-*/run.json'):
        if json.loads(path.read_text())['status']=='COMPLETE':complete.append(path.parent)
    if complete:
        p=EXP/'results/http-v4';level=pd.read_csv(p/'load-levels.csv');integ=pd.read_csv(p/'integrity.csv');h=pd.read_csv(p/'http.csv');normal=h[h.scenario=='normal-load'];ok=20 in level.level.values and (integ.violations==0).all() and normal.status.between(200,299).all()
        extra=EXP/'results/http-search-load-v1';extra_evidence={}
        if (extra/'run.json').exists() and json.loads((extra/'run.json').read_text())['status']=='COMPLETE':
            eh=pd.read_csv(extra/'http.csv');ei=pd.read_csv(extra/'integrity.csv');es=pd.read_csv(extra/'searches.csv');extra_ok=eh.status.between(200,299).all() and (ei.violations==0).all() and not es.partial.any() and (es.eligible_count==20).all();ok=ok and extra_ok;extra_evidence={'actual_full_searches':len(es),'independent_sessions_max':int(es.level.max()),'integrity_checks':len(ei),'partial_searches':int(es.partial.sum()),'http_failures':int((~eh.status.between(200,299)).sum())}
        else:ok=False
        add('NFR-04','PASS' if ok else 'FAIL',{'supplemental_full_search_workload':extra_evidence,'max_simultaneous_clients':int(level.level.max()),'normal_http_operations':len(normal),'normal_failures':int((~normal.status.between(200,299)).sum()),'invariant_checks':len(integ),'violations':int(integ.violations.sum())},'20independent clients with40role accounts/sessions; bounded arrival/think time, independent resources; no claim for arbitrary production load; intentional409/503 separate.')
        seed=json.loads((p/'seed-manifest.json').read_text());ok=seed['trips']==1000 and seed['requests']==2000
        add('NFR-05','PASS' if ok else 'FAIL',seed,'Actual fresh MySQL counts plus pagination/matching/booking/tracking/impact/admin/EXPLAIN/storage. Initial allOPEN, status mix created through real lifecycle; local DB only.')
    else:add('NFR-04','NOT_VERIFIED',{},'No complete20client run');add('NFR-05','NOT_VERIFIED',{},'Persisted seed available but complete workflow verification missing')
    waiver=nfr20_waiver()
    add('NFR-20','WAIVED' if waiver else 'NOT_VERIFIED',{'actual_participants':0,'usability_validated':False,'owner_approval':waiver} if waiver else {'actual_participants':0},'Owner explicitly waived NFR-20 for MVP only on2026-12-05. Original target/history retained; no human evidence, task success rate, questionnaire score or usability PASS. Other NFRs/P8-001/review remain unchanged.' if waiver else 'No actual human participant evidence.')
    regression=ROOT/'tests/reports/phase8/regression-summary.json'
    if regression.exists():
        r=json.loads(regression.read_text());coverage=r.get('coverage',{});ok=r.get('status')=='PASS' and all(coverage.get(k,0)>=80 for k in ['domain','matching'])
        add('NFR-25','PASS' if ok else 'NOT_VERIFIED',r,'Full baseline tests unchanged; experiment harness excluded from production coverage.')
    else:add('NFR-25','NOT_VERIFIED',{},'Final clean regression/coverage pending; historical coverage not current Phase8 evidence')
    closure=ROOT/'tests/reports/phase8-final-verification/nfr03-follow-up.json'
    if closure.exists():
        followup=json.loads(closure.read_text())
        item=next(r for r in rows if r['id']=='NFR-03')
        item['evidence']['independent_review_follow_up']=followup
        item['evidence_paths'].append('tests/reports/phase8-final-verification/REPORT.md')
        acceptance=phase8_acceptance()
        failed=followup['latency_target_status']=='FAIL' or item['evidence'].get('latency_target_status')=='FAIL'
        item['status']='FAIL' if failed else acceptance['nfr03_reliability_gate'] if acceptance else 'NOT_VERIFIED'
        item['latency_target_status']=followup['latency_target_status']
        item['reliability_gate']=acceptance['nfr03_reliability_gate'] if acceptance else 'NOT_VERIFIED_PENDING_OWNER_DECISION'
        item['external_live_routing_scalability']='NOT_VERIFIED'
        item['follow_up']='Owner explicitly accepted scoped MVP residual risk; P8-001 ACCEPTED_RESIDUAL_RISK, root UNCONFIRMED, not FIXED. Independent GitHub review/final merge approval remain.' if acceptance else 'MergedPR9/main610d049 conditionally accepted; follow-up finite cohorts do not self-close P8-001. Owner residual-risk decision required; cause UNCONFIRMED.'
        if acceptance:
            item['owner_acceptance']=acceptance
            item['limitations']='Local controlled routing latency target PASS; owner-accepted reliability residual risk for MVP only. Original v3 negative observation retained; root cause UNCONFIRMED, underlying incident not FIXED. External LIVE routing scalability NOT_VERIFIED. JFR shutdown export unsuccessful; tooling correction verified in lifecycle controls, diagnostic cohort not rerun. Independent GitHub review/final merge approval required.'
    rows.sort(key=lambda x:int(x['id'].split('-')[1]));dump(OUT/'nfr-evaluation.json',rows)
    (ROOT/'tests/reports/phase8/nfr-evaluation.json').write_text((OUT/'nfr-evaluation.json').read_text())
    return rows


def charts():
    import os, textwrap
    (EXP/'.work/matplotlib').mkdir(parents=True,exist_ok=True);(EXP/'.work/cache').mkdir(parents=True,exist_ok=True)
    os.environ.setdefault('MPLCONFIGDIR',str(EXP/'.work/matplotlib'));os.environ.setdefault('XDG_CACHE_HOME',str(EXP/'.work/cache'))
    import matplotlib;matplotlib.use('Agg')
    import matplotlib.pyplot as plt
    CHARTS.mkdir(exist_ok=True);plt.rcParams['svg.hashsalt']='backhaul-phase8-v1';plt.rcParams.update({'font.size':10,'figure.figsize':(9,5),'axes.spines.top':False,'axes.spines.right':False})
    runs=pd.read_csv(OUT/'runs.csv');alloc=pd.read_csv(OUT/'allocations.csv');timing=pd.read_csv(OUT/'computation.csv');timing=timing[~timing.warmup]
    def save(fig,name,source):
        fig.text(.01,.015,textwrap.fill(source,125),fontsize=7,va='bottom');fig.tight_layout(rect=[0,.10,1,1]);fig.savefig(CHARTS/f'{name}.png',dpi=300);fig.savefig(CHARTS/f'{name}.svg',metadata={'Date':None});plt.close(fig)
    def notice(number,title,message):
        fig,ax=plt.subplots();ax.axis('off');ax.text(.5,.65,title,ha='center',fontsize=14);ax.text(.5,.42,message,ha='center',va='center',wrap=True,fontsize=11);save(fig,number,'Evidence gap; no fabricated observations')
    fig,axes=plt.subplots(1,3,figsize=(12,4),sharey=True)
    for ax,scale in zip(axes,SCALES):
        for j,a in enumerate(ALG):
            x=runs[(runs.scale==scale)&(runs.strategy==a)].success_rate_pct;bounds=ci(x);mean=x.mean();ax.bar(j,mean,color=COLORS[j]);ax.errorbar(j,mean,yerr=[[mean-bounds[0]],[bounds[1]-mean]],color='black',capsize=4)
        ax.set_title(f'{scale}: n=10 paired seeds');ax.set_ylim(0,100);ax.axhline(50 if scale=='LARGE' else 40,color='gray',ls='--',lw=.8,label='Trip-count ceiling');ax.legend(fontsize=6,loc='upper right');ax.set_xticks(range(4),['FF','Distance','Cost','Balanced'],rotation=25);ax.set_ylabel('Allocated / all requests (%)')
    save(fig,'01-matching-success','Mode A;95% seed-bootstrap mean CI;30datasets/120complete runs;synthetic metrics')
    fig,ax=plt.subplots()
    for a,c in zip(ALG,COLORS):
        d=timing[timing.strategy==a];g=d.groupby('entering').elapsed_ns;ax.plot(g.median().index,g.median()/1e6,'o-',color=c,label=a+' median');ax.plot(g.quantile(.95).index,g.quantile(.95)/1e6,'--',color=c,label=a+' p95')
    ax.set(xlabel='Actual entering candidates',ylabel='Computation ms (log scale)',yscale='log',title='Ready-route production Java;90 recorded samples/point');ax.legend(fontsize=7,ncol=2);save(fig,'02-computation-scaling','Mode B;3forks x30nested timing samples;8warmups excluded;FF can short-circuit')
    fig,ax=plt.subplots();data=[alloc[alloc.strategy==a].detour_km for a in ALG];ax.boxplot(data,tick_labels=['FF','Distance','Cost','Balanced'],showfliers=True,flierprops={'markersize':2,'alpha':.3});ax.set(ylabel='Detour km per allocation',title='Conditional allocation distribution; different matched sets');save(fig,'03-detour-distribution','Mode A pooled descriptive allocations;not independent seed replicates;see common-intersections CSV')
    fig,axes=plt.subplots(1,2,figsize=(11,4))
    for j,a in enumerate(ALG):
        d=alloc[alloc.strategy==a];axes[0].bar(j,d.freight_thb.mean(),color=COLORS[j]);axes[1].bar(j,len(d),color=COLORS[j]);axes[0].text(j,d.freight_thb.mean(),f'N={len(d)}',ha='center',va='bottom',fontsize=8)
    for ax in axes:ax.set_xticks(range(4),['FF','Distance','Cost','Balanced'],rotation=20)
    axes[0].set(ylabel='THB per matched request',title='Conditional freight');axes[1].set(ylabel='Allocated requests',title='Coverage; unmatched cost is missing');save(fig,'04-cost-and-coverage','120complete runs;common-request fair comparisons exported separately;no zero cost assigned to unmatched')
    fig,axes=plt.subplots(1,2,figsize=(11,4))
    for ax,metrics,title in [(axes[0],['weight_share_pct','volume_share_pct'],'Reserved share'),(axes[1],['weight_utilization_pct','volume_utilization_pct'],'Full utilization with known original load')]:
        for j,m in enumerate(metrics):
            vals=[alloc[alloc.strategy==a][m].mean() for a in ALG];ax.bar(np.arange(4)+(j-.5)*.35,vals,.35,label=m.split('_')[0]);
            for i,a in enumerate(ALG):ax.text(i+(j-.5)*.35,vals[i],str(int(alloc[alloc.strategy==a][m].notna().sum())),fontsize=6,ha='center')
        ax.set_xticks(range(4),['FF','Distance','Cost','Balanced'],rotation=20);ax.set(ylabel='Percent',title=title);ax.legend(fontsize=8)
    save(fig,'05-capacity-coverage','Annotations=known sample N;unknown original load remains null;shares and utilization use distinct denominators')
    fig,ax=plt.subplots()
    for a,c in zip(ALG,COLORS):
        d=alloc[alloc.strategy==a].groupby(['scale','seed'])[['detour_km','freight_thb']].mean();ax.scatter(d.detour_km,d.freight_thb,color=c,label=a,alpha=.7)
    ax.set(xlabel='Mean detour km / matched request',ylabel='Mean THB / matched request',title='Trade-off: one point per dataset/strategy (n30 each)');ax.legend();save(fig,'06-tradeoffs','Conditional means have different coverage;see01/04/common-matched-intersections;no causal superiority claim')
    for number,metric,title,unit in [('07-modeled-savings','modeled_cost_saving_thb','Hypothetical modeled savings (not observed benefit)','THB'),('08-modeled-co2','modeled_co2_avoided_kg','Hypothetical modeled CO2 (not measured emissions)','kg CO2')]:
        fig,ax=plt.subplots()
        for j,a in enumerate(ALG):
            d=alloc[alloc.strategy==a][metric];ax.bar(j,d.mean(),color=COLORS[j]);ax.text(j,d.mean(),f'known={d.notna().sum()}\nmissing={d.isna().sum()}',ha='center',va='bottom',fontsize=7)
        ax.axhline(0,color='black',lw=.8);ax.set_xticks(range(4),['FF','Distance','Cost','Balanced']);ax.set(ylabel=f'{unit} per covered allocation',title=title);save(fig,number,'Production calculator;explicit hypothetical factors/cost reference;negatives/null retained;not real delivery/CO2 evidence')
    h=OUT/'http-summary.csv'
    if h.exists():
        http=pd.read_csv(h);d=http[http.scenario.isin(['rest','write'])];fig,ax=plt.subplots(figsize=(12,6));labels=d.method+' '+d.endpoint;ax.barh(labels,d.p95_ms,color=COLORS[0]);[ax.text(v+8,i,f'{v:.2f}ms',va='center',fontsize=7) for i,v in enumerate(d.p95_ms)];ax.axvline(1000,color='red',ls='--',label='NFR01 p95<=1000ms');ax.set(xlabel='Client wall latency ms',title='Per-endpoint REST p95;100 observations each');ax.legend();save(fig,'09-api-latency','Mode C;isolated realMySQL/session;warmups excluded;login/BCrypt separate;see raw statuses')
        normal=http[http.scenario=='normal-load'];fig,ax=plt.subplots()
        for level in sorted(normal.level.unique()):
            raw=[]
            for path in (EXP/'results').glob('http-*/http.csv'):
                if json.loads((path.parent/'run.json').read_text())['status']=='COMPLETE':raw.append(pd.read_csv(path))
            d=pd.concat(raw);d=d[(d.scenario=='normal-load')&(d.level==level)];ax.scatter(level,d.elapsed_ms.quantile(.95),color=COLORS[0]);ax.annotate(f'N={len(d)}',(level,d.elapsed_ms.quantile(.95)),fontsize=8)
        ax.set(xlabel='Independent simultaneous clients',ylabel='Normal workload pooled p95 ms',title='Concurrency latency;mix/counts differ, see per-endpoint CSV');ax.set_xticks([1,5,10,20]);ax2=ax.twinx()
        for path in (EXP/'results').glob('http-*/load-levels.csv'):
            d=pd.read_csv(path);raw=pd.read_csv(path.parent/'http.csv');d['ops']=[sum((raw.scenario=='normal-load')&(raw.level==v)) for v in d.level];ax2.plot(d.level,d.ops/d.elapsed_seconds,'s--',color=COLORS[1]);ax2.set_ylabel('HTTP operations/s including pacing')
        save(fig,'10-concurrency','Mode C controlledloopback;40roleaccounts at20clients;counts/pacing are part of workload;not arbitrarycapacity')
        d=http[http.scenario.str.fullmatch(r'matching-\d+-measured')].copy();d['candidate_count']=d.scenario.str.extract(r'matching-(\d+)')[0].astype(int);d=d.sort_values(['candidate_count','experiment_id']);fig,ax=plt.subplots();labels=d.experiment_id+'\n'+d.scenario.str.extract(r'matching-(\d+)')[0]+' candidates\nN='+d.n.astype(str);ax.bar(labels,d.p95_ms,color=COLORS[2]);ax.axhline(10000,color='red',ls='--');ax.tick_params(axis='x',rotation=20);ax.set(ylabel='Complete client HTTP p95 ms',title='Full-search HTTP latency (controlled local provider)');save(fig,'11-full-search-evidence','v3:100 searches at20/100/500 candidates;70 at1000(one partial). v4:100 at1000. Local1ms provider. Component spans/externalLIVEunverified.')
    else:
        for n,t in [('09-api-latency','REST latency'),('10-concurrency','Concurrent clients'),('11-full-search-evidence','Full search')]:notice(n,t,'No complete HTTP experiment; failed observations preserved.\nNo performance result is fabricated.')
    nfrs=nfr();fig,ax=plt.subplots(figsize=(10,4));ax.axis('off');table=ax.table(cellText=[[x['id'],x['status']] for x in nfrs],colLabels=['Original NFR','Observed status'],loc='center',cellLoc='center');table.auto_set_font_size(False);table.set_fontsize(11);table.scale(1,1.6);ax.set_title('Phase8 evidence status;scope/limits in nfr-evaluation.json');save(fig,'12-nfr-status','Local declared workload; NFR-20 WAIVED for MVP by owner, not PASS. P8-001 and independent review remain open.')
    waived=nfr20_waiver() is not None
    notice('13-usability-completion','Human task completion: WAIVED for MVP' if waived else 'Human task completion: NOT_VERIFIED','Owner approved MVP waiver on2026-12-05.\nActual participants:0; no usability PASS or completion rate.\nOriginal requirement and optional study kit retained.' if waived else 'No actual human participant evidence.');notice('14-usability-questionnaire','Custom questionnaire: WAIVED for MVP' if waived else 'Custom questionnaire: NOT_VERIFIED','No human study required for this MVP scope.\nNo actual responses, scores or comments.\nWaiver is not evidence of validated usability.' if waived else 'No actual human questionnaire responses.')
    rejects=pd.read_csv(OUT/'rejections.csv');g=rejects.groupby(['reason','strategy'])['count'].sum().unstack().fillna(0).reindex(columns=ALG);fig,ax=plt.subplots(figsize=(11,5));g.plot.bar(ax=ax,color=COLORS);ax.set(ylabel='Visited pair checks (log scale)',yscale='log',title='First rejection reason;FF visits fewer pairs and short-circuits');ax.tick_params(axis='x',rotation=20);save(fig,'15-rejection-reasons','PriorityUNAVAILABLE/CARGO/WEIGHT/VOLUME/DETOUR/BUDGET/TIME/ROUTING/OTHER;counts not request failure rates')
    dump(OUT/'chart-manifest.json',{'raw_manifest_sha256':sha(OUT/'raw-manifest.json'),'analysis_source_sha256':sha(Path(__file__)),'files':[{'path':str(p.relative_to(ROOT)),'sha256':sha(p)} for p in sorted(CHARTS.glob('*')) if p.is_file()]})


def main(command):
    if command=='export':return export()
    if command=='analyze':return analysis()
    if command=='nfr':return nfr()
    if command=='charts':return charts()
