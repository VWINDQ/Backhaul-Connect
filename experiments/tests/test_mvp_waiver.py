"""Guard owner waiver semantics: scoped exemption cannot masquerade as a test PASS."""
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import mvp_waivers

class MvpWaiverTest(unittest.TestCase):
    def test_approved_mvp_waiver_preserves_no_validation_claim(self):
        waiver = mvp_waivers.nfr20_waiver()
        self.assertEqual(waiver['requirement_id'], 'NFR-20')
        self.assertEqual(waiver['status'], 'WAIVED')
        self.assertEqual(waiver['scope'], 'MVP')
        self.assertEqual(waiver['actual_participants'], 0)
        self.assertIs(waiver['usability_validated'], False)
        self.assertIn('P8-001', waiver['excluded_from_waiver'])

    def test_pass_or_non_mvp_policy_cannot_be_used_as_waiver(self):
        approved = mvp_waivers.nfr20_waiver()
        for changed in [{'status':'PASS'}, {'scope':'ALL_RELEASES'}, {'usability_validated':True}]:
            with self.subTest(changed=changed), tempfile.TemporaryDirectory() as directory:
                path = Path(directory) / 'policy.json'
                path.write_text(json.dumps({'waivers':[{**approved, **changed}]}))
                with patch.object(mvp_waivers, 'POLICY', path):
                    with self.assertRaises(ValueError):
                        mvp_waivers.nfr20_waiver()
