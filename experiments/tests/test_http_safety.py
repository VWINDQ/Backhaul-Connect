import importlib.util
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
S=importlib.util.spec_from_file_location('http_evaluation',Path(__file__).parents[1]/'scripts/http_evaluation.py');h=importlib.util.module_from_spec(S);S.loader.exec_module(h)
class HttpSafetyTest(unittest.TestCase):
    def test_refuses_existing_database_marker_without_touching_docker(self):
        with tempfile.TemporaryDirectory() as tmp:
            p=Path(tmp)/'db.json';p.write_text('{}')
            with patch.object(h,'WORK',Path(tmp)),patch.object(h,'PRIVATE',p),patch.object(h,'docker') as docker:
                with self.assertRaises(SystemExit):h.db()
                docker.assert_not_called()
    def test_private_credential_file_is_exclusive(self):
        with tempfile.TemporaryDirectory() as tmp:
            p=Path(tmp)/'private';h.private_write(p,'synthetic')
            self.assertEqual(p.stat().st_mode&0o077,0)
            with self.assertRaises(FileExistsError):h.private_write(p,'overwrite')
            self.assertEqual(p.read_text(),'synthetic')
    def test_login_initializes_csrf_after_session_rotation(self):
        c=h.Client('synthetic','unused',[],None)
        with patch.object(c,'call',side_effect=[{'token':'before'}, {'id':'1'}, {'token':'after'}]) as call:
            c.login(record=False)
            self.assertEqual(c.csrf,{'token':'after'})
            self.assertEqual([(x.args[0],x.args[1]) for x in call.call_args_list],[('GET','/api/v1/auth/csrf'),('POST','/api/v1/auth/login'),('GET','/api/v1/auth/csrf')])
