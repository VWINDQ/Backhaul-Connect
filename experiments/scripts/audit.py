"""Audit preserved experiment evidence; arithmetic checks are not an alternate matching implementation."""
import csv
from decimal import Decimal, ROUND_HALF_UP
import hashlib
import json
from pathlib import Path
import subprocess
import sys
ROOT=Path(__file__).resolve().parents[2];EXP=ROOT/'experiments';sys.path.insert(0,str(EXP/'scripts'));import generate


def read(path,delimiter=','):
    with path.open() as f:return list(csv.DictReader(f,delimiter=delimiter))

def main():
    generate.validate(EXP/'data');base=EXP/'results/allocation-v1';summaries=[];observations=allocations=0;index=[]
    for p in sorted(base.glob('*/summary.json')):
        s=json.loads(p.read_text());summaries.append(s);req=read(p.parent/'requests.csv');alloc=read(p.parent/'allocations.csv');observations+=len(req);allocations+=len(alloc)
        assert s['status']=='COMPLETE' and len(req)==s['requests'] and len(alloc)==s['matched']
        assert s['matched']+s['initial_no_eligible']+s['consumed']==s['requests']
        assert len({a['trip_id'] for a in alloc})==len(alloc) and len({a['request_id'] for a in alloc})==len(alloc)
        assert sum(r['outcome']=='ALLOCATED' for r in req)==len(alloc)
        assert all(r['initially_eligible']=='true' for r in req if r['outcome']=='ALLOCATED')
        trips={r['id']:r for r in read(EXP/'data'/s['dataset_id']/'trips.tsv','\t')};requests={r['id']:r for r in read(EXP/'data'/s['dataset_id']/'requests.tsv','\t')}
        for a in alloc:
            t=trips[a['trip_id']];r=requests[a['request_id']]
            assert Decimal(a['detour_km'])==max(Decimal(0),Decimal(a['new_km'])-Decimal(a['original_km']))
            assert Decimal(a['freight_thb'])==(Decimal(t['base_price'])+Decimal(t['rate'])*Decimal(a['detour_km'])).quantize(Decimal('.01'),rounding=ROUND_HALF_UP)
            assert Decimal(r['weight'])<=Decimal(t['weight']) and Decimal(r['volume'])<=Decimal(t['volume'])
            assert Decimal(a['detour_km'])<=min(Decimal(t['max_detour']),Decimal(r['max_detour'])) and Decimal(a['freight_thb'])<=Decimal(r['budget'])
            for field in ['modeled_cost_saving_thb','modeled_co2_avoided_kg']:assert (a[field]=='')==(r['baseline']=='0')
        assert all(int(r['scanned'])<=s['trips'] for r in req)
    assert len(summaries)==120 and len({s['dataset_id'] for s in summaries})==30
    for dataset in sorted({s['dataset_id'] for s in summaries}):
        runs=[s for s in summaries if s['dataset_id']==dataset];assert {s['strategy'] for s in runs}=={'FIRST_FEASIBLE','DISTANCE','COST','BALANCED'};assert len({s['route_sha256'] for s in runs})==1
        m=json.loads((EXP/'data'/dataset/'manifest.json').read_text());index.append({**m,'route_sha256':runs[0]['route_sha256'],'configuration':'experiments/config/experiment-config.json','configuration_sha256':generate.digest(EXP/'config/experiment-config.json'),'input_source_commit':'5031274','route_source_commit':'5031274','dataset_manifest_path':str((EXP/'data'/dataset/'manifest.json').relative_to(ROOT))})
    timing=[]
    for p in (EXP/'results/computation-v1').glob('fork-*.csv'):timing+=read(p)
    measured=[r for r in timing if r['warmup']=='false'];warmups=[r for r in timing if r['warmup']=='true'];assert len(measured)==1440 and len(warmups)==384 and len({r['fork'] for r in measured})==3
    assert all(r['scanned']==r['entering'] for r in measured if r['strategy']!='FIRST_FEASIBLE')
    source=subprocess.check_output(['git','diff','42de829c8b47567a5f317f235b9d1891902a2b29','--','backend/src','backend/pom.xml','frontend/src','frontend/package.json','frontend/package-lock.json','docs/uml'],cwd=ROOT,text=True);assert not source
    report={'status':'PASS','primary_complete_runs':len(summaries),'distinct_datasets':len(index),'request_observations':observations,'allocations':allocations,'recorded_computation_samples':len(measured),'warmup_computation_samples':len(warmups),'production_source_and_uml_diff':'EMPTY','allocation_price_capacity_detour_null_invariants':'PASS','route_hash_identical_across_four_strategies':'PASS','manifest_and_tsv_checksums':'PASS','scope':'Arithmetic/provenance/count/scope audit. Actual policy/scoring executed in Java; no Python reimplementation used for algorithm outcomes.'}
    (EXP/'analysis/dataset-index.json').write_text(json.dumps(index,indent=2)+'\n');(ROOT/'tests/reports/phase8/evidence-audit.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2))
if __name__=='__main__':main()
