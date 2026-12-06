#!/usr/bin/env python3
"""Read-only manual observation of the dedicated synthetic deployment; no environment/secret output."""
from datetime import datetime,timezone
import json
from pathlib import Path
import shutil
import subprocess
from common import ROOT,WORK,compose,read_env,report,run,safe_failure,sql

def main():
    try:
        values=read_env();observations=[]
        ids=run(compose()+['ps','-q']).stdout.splitlines()
        for identifier in ids:
            info=json.loads(run(['docker','inspect',identifier]).stdout)[0]
            observations.append({'service':info['Config']['Labels']['com.docker.compose.service'],
                'image_id':info['Image'],'user':info['Config']['User'],'health':info['State'].get('Health',{}).get('Status'),
                'status':info['State']['Status'],'started_at':info['State']['StartedAt'],'restart_count':info['RestartCount'],
                'read_only_rootfs':info['HostConfig']['ReadonlyRootfs'],'cap_drop':info['HostConfig']['CapDrop'],
                'memory_limit_bytes':info['HostConfig']['Memory'],'nano_cpus':info['HostConfig']['NanoCpus'],
                'published_ports':info['NetworkSettings']['Ports']})
        stats=[json.loads(line) for line in run(['docker','stats','--no-stream','--format','{{json .}}',*ids]).stdout.splitlines()]
        connections=sql("SHOW STATUS LIKE 'Threads_connected';").splitlines()[-1].split('\t')[-1]
        disk=shutil.disk_usage(ROOT);backups=list((WORK/'backups').glob('*.enc'))
        age=None if not backups else round((datetime.now(timezone.utc).timestamp()-max(p.stat().st_mtime for p in backups))/3600,3)
        report('monitor.json',{'observed_at_utc':datetime.now(timezone.utc).isoformat(),'scope':'Local ARM64 Docker Desktop; bounded observation, no uptime/capacity claim',
            'containers':observations,'stats':stats,'database_select_one':sql('SELECT 1;').strip().endswith('1'),'database_connections':int(connections),
            'host_disk_total_bytes':disk.total,'host_disk_free_bytes':disk.free,'encrypted_backup_age_hours':age,'offsite_verified':False,
            'automatic_alerts_enabled':False,'scheduled_backup_enabled':False})
        print('Sanitized manual monitoring report written')
    except Exception as error:safe_failure('Monitoring',error)

if __name__=='__main__':main()
