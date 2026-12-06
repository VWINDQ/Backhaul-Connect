#!/usr/bin/env python3
"""Explicit encrypted backup/empty-target restore for dedicated synthetic Phase9 instances only."""
import argparse
from datetime import datetime, timezone
import gzip
import hashlib
import hmac
import json
from pathlib import Path
import secrets
import subprocess
import tempfile
import time
from common import DEFAULT_ENV, WORK, compose, private_write, read_env, report, run, safe_failure, sql


def snapshot(env):
    tables=sql('SHOW TABLES;',env).splitlines()[1:]
    import re
    if any(not re.fullmatch(r'[A-Za-z0-9_]+',t) for t in tables):raise ValueError('Unexpected table identifier')
    counts={t:int(sql('SELECT COUNT(*) FROM `'+t+'`;',env).splitlines()[-1]) for t in tables}
    history=sql('SELECT installed_rank,version,description,checksum,success FROM flyway_schema_history ORDER BY installed_rank;',env) if 'flyway_schema_history' in tables else ''
    return {'table_counts':counts,'flyway_history_sha256':hashlib.sha256(history.encode()).hexdigest()}


def derive(key,salt):
    if key.stat().st_mode&0o077:raise ValueError('Private backup key required')
    raw=key.read_bytes().strip()
    if len(raw)<64:raise ValueError('Strong independent backup key required')
    material=hashlib.pbkdf2_hmac('sha256',raw,bytes.fromhex(salt),200000,64)
    return material[:32].hex(),material[32:]


def crypt(content,password,decrypt=False):
    with tempfile.TemporaryDirectory(dir=WORK) as temp:
        key=Path(temp)/'pass';private_write(key,password+'\n')
        command=['openssl','enc','-aes-256-cbc','-pbkdf2','-iter','200000','-md','sha256','-pass','file:'+str(key)]
        if decrypt:command+=['-d']
        return subprocess.run(command,input=content,capture_output=True,check=True).stdout


def canonical(data):return json.dumps(data,sort_keys=True,separators=(',',':')).encode()


def create(env,key,destination):
    values=read_env(env);before=snapshot(env)
    if not before['table_counts']:raise ValueError('No source tables')
    started=time.monotonic()
    command=compose(env)+['exec','-T','mysql','sh','-c',
        'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump --protocol=socket -uroot --single-transaction --quick --no-tablespaces --set-gtid-purged=OFF --skip-add-drop-table --hex-blob '+values['MYSQL_DATABASE']]
    dump=run(command).stdout.encode()
    after=snapshot(env)
    if before!=after:raise ValueError('Source changed; quiesce writes and take a new explicit backup')
    salt=secrets.token_hex(16);password,mac_key=derive(key,salt)
    encrypted=crypt(gzip.compress(dump,mtime=0),password)
    metadata={'format':'backhaul-encrypted-backup-v1','created_at_utc':datetime.now(timezone.utc).isoformat(),
        'source_project':values['BACKHAUL_DEPLOY_PROJECT'],'source_database':values['MYSQL_DATABASE'],
        'provenance':'SYNTHETIC_PHASE9','mysql_version':sql('SELECT VERSION();',env).splitlines()[-1],
        'snapshot':before,'cipher':'AES-256-CBC/OpenSSL-PBKDF2-SHA256-200000 + encrypt-then-HMAC-SHA256',
        'kdf_salt':salt,'sha256':hashlib.sha256(encrypted).hexdigest(),'bytes':len(encrypted),
        'duration_seconds':round(time.monotonic()-started,3),'offsite_verified':False}
    metadata['hmac_sha256']=hmac.new(mac_key,canonical(metadata)+encrypted,hashlib.sha256).hexdigest()
    destination=Path(destination);destination.parent.mkdir(parents=True,exist_ok=True)
    fd=__import__('os').open(destination,__import__('os').O_WRONLY|__import__('os').O_CREAT|__import__('os').O_EXCL,0o600)
    with __import__('os').fdopen(fd,'wb') as out:out.write(encrypted)
    private_write(destination.with_suffix(destination.suffix+'.json'),json.dumps(metadata,indent=2)+'\n')
    return metadata


def restore(env,key,artifact):
    read_env(env)
    metadata=json.loads(artifact.with_suffix(artifact.suffix+'.json').read_text())
    encrypted=artifact.read_bytes();expected=metadata.pop('hmac_sha256')
    password,mac_key=derive(key,metadata['kdf_salt'])
    if not hmac.compare_digest(expected,hmac.new(mac_key,canonical(metadata)+encrypted,hashlib.sha256).hexdigest()):raise ValueError('Backup authentication failed')
    if hashlib.sha256(encrypted).hexdigest()!=metadata['sha256']:raise ValueError('Backup checksum failed')
    if snapshot(env)['table_counts']:raise ValueError('Refused nonempty target; no changes made')
    started=time.monotonic();dump=gzip.decompress(crypt(encrypted,password,True)).decode()
    # Created here without CREATE DATABASE/USE/DROP TABLE. Reject before any SQL is submitted.
    import re
    if re.search(r'^\s*(?:CREATE\s+DATABASE|USE\s|DROP\s)',dump,re.M|re.I):raise ValueError('Unsafe database switching/destructive dump refused')
    sql(dump,env)
    restored=snapshot(env)
    if restored!=metadata['snapshot']:raise ValueError('Restored snapshot differs; target retained for inspection')
    return {'status':'PASS','sha256_verified':True,'hmac_verified':True,'target_was_empty':True,
        'snapshot':restored,'duration_seconds':round(time.monotonic()-started,3),'source_unchanged':True}


def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('action',choices=['create','restore']);p.add_argument('--env-file',type=Path,default=DEFAULT_ENV)
    p.add_argument('--key',type=Path,required=True);p.add_argument('--artifact',type=Path,required=True)
    p.add_argument('--confirm-quiesced',action='store_true');a=p.parse_args()
    if a.action=='create' and not a.confirm_quiesced:p.error('Quiesce application writes and explicitly confirm before backup')
    try:
        result=create(a.env_file,a.key,a.artifact) if a.action=='create' else restore(a.env_file,a.key,a.artifact)
        # Metadata contains schema identity/counts only; never SQL, credentials or private paths.
        report('backup-'+a.action+'-'+datetime.now(timezone.utc).strftime('%Y%m%dT%H%M%SZ')+'.json',result)
        print('Backup '+a.action+' PASS; encrypted artifact/private metadata retained; secret values suppressed')
    except Exception as error:safe_failure('Backup '+a.action,error)


if __name__=='__main__':main()
