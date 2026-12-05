"""Validate private actual-human inputs and export deidentified aggregates; never synthesize participants."""
import csv
import datetime as dt
import json
from pathlib import Path
import re
import statistics
import sys
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from mvp_waivers import nfr20_waiver
CORE={'CARRIER':{'U1','U2','U6','U7'},'SHIPPER':{'U3','U4','U5','U7'}}

def rows(path):
    with path.open(newline='') as f:return list(csv.DictReader(f))
def boolean(x):
    if x not in ['true','false']:raise ValueError('Boolean must be true/false')
    return x=='true'
def analyze(path):
    participants=rows(path/'participants.csv');observations=rows(path/'observations.csv');questions=rows(path/'questionnaire.csv')
    people={};withdrawals=0
    for p in participants:
        pid=p['participant_id']
        if not re.fullmatch(r'P(0[1-9]|1[0-5])',pid) or pid in people or p['role'] not in CORE or p['data_source']!='HUMAN_OBSERVED':raise ValueError('Invalid/duplicate actual-human participant')
        consent=boolean(p['consent']);withdrawn=boolean(p['withdrawn']);proxy=boolean(p['proxy'])
        people[pid]={**p,'active':consent and not withdrawn,'proxy':proxy};withdrawals+=consent and withdrawn
    taskdata={};timings={}
    for o in observations:
        pid=o['participant_id'];task=o['task_id']
        if pid not in people or o['data_source']!='HUMAN_OBSERVED' or task not in {'U1','U2','U3','U4','U5','U6','U7'} or (pid,task) in taskdata:raise ValueError('Unknown/duplicate task record')
        if not people[pid]['active']:continue # Withdrawn consent raw is never exported/analyzed.
        if o['status'] not in ['INDEPENDENT','ASSISTED','FAILED','NOT_ATTEMPTED']:raise ValueError('Invalid task status')
        if int(o['error_count'])<0 or int(o['assistance_count'])<0:raise ValueError('Negative count')
        if o['status']=='INDEPENDENT' and int(o['assistance_count'])!=0:raise ValueError('Independent task cannot have assistance')
        if o['status']!='NOT_ATTEMPTED':
            start=dt.datetime.fromisoformat(o['started_at']);end=dt.datetime.fromisoformat(o['ended_at'])
            if start.tzinfo is None or end.tzinfo is None or end<start:raise ValueError('Invalid timezone/timing')
            timings.setdefault((task,o['status']),[]).append((end-start).total_seconds())
        taskdata[pid,task]=o
    active=[p for p in people.values() if p['active']]
    successful=sum(all(taskdata.get((p['participant_id'],t),{}).get('status')=='INDEPENDENT' for t in CORE[p['role']]) for p in active)
    qvalues={f'q{i}':[] for i in range(1,8)};seen=set()
    for q in questions:
        pid=q['participant_id']
        if pid not in people or pid in seen or q['data_source']!='HUMAN_OBSERVED':raise ValueError('Unknown/duplicate questionnaire')
        seen.add(pid)
        if not people[pid]['active']:continue
        for k in qvalues:
            if q[k]=='':continue
            v=int(q[k])
            if not 1<=v<=5:raise ValueError('Likert score outside1–5')
            qvalues[k].append(v)
    n=len(active);rate=successful/n*100 if n else None
    return {'status':'NOT_VERIFIED' if n<10 else 'PASS' if rate>=80 else 'FAIL','participants':n,'successful_participants':successful,'participant_core_completion_percent':rate,'withdrawals':withdrawals,'proxies':sum(p['proxy'] for p in active),'roles':{r:sum(p['role']==r for p in active) for r in CORE},'denominator':'all consented nonwithdrawn humans; all mandatory role tasks independently completed','task_timing':[{'task':k[0],'status':k[1],'n':len(v),'median_seconds':statistics.median(v),'min_seconds':min(v),'max_seconds':max(v)} for k,v in timings.items()],'questionnaire':{k:{'n':len(v),'mean':statistics.mean(v) if v else None,'median':statistics.median(v) if v else None,'sd':statistics.stdev(v) if len(v)>1 else None,'missing':n-len(v)} for k,v in qvalues.items()},'questionnaire_type':'custom7item, not SUS','limitations':'Owner must confirm consent/provenance; software validation does not establish that supplied records are real humans.'}

def main(path):
    if path is None:
        waiver=nfr20_waiver()
        print(json.dumps({'status':'WAIVED' if waiver else 'NOT_VERIFIED','scope':'MVP','participants':0,'usability_validated':False,'owner_approval':waiver,'reason':'MVP human usability waived by owner; not a PASS or participant result.' if waiver else 'No human evidence.'},ensure_ascii=False,indent=2));return
    path=path.resolve()
    if 'private' not in path.parts:raise SystemExit('Use ignored private study directory; do not commit raw human data')
    result=analyze(path);output=path/'deidentified-aggregate.json'
    with output.open('x') as f:json.dump(result,f,indent=2);f.write('\n')
    print('Validated private actual-human input; deidentified aggregate created for owner review. No raw data printed.')
