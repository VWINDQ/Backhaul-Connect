"""Operator-only helpers. No eval, secret printing, automatic resets, public targets or shell tracing."""
import json
import base64
import os
from pathlib import Path
import re
import subprocess

ROOT=Path(__file__).resolve().parents[2]
WORK=ROOT/'deployment/.work'
REPORT=ROOT/'tests/reports/phase9'
DEFAULT_ENV=WORK/'deployment.env'


def read_env(path=DEFAULT_ENV):
    path=Path(path)
    if path.stat().st_mode&0o077:raise ValueError('Private environment permissions0600 required')
    values={}
    for line in path.read_text().splitlines():
        if not line or line.startswith('#'):continue
        key,sep,value=line.partition('=')
        if not sep or not re.fullmatch(r'[A-Z][A-Z0-9_]*',key) or key in values:raise ValueError('Invalid/duplicate operator environment; values suppressed')
        values[key]=value
    if values.get('BACKHAUL_DEPLOY_MARKER')!='SYNTHETIC_PHASE9':raise ValueError('Dedicated Phase9 marker required')
    if not re.fullmatch(r'backhaul-phase9-[a-f0-9]{8}',values.get('BACKHAUL_DEPLOY_PROJECT','')):raise ValueError('Dedicated project name required')
    if not re.fullmatch(r'backhaul_demo_[a-z0-9]+',values.get('MYSQL_DATABASE','')):raise ValueError('Dedicated synthetic demo database required')
    for name in ['MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD','BACKHAUL_MIGRATION_PASSWORD']:
        if not re.fullmatch(r'[A-Za-z0-9_-]{32,80}',values.get(name,'')):raise ValueError('Strong generated credentials required; values suppressed')
    if len({values[n] for n in ['MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD','BACKHAUL_MIGRATION_PASSWORD']})!=3:raise ValueError('Independent database credentials required')
    if values.get('BACKHAUL_COOKIE_SECURE')!='true':raise ValueError('Secure session cookie required')
    for name in ['MYSQL_USER','BACKHAUL_MIGRATION_USER']:
        if not re.fullmatch(r'[a-z][a-z0-9_]{0,31}',values.get(name,'')):raise ValueError('Safe dedicated database principal required')
    if values['MYSQL_USER']==values['BACKHAUL_MIGRATION_USER']:raise ValueError('Runtime and migration principals must differ')
    try:quote=base64.b64decode(values.get('BACKHAUL_QUOTE_SECRET',''),validate=True)
    except ValueError:raise ValueError('Valid independent base64 quote key required') from None
    if len(quote)<32:raise ValueError('Quote key must contain at least32 random bytes')
    if values.get('BACKHAUL_ROUTING_MODE')!='FIXTURE':raise ValueError('These synthetic rehearsal helpers require explicit FIXTURE mode')
    return values


def private_write(path,text):
    path=Path(path);path.parent.mkdir(parents=True,exist_ok=True)
    fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
    with os.fdopen(fd,'w') as f:f.write(text)


def compose(path=DEFAULT_ENV,local=True):
    command=['docker','compose','--env-file',str(Path(path).resolve()),'-f',str(ROOT/'deployment/compose/production.yaml')]
    if local:command+=['-f',str(ROOT/'deployment/compose/local.yaml')]
    return command


def run(command,**kwargs):
    return subprocess.run(command,cwd=ROOT,text=True,capture_output=True,check=True,**kwargs)


def sql(query,path=DEFAULT_ENV):
    values=read_env(path)
    return run(compose(path)+['exec','-T','mysql','sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql --protocol=socket -uroot --batch --raw '+values['MYSQL_DATABASE']],input=query).stdout


def safe_failure(stage,error):
    raise SystemExit(stage+' failed: '+type(error).__name__+'; inspect restricted operator logs; credentials suppressed') from None


def report(name,data):
    REPORT.mkdir(parents=True,exist_ok=True)
    (REPORT/name).write_text(json.dumps(data,indent=2,ensure_ascii=False,allow_nan=False)+'\n')
