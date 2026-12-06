"""Verify scoped owner decisions and unchanged protected/evidence files; no application mutation."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import sys

ROOT=Path(__file__).resolve().parents[1]
REPORT=ROOT/'tests/reports/phase8-final-verification'
REVIEWED='7cc020c2ed1a9262b616b333026464230c9e3731'
BASELINE='610d0496562c41f07895f02b23e6c12c85a12f94'
sys.path.insert(0,str(ROOT/'experiments'))
from owner_acceptances import phase8_acceptance


def load(path):return json.loads(path.read_text())
def inventory(ref):
    tree=subprocess.check_output(['git','ls-tree','-r','-z',ref],cwd=ROOT).decode().rstrip('\0').split('\0')
    return {entry.split('\t',1)[1]:entry.split('\t',1)[0].split()[2] for entry in tree}
def unchanged(blobs,paths):
    actual=subprocess.check_output(['git','hash-object','--stdin-paths'],cwd=ROOT,text=True,input='\n'.join(paths)+'\n').splitlines()
    if len(paths)!=len(actual):raise AssertionError('Incomplete hash inventory')
    changed=[p for p,h in zip(paths,actual) if h!=blobs[p]]
    if changed:raise AssertionError('Protected/evidence changes: '+str(changed))
    return len(paths)


def main():
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--check-only',action='store_true');args=parser.parse_args()
    acceptance=phase8_acceptance()
    assert acceptance and acceptance['reviewed_commit']==REVIEWED
    baseline=inventory(BASELINE);reviewed=inventory(REVIEWED)
    protected=[p for p in baseline if p.startswith(('backend/','frontend/','.github/workflows/','docs/uml/'))]
    protected_count=unchanged(baseline,protected)
    mutable={
        'tests/reports/phase8/REPORT.md','tests/reports/phase8/BUG-REGISTER.md','tests/reports/phase8/nfr-evaluation.json','tests/reports/phase8/verification-summary.json',
        'tests/reports/phase8-final-verification/REPORT.md','tests/reports/phase8-final-verification/CAUSAL-REVIEW.md',
        'tests/reports/phase8-final-verification/nfr03-follow-up.json','tests/reports/phase8-final-verification/verification-summary.json',
        'tests/reports/phase8-final-verification/PR-PLAN.md','tests/reports/phase8-final-verification/modified-files.txt','tests/reports/phase8-final-verification/privacy-review.json'
    }
    evidence=[p for p in reviewed if (p.startswith(('experiments/results/','experiments/data/','tests/reports/')) and p not in mutable)
        or p in ['experiments/config/experiment-config.json','experiments/config/seeds.json','experiments/java/Evaluation.java','experiments/java/TripFixedSensitivity.java','experiments/java/BenchmarkSeed.java','experiments/scripts/generate.py','experiments/scripts/http_evaluation.py']]
    evidence_count=unchanged(reviewed,evidence)
    history=REPORT/'history/pre-owner-acceptance-7cc020c';manifest=load(history/'manifest.json')
    for item in manifest['files']:
        assert hashlib.sha256((history/item['original_path']).read_bytes()).hexdigest()==item['sha256']
    for relative in ['experiments/analysis/nfr-evaluation.json','tests/reports/phase8/nfr-evaluation.json']:
        matrix=load(ROOT/relative);nfr=next(r for r in matrix if r['id']=='NFR-03');waiver=next(r for r in matrix if r['id']=='NFR-20')
        assert nfr['status']=='OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK' and nfr['latency_target_status']=='PASS'
        assert nfr['reliability_gate']=='OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK' and nfr['external_live_routing_scalability']=='NOT_VERIFIED'
        assert waiver['status']=='WAIVED' and waiver['evidence']['actual_participants']==0
    summary=load(REPORT/'verification-summary.json');follow=summary['nfr03']
    assert summary['status']=='OWNER_ACCEPTED_MVP_PENDING_INDEPENDENT_GITHUB_REVIEW'
    assert follow['incident_status']=='ACCEPTED_RESIDUAL_RISK' and follow['causal_status']=='UNCONFIRMED' and follow['underlying_incident_fixed'] is False
    assert follow['complete_search_reliability_status']=='OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK'
    assert follow['jfr_routing_stack_event_count'] is None and follow['jfr_export_status']=='MISSING_DUE_DIAGNOSTIC_SHUTDOWN_FAILURE'
    rows=follow['cohorts'];assert sum(r['n'] for r in rows)==330 and sum(r['provider_calls'] for r in rows)==660000
    assert sum(r['partial_responses'] for r in rows)==0
    primary=list((ROOT/'experiments/results/allocation-v1').glob('*/summary.json'));sensitivity=list((ROOT/'experiments/results/sensitivity-trip-fixed-v1').glob('*/summary.json'))
    assert len(primary)==120 and len(sensitivity)==120
    assert sum(load(p)['matched'] for p in primary)==18979 and sum(load(p)['matched'] for p in sensitivity)==18955
    result={'status':'PASS','reviewed_commit':REVIEWED,'protected_baseline':BASELINE,
        'protected_files_unchanged':protected_count,'immutable_evidence_and_historical_files_unchanged':evidence_count,
        'pre_acceptance_report_snapshots_verified':len(manifest['files']),'changed_protected_or_immutable_paths':[],
        'primary_runs':120,'s1_runs':120,'additional_searches':330,'additional_provider_calls':660000,
        'p8_001_status':acceptance['incident_status'],'root_cause':'UNCONFIRMED','underlying_incident_fixed':False,
        'nfr03_latency_target':'PASS','nfr03_reliability_gate':acceptance['nfr03_reliability_gate'],
        'external_live_routing_scalability':'NOT_VERIFIED','nfr20_status':'WAIVED','actual_human_participants':0,
        'jfr_shutdown_export':'UNSUCCESSFUL','tooling_validation':'LIFECYCLE_CONTROLS_ONLY','diagnostic_cohort_rerun':False,
        'application_regression_rerun_for_acceptance_only_update':False,'remaining_gate':'Independent GitHub review and final merge approval'}
    if not args.check_only:(REPORT/'owner-acceptance-validation.json').write_text(json.dumps(result,indent=2)+'\n')
    print(json.dumps(result,indent=2))


if __name__=='__main__':main()
