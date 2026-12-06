#!/usr/bin/env python3
"""Owner-authorized temporary synthetic demo only. No account/billing, permanent-host or uptime claim."""
import argparse
from datetime import datetime,timezone
import hashlib
import json
import os
import re
import signal
import ssl
import subprocess
import time
import urllib.request
from common import ROOT,WORK,private_write,read_env,report,safe_failure

BINARY=ROOT/'.local-tools/cloudflared/2026.12.0/cloudflared'
STATE=WORK/'tunnel-process.json'

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('action',choices=['start','status','stop']);a=p.parse_args()
    try:
        read_env()
        if a.action in ['status','stop']:
            state=json.loads(STATE.read_text())
            if a.action=='stop':
                actual=subprocess.run(['ps','-p',str(state['pid']),'-o','args='],capture_output=True,text=True,check=True).stdout.strip()
                if not actual.startswith(str(BINARY)+' tunnel '):raise ValueError('Recorded process identity differs; no signal sent')
                os.kill(state['pid'],signal.SIGTERM)
                report('tunnel-stopped.json',{'stopped_at_utc':datetime.now(timezone.utc).isoformat(),'public_url':state.get('public_url'),'permanent_host':False})
                print('Stopped only the recorded temporary demo connector; database volumes preserved')
            else:print(json.dumps({'public_url':state.get('public_url'),'temporary':True,'pid_alive':_alive(state['pid'])}))
            return
        if STATE.exists():raise ValueError('Tunnel state already exists; inspect before starting another connector')
        if not BINARY.is_file():raise ValueError('Install checksum-verified official recorded cloudflared first')
        tool=json.loads((ROOT/'tests/reports/phase9/tunnel-tool.json').read_text())
        if hashlib.sha256(BINARY.read_bytes()).hexdigest()!=tool['binary_sha256']:raise ValueError('Pinned connector binary checksum differs')
        # Verify local application/TLS before exposing only this explicitly approved synthetic origin.
        context=ssl.create_default_context(cafile=str(WORK/'local-ca.crt'))
        with urllib.request.urlopen('https://localhost:9443/api/v1/health',context=context,timeout=5) as response:assert response.status==200
        with urllib.request.urlopen('https://localhost:9443/',context=context,timeout=5) as response:assert b'FIXTURE' in response.read()
        command=[str(BINARY),'tunnel','--no-autoupdate','--url','https://localhost:9443',
            '--origin-ca-pool',str(WORK/'local-ca.crt'),'--origin-server-name','localhost','--http-host-header','localhost:9443',
            '--metrics','127.0.0.1:23482','--loglevel','info']
        environment={k:v for k,v in os.environ.items() if not k.startswith('TUNNEL_') and k not in ['NO_TLS_VERIFY','NO_AUTOUPDATE']}
        with (WORK/'tunnel.log').open('x') as log:
            process=subprocess.Popen(command,cwd=ROOT,env=environment,stdout=log,stderr=subprocess.STDOUT,start_new_session=True)
        state={'pid':process.pid,'started_at_utc':datetime.now(timezone.utc).isoformat()};private_write(STATE,json.dumps(state)+'\n')
        deadline=time.monotonic()+45
        # Connector startup readiness only; no application-test retries or failed mutation replay.
        while time.monotonic()<deadline:
            text=(WORK/'tunnel.log').read_text()
            match=re.search(r'https://[a-z0-9-]+\.trycloudflare\.com',text)
            if match and 'Registered tunnel connection' in text:
                state['public_url']=match.group();STATE.write_text(json.dumps(state)+'\n');STATE.chmod(0o600)
                report('tunnel-started.json',{'public_url':state['public_url'],'started_at_utc':state['started_at_utc'],
                    'temporary':True,'account_created':False,'billing_enabled':False,'origin_tls_validation':'Explicit CA + localhost hostname, no no-tls-verify',
                    'origin':'Dedicated isolated synthetic FIXTURE stack; no DB/backend/dev ports tunneled',
                    'limitations':['Mac/network/process dependent','Random URL stops/changes','Conservative aggregate tunnel-client auth IP limit','Public trusted HTTPS/application smoke still separate']})
                print('Temporary synthetic demo connector ready: '+state['public_url']);return
            if process.poll() is not None:raise RuntimeError('Connector exited; inspect restricted log')
            time.sleep(.25)
        raise TimeoutError('Connector startup readiness not established; inspect status/log before further action')
    except Exception as error:safe_failure('Temporary tunnel',error)

def _alive(pid):
    try:os.kill(pid,0);return True
    except ProcessLookupError:return False

if __name__=='__main__':main()
