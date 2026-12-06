"""Reporting-only owner decisions; acceptance cannot fabricate a fix or external validation."""
import json
from pathlib import Path

POLICY=Path(__file__).resolve().parent/'config/owner-acceptances.json'


def phase8_acceptance():
    if not POLICY.exists():return None
    document=json.loads(POLICY.read_text())
    decision=document.get('phase8')
    if decision is None:return None
    exact={
        'approved_by':'PROJECT_OWNER','scope':'MVP','incident_id':'P8-001',
        'incident_status':'ACCEPTED_RESIDUAL_RISK','root_cause':'UNCONFIRMED',
        'nfr03_latency_target_status':'PASS','routing_environment':'CONTROLLED_LOCAL_ROUTING_ONLY',
        'nfr03_reliability_gate':'OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK',
        'external_live_routing_scalability':'NOT_VERIFIED','nfr20_status':'WAIVED',
        'actual_human_participants':0,'jfr_shutdown_export':'UNSUCCESSFUL',
        'tooling_correction_validation':'LIFECYCLE_CONTROLS_ONLY','pull_request_target':'main'
    }
    false_keys=['underlying_incident_fixed','usability_validated','diagnostic_cohort_rerun_after_tooling_correction',
        'automatic_merge_authorized','phase9_authorized','phase10_authorized','deployment_authorized']
    true_keys=['publication_authorized','independent_github_review_required','final_merge_approval_required']
    if document.get('schema_version')!=1 or any(decision.get(k)!=v for k,v in exact.items()):
        raise ValueError('Owner acceptance scope/status mismatch; no inferred validation allowed')
    if any(decision.get(k) is not False for k in false_keys) or any(decision.get(k) is not True for k in true_keys):
        raise ValueError('Owner acceptance cannot authorize an unapproved phase, merge or validation claim')
    if any(not decision.get(k) for k in ['decision_id','approval_text','reviewed_commit','approved_on']):
        raise ValueError('Explicit owner approval provenance required')
    return decision
