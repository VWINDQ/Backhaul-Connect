"""Separate S1 sensitivity; original120 allocation-v1 runs and all frozen inputs remain unchanged."""
import argparse
import csv
import datetime as dt
import hashlib
import json
from pathlib import Path
import subprocess
import sys
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'experiments'))
import run as runner


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--run-id',required=True)
    a=p.parse_args()
    cp=runner.compile_java()
    out,meta=runner.start_result('sensitivity',a.run_id)
    meta.update(model_id='S1_TRIP_FIXED_ORIGINAL_V1_SIGNED_INCREMENT',
        original_run='allocation-v1',merged_baseline='610d0496562c41f07895f02b23e6c12c85a12f94',
        change='Original km/duration from v1 route(seed,trip,request0), fixed per trip; preserve signed pair distance increment, recompute new duration/legs at60s/km',
        unchanged='30datasets,seed/request order,actual production policies/strategies/scoring/booking rules,capacity,impact assumptions',
        interpretation='Synthetic sensitivity only; not replacement of primary evidence or geographic validation')
    try:
        subprocess.run([str(runner.JAVA_HOME/'bin/java'),'-Xms512m','-Xmx2048m','-cp',cp,
            'evaluation.TripFixedSensitivity',str(ROOT/'experiments/data'),str(out)],check=True,cwd=ROOT)
        summaries=[json.loads(f.read_text()) for f in sorted(out.glob('*/summary.json'))]
        if len(summaries)!=120 or any(r['status']!='COMPLETE' for r in summaries):
            raise RuntimeError('Incomplete sensitivity experiment')
        grouped={}
        for r in summaries:
            grouped.setdefault(r['dataset_id'],set()).add(r['route_sha256'])
        if len(grouped)!=30 or any(len(v)!=1 for v in grouped.values()):
            raise RuntimeError('Sensitivity paired route hash inconsistency')
        quality=list(csv.DictReader((out/'route-consistency.csv').open()))
        meta.update(status='COMPLETE',complete_runs=len(summaries),datasets=len(grouped),
            request_observations=sum(r['requests'] for r in summaries),allocations=sum(r['matched'] for r in summaries),
            route_pairs_audited=sum(r['requests']*r['trips'] for r in summaries if r['strategy']=='FIRST_FEASIBLE'),
            original_inconsistent_trips=sum(int(q['v1_distinct_original_distances'])>1 for q in quality),
            trips_assessed=len(quality))
    except BaseException as e:
        meta.update(status='ABORTED' if isinstance(e,KeyboardInterrupt) else 'FAILED',exception_type=type(e).__name__)
        raise
    finally:
        meta['ended_at']=dt.datetime.now(dt.timezone.utc).isoformat()
        (out/'run.json').write_text(json.dumps(meta,indent=2)+'\n')


if __name__=='__main__':main()
