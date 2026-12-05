import importlib.util
from pathlib import Path
import tempfile
import unittest
S=importlib.util.spec_from_file_location('usability',Path(__file__).parents[1]/'scripts/usability.py');u=importlib.util.module_from_spec(S);S.loader.exec_module(u)
class UsabilityImporterTest(unittest.TestCase):
    def files(self,p):
        # Synthetic unit-test data only. NEVER exported as human experiment observations.
        (p/'participants.csv').write_text('participant_id,role,consent,withdrawn,proxy,data_source\nP01,SHIPPER,true,false,true,HUMAN_OBSERVED\n')
        (p/'observations.csv').write_text('participant_id,task_id,status,started_at,ended_at,error_count,assistance_count,issue_code,data_source\nP01,U3,INDEPENDENT,2030-01-01T00:00:00Z,2030-01-01T00:00:01Z,0,0,,HUMAN_OBSERVED\n')
        (p/'questionnaire.csv').write_text('participant_id,q1,q2,q3,q4,q5,q6,q7,data_source\nP01,5,5,5,5,5,5,5,HUMAN_OBSERVED\n')
    def test_missing_mandatory_tasks_prevent_success(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d);self.files(p);a=u.analyze(p);self.assertEqual(a['successful_participants'],0);self.assertEqual(a['status'],'NOT_VERIFIED')
    def test_duplicate_participant_rejected(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d);self.files(p)
            with (p/'participants.csv').open('a') as f:f.write('P01,SHIPPER,true,false,true,HUMAN_OBSERVED\n')
            with self.assertRaises(ValueError):u.analyze(p)
    def test_withdrawal_excludes_data_and_preserves_count(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d);self.files(p);x=p/'participants.csv';x.write_text(x.read_text().replace('true,false,true','true,true,true'))
            a=u.analyze(p);self.assertEqual(a['participants'],0);self.assertEqual(a['withdrawals'],1);self.assertIsNone(a['questionnaire']['q1']['mean'])
