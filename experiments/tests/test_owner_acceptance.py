"""Guard the distinction between accepted residual risk and verified/fixed behavior."""
import copy
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import owner_acceptances as policy


class OwnerAcceptanceTest(unittest.TestCase):
    def test_explicit_owner_acceptance_retains_unknown_cause_and_unverified_scope(self):
        d=policy.phase8_acceptance()
        self.assertEqual(d['incident_status'],'ACCEPTED_RESIDUAL_RISK')
        self.assertEqual(d['root_cause'],'UNCONFIRMED')
        self.assertFalse(d['underlying_incident_fixed'])
        self.assertEqual(d['nfr03_reliability_gate'],'OWNER_ACCEPTED_SCOPED_RESIDUAL_RISK')
        self.assertEqual(d['external_live_routing_scalability'],'NOT_VERIFIED')
        self.assertEqual(d['nfr20_status'],'WAIVED')
        self.assertEqual(d['actual_human_participants'],0)
        self.assertFalse(d['diagnostic_cohort_rerun_after_tooling_correction'])

    def test_acceptance_cannot_expand_to_fix_live_pass_usability_or_merge(self):
        approved=policy.phase8_acceptance()
        for change in [{'incident_status':'FIXED'},{'underlying_incident_fixed':True},
            {'nfr03_reliability_gate':'PASS'},{'external_live_routing_scalability':'PASS'},
            {'nfr20_status':'PASS'},{'scope':'ALL_RELEASES'},{'deployment_authorized':True},
            {'automatic_merge_authorized':True},{'diagnostic_cohort_rerun_after_tooling_correction':True}]:
            with self.subTest(change=change),tempfile.TemporaryDirectory() as folder:
                p=Path(folder)/'policy.json';p.write_text(json.dumps({'schema_version':1,'phase8':{**copy.deepcopy(approved),**change}}))
                with patch.object(policy,'POLICY',p):
                    with self.assertRaises(ValueError):policy.phase8_acceptance()
