"""Deployment operator safety regressions: reject dangerous targets and authenticate backups before SQL."""
import base64
import importlib.util
from pathlib import Path
import secrets
import sys
import tempfile
from types import SimpleNamespace
import unittest
from unittest.mock import patch

ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'deployment/scripts'))
import common

spec=importlib.util.spec_from_file_location('deployment_backup',ROOT/'deployment/scripts/backup.py')
backup=importlib.util.module_from_spec(spec);spec.loader.exec_module(backup)


class DeploymentSafetyTests(unittest.TestCase):
    def setUp(self):
        self.directory=tempfile.TemporaryDirectory();self.addCleanup(self.directory.cleanup)
        self.root=Path(self.directory.name);self.env=self.root/'deployment.env'
        self.values={'BACKHAUL_DEPLOY_MARKER':'SYNTHETIC_PHASE9','BACKHAUL_DEPLOY_PROJECT':'backhaul-phase9-1234abcd',
            'MYSQL_DATABASE':'backhaul_demo_1234abcd','MYSQL_USER':'backhaul_app','BACKHAUL_MIGRATION_USER':'backhaul_migration',
            'MYSQL_PASSWORD':secrets.token_urlsafe(36),'MYSQL_ROOT_PASSWORD':secrets.token_urlsafe(36),
            'BACKHAUL_MIGRATION_PASSWORD':secrets.token_urlsafe(36),'BACKHAUL_COOKIE_SECURE':'true',
            'BACKHAUL_QUOTE_SECRET':base64.b64encode(secrets.token_bytes(48)).decode(),'BACKHAUL_ROUTING_MODE':'FIXTURE'}
        self.write_env();self.key=self.root/'key';common.private_write(self.key,secrets.token_urlsafe(64))
        self.work_patch=patch.object(backup,'WORK',self.root);self.work_patch.start();self.addCleanup(self.work_patch.stop)

    def write_env(self,extra=''):
        self.env.write_text('\n'.join(k+'='+v for k,v in self.values.items())+'\n'+extra);self.env.chmod(0o600)

    def test_rejects_non_synthetic_database(self):
        self.values['MYSQL_DATABASE']='production';self.write_env()
        with self.assertRaises(ValueError):common.read_env(self.env)

    def test_rejects_group_readable_secrets(self):
        self.env.chmod(0o640)
        with self.assertRaises(ValueError):common.read_env(self.env)

    def test_rejects_duplicate_environment_keys(self):
        self.write_env('BACKHAUL_COOKIE_SECURE=false\n')
        with self.assertRaises(ValueError):common.read_env(self.env)

    def test_rejects_insecure_cookie(self):
        self.values['BACKHAUL_COOKIE_SECURE']='false';self.write_env()
        with self.assertRaises(ValueError):common.read_env(self.env)

    def test_rejects_shared_database_credentials(self):
        self.values['MYSQL_PASSWORD']=self.values['MYSQL_ROOT_PASSWORD'];self.write_env()
        with self.assertRaises(ValueError):common.read_env(self.env)

    def test_rejects_sql_principal_injection(self):
        self.values['MYSQL_USER']="app';DROP DATABASE test;--";self.write_env()
        with self.assertRaises(ValueError):common.read_env(self.env)

    def test_rejects_shared_runtime_migration_principal(self):
        self.values['MYSQL_USER']=self.values['BACKHAUL_MIGRATION_USER'];self.write_env()
        with self.assertRaises(ValueError):common.read_env(self.env)

    def test_rejects_weak_or_malformed_quote_key(self):
        for invalid in ['not-base64',base64.b64encode(b'short').decode()]:
            self.values['BACKHAUL_QUOTE_SECRET']=invalid;self.write_env()
            with self.assertRaises(ValueError):common.read_env(self.env)

    def test_rejects_unapproved_live_mode_for_synthetic_helpers(self):
        self.values['BACKHAUL_ROUTING_MODE']='LIVE';self.write_env()
        with self.assertRaises(ValueError):common.read_env(self.env)

    def make_backup(self):
        artifact=self.root/'backup.enc';snapshot={'table_counts':{'users':1},'flyway_history_sha256':'0'*64}
        with patch.object(backup,'snapshot',return_value=snapshot),patch.object(backup,'sql',return_value='VERSION()\n8.4.13\n'),patch.object(backup,'run',return_value=SimpleNamespace(stdout='CREATE TABLE users (id BIGINT);\nINSERT INTO users VALUES (1);\n')):
            backup.create(self.env,self.key,artifact)
        return artifact,snapshot

    def test_backup_authentication_precedes_database_access(self):
        artifact,_=self.make_backup();raw=bytearray(artifact.read_bytes());raw[-1]^=1;artifact.write_bytes(raw)
        with patch.object(backup,'snapshot') as database,patch.object(backup,'sql') as execute:
            with self.assertRaisesRegex(ValueError,'authentication'):backup.restore(self.env,self.key,artifact)
            database.assert_not_called();execute.assert_not_called()

    def test_nonempty_restore_never_executes_sql(self):
        artifact,snapshot=self.make_backup()
        with patch.object(backup,'snapshot',return_value=snapshot),patch.object(backup,'sql') as execute:
            with self.assertRaisesRegex(ValueError,'nonempty'):backup.restore(self.env,self.key,artifact)
            execute.assert_not_called()

    def test_encrypted_backup_roundtrip_to_empty_target(self):
        artifact,snapshot=self.make_backup()
        with patch.object(backup,'snapshot',side_effect=[{'table_counts':{}},snapshot]),patch.object(backup,'sql') as execute:
            result=backup.restore(self.env,self.key,artifact)
            self.assertEqual('PASS',result['status']);self.assertEqual(1,execute.call_count)
            self.assertIn('INSERT INTO users',execute.call_args.args[0])

    def test_private_file_creation_refuses_overwrite(self):
        with self.assertRaises(FileExistsError):common.private_write(self.env,'overwrite')


if __name__=='__main__':unittest.main()
