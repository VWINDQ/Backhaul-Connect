#!/usr/bin/env python3
"""Capture immutable tested image/config identities; never serialize Config.Env."""
from datetime import datetime,timezone
import hashlib
import json
import subprocess
from common import ROOT,WORK,DEFAULT_ENV,read_env,report,run,safe_failure,sql

def main():
    try:
        values=read_env();images={}
        for service,name in [('backend','BACKHAUL_BACKEND_IMAGE'),('proxy','BACKHAUL_PROXY_IMAGE'),('mysql','BACKHAUL_MYSQL_IMAGE')]:
            data=json.loads(run(['docker','image','inspect',values[name]]).stdout)[0]
            images[service]={'image_id':data['Id'],'repo_digests':data.get('RepoDigests',[]),'size_bytes':data['Size'],
                'os':data['Os'],'architecture':data['Architecture'],'build_source_commit':data['Config'].get('Labels',{}).get('org.opencontainers.image.revision'),
                'created':data['Created']}
        configs={str(p.relative_to(ROOT)):hashlib.sha256(p.read_bytes()).hexdigest() for group in ['deployment/config','deployment/compose','deployment/proxy','deployment/docker','deployment/mysql'] for p in (ROOT/group).rglob('*') if p.is_file()}
        report('release-manifest.json',{'recorded_at_utc':datetime.now(timezone.utc).isoformat(),
            'inventory_source_commit':run(['git','rev-parse','HEAD']).stdout.strip(),'baseline':'be561e3328d93a8aea602ac791f88c2e5d33a128',
            'target':'Dedicated synthetic ARM64 local production-container rehearsal','images':images,'config_sha256':configs,
            'migrations':sql('SELECT version,description,success FROM flyway_schema_history ORDER BY installed_rank;'),
            'image_publication':'Local Docker images only; no registry push or paid hosting','application_source_changed':False})
        # Keep the private operator configuration pinned to actual built image IDs after the inventory.
        lines=DEFAULT_ENV.read_text().splitlines()
        refs={name:images[service]['image_id'] for service,name in [('backend','BACKHAUL_BACKEND_IMAGE'),('proxy','BACKHAUL_PROXY_IMAGE'),('mysql','BACKHAUL_MYSQL_IMAGE')]}
        DEFAULT_ENV.write_text('\n'.join((key+'='+refs[key] if key in refs else line) for line in lines for key in [line.partition('=')[0]])+'\n')
        DEFAULT_ENV.chmod(0o600)
        print('Recorded immutable image IDs/source/config/migrations; pinned private operator image references')
    except Exception as error:safe_failure('Release inventory',error)

if __name__=='__main__':main()
