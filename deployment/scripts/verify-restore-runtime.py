#!/usr/bin/env python3
"""Verify restored application startup/bootstrap idempotence and actual authorized read/write."""
import json
import argparse
import os
from pathlib import Path
import secrets
from common import ROOT,WORK,compose,read_env,report,run,safe_failure,sql

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--env-file',type=Path,default=WORK/'restore.env')
    parser.add_argument('--report-name',default='restore-runtime.json');args=parser.parse_args()
    if Path(args.report_name).name!=args.report_name:parser.error('Report basename only')
    try:
        env_file=args.env_file;values=read_env(env_file)
        credentials=dict(line.split('=',1) for line in (WORK/'demo-accounts.env').read_text().splitlines() if line and not line.startswith('#'))
        before=sql("SELECT password_hash,status,phone FROM users WHERE role='ADMINISTRATOR' ORDER BY id;",env_file)
        operator={**os.environ,'BACKHAUL_ADMIN_EMAIL':credentials['BACKHAUL_DEMO_ADMIN_EMAIL'],
            'BACKHAUL_ADMIN_PASSWORD':secrets.token_urlsafe(32),'BACKHAUL_ADMIN_PHONE':'+66812345678'}
        command=compose(env_file,False)+['-f',str(ROOT/'deployment/compose/restore.yaml'),'-f',str(ROOT/'deployment/compose/bootstrap.yaml'),'up','-d','--wait','backend']
        # Full command output remains private; it contains no printed environment values.
        result=run(command,env=operator)
        (WORK/'restore-startup.log').write_text(result.stdout+result.stderr)
        after=sql("SELECT password_hash,status,phone FROM users WHERE role='ADMINISTRATOR' ORDER BY id;",env_file)
        assert before==after
        operator={**os.environ,'BACKHAUL_TEST_EMAIL':credentials['BACKHAUL_DEMO_CARRIER_EMAIL'],'BACKHAUL_TEST_PASSWORD':credentials['BACKHAUL_DEMO_CARRIER_PASSWORD']}
        command=['docker','run','--rm','--read-only','--user','1000:1000','--cap-drop','ALL','--security-opt','no-new-privileges:true',
            '--network',values['BACKHAUL_DEPLOY_PROJECT']+'_application','-e','BACKHAUL_TEST_EMAIL','-e','BACKHAUL_TEST_PASSWORD',
            '-v',str(ROOT/'deployment/scripts/restored-client.mjs')+':/test/client.mjs:ro',
            'node:26.0.0-bookworm-slim@sha256:3529ef69feecddd94e9c5ecd3d25a96f2f23ea40661f494f932ae2b12ab1977c','node','/test/client.mjs']
        checked=json.loads(run(command,env=operator).stdout)
        # Remove bootstrap secrets from the running restore container configuration.
        run(compose(env_file,False)+['-f',str(ROOT/'deployment/compose/restore.yaml'),'up','-d','--wait','backend'])
        report(args.report_name,{'status':'PASS','existing_admin_password_status_phone_unchanged_by_bootstrap':before==after,
            'application_startup':True,'runtime':checked,'bootstrap_overlay_removed':True,'scope':'New isolated restore project; private HTTP network only, no public TLS claim'})
        print('Restored startup/read/write/bootstrap non-reset verification PASS')
    except Exception as error:safe_failure('Restored runtime verification',error)

if __name__=='__main__':main()
