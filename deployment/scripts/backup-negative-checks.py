#!/usr/bin/env python3
"""Verify authenticated-backup tamper and nonempty-target guards without modifying database data."""
import importlib.util
import json
from pathlib import Path
from common import DEFAULT_ENV,ROOT,WORK,private_write,report,safe_failure

def main():
    try:
        spec=importlib.util.spec_from_file_location('backup',ROOT/'deployment/scripts/backup.py');backup=importlib.util.module_from_spec(spec);spec.loader.exec_module(backup)
        artifact=WORK/'backups/rehearsal-20261206.sql.gz.enc';key=WORK/'deployment.backup-key'
        before=backup.snapshot(DEFAULT_ENV)
        try:backup.restore(DEFAULT_ENV,key,artifact)
        except ValueError as error:assert 'nonempty' in str(error)
        else:raise AssertionError('Nonempty target was not rejected')
        tampered=WORK/'backups/tampered-negative-test.enc';raw=bytearray(artifact.read_bytes());raw[-1]^=1
        fd=__import__('os').open(tampered,__import__('os').O_WRONLY|__import__('os').O_CREAT|__import__('os').O_EXCL,0o600)
        with __import__('os').fdopen(fd,'wb') as stream:stream.write(raw)
        private_write(tampered.with_suffix('.enc.json'),artifact.with_suffix('.enc.json').read_text())
        try:backup.restore(DEFAULT_ENV,key,tampered)
        except ValueError as error:assert 'authentication' in str(error)
        else:raise AssertionError('Tampered backup was not rejected')
        assert backup.snapshot(DEFAULT_ENV)==before
        report('backup-negative-checks.json',{'status':'PASS','nonempty_target_refused':True,'tampered_ciphertext_refused_before_sql':True,
            'active_database_snapshot_unchanged':True,'attempted_restore_overwrites':0,'negative_artifact':'Restricted local work directory only'})
        print('Backup tamper/nonempty-target negative checks PASS; active data unchanged')
    except Exception as error:safe_failure('Backup negative checks',error)

if __name__=='__main__':main()
