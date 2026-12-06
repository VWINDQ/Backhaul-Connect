#!/usr/bin/env python3
"""Create exclusive private Phase9 rehearsal credentials; never alter existing environments."""
import argparse
import base64
from pathlib import Path
import secrets
import subprocess
from common import ROOT,WORK,private_write


def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--output',type=Path,default=WORK/'deployment.env');a=p.parse_args()
    if a.output.exists():raise SystemExit('Refused existing environment; no overwrite')
    suffix=secrets.token_hex(4)
    values={'BACKHAUL_DEPLOY_MARKER':'SYNTHETIC_PHASE9','BACKHAUL_DEPLOY_PROJECT':'backhaul-phase9-'+suffix,
        'MYSQL_DATABASE':'backhaul_demo_'+suffix,'MYSQL_USER':'backhaul_app','MYSQL_PASSWORD':secrets.token_urlsafe(36),
        'MYSQL_ROOT_PASSWORD':secrets.token_urlsafe(36),'BACKHAUL_MIGRATION_USER':'backhaul_migration','BACKHAUL_MIGRATION_PASSWORD':secrets.token_urlsafe(36),
        'BACKHAUL_QUOTE_SECRET':base64.b64encode(secrets.token_bytes(48)).decode(),'BACKHAUL_COOKIE_SECURE':'true',
        'BACKHAUL_ROUTING_MODE':'FIXTURE','BACKHAUL_ROUTING_BASE_URL':'','BACKHAUL_PUBLIC_HOST':'localhost',
        'BACKHAUL_BIND_ADDRESS':'127.0.0.1','BACKHAUL_HTTP_PORT':'8089','BACKHAUL_HTTPS_PORT':'9443',
        'BACKHAUL_BACKEND_IMAGE':'backhaul/backend:phase9-local','BACKHAUL_PROXY_IMAGE':'backhaul/proxy:phase9-local',
        'BACKHAUL_MYSQL_IMAGE':'backhaul/mysql:phase9-local'}
    private_write(a.output,'# Private synthetic academic deployment; no real data or public default credentials.\n'+'\n'.join(f'{k}={v}' for k,v in values.items())+'\n')
    private_write(a.output.with_suffix('.backup-key'),secrets.token_urlsafe(64)+'\n')
    print('Created exclusive0600 private deployment environment/backup key; secret values suppressed')


if __name__=='__main__':main()
