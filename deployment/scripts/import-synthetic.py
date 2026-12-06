#!/usr/bin/env python3
"""Import only a freshly generated SYNTHETIC_ONLY local demo into an empty Phase9 target."""
import argparse
import importlib.util
import json
from pathlib import Path
import re
import time
from common import DEFAULT_ENV,ROOT,WORK,private_write,read_env,report,run,safe_failure,sql


def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--source-env',type=Path,required=True)
    p.add_argument('--target-env',type=Path,default=DEFAULT_ENV);p.add_argument('--confirm-fresh-synthetic',action='store_true');a=p.parse_args()
    if not a.confirm_fresh_synthetic:p.error('Explicit fresh synthetic confirmation required')
    try:
        spec=importlib.util.spec_from_file_location('seed',ROOT/'scripts/seed-synthetic-demo.py');seed=importlib.util.module_from_spec(spec);spec.loader.exec_module(seed)
        source=seed.read_demo_environment(a.source_env);target=read_env(a.target_env)
        if source.get('BACKHAUL_DEMO_SEED')!='SYNTHETIC_ONLY' or not re.fullmatch(r'backhaul_demo_[a-f0-9]{8}',source.get('BACKHAUL_DEMO_DB_NAME','')):raise ValueError('Fresh dedicated source required')
        if source['BACKHAUL_DEMO_DB_NAME']==target['MYSQL_DATABASE']:raise ValueError('Source and target must differ')
        if sql('SHOW TABLES;',a.target_env).strip():raise ValueError('Nonempty target refused')
        command=['docker','compose','--env-file',str(a.source_env.resolve()),'-f',str(ROOT/'compose.demo.yaml'),'exec','-T','mysql','sh','-c',
            'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump --protocol=socket -uroot --single-transaction --quick --no-tablespaces --set-gtid-purged=OFF --skip-add-drop-table --hex-blob '+source['BACKHAUL_DEMO_DB_NAME']]
        started=time.monotonic();dump=run(command).stdout
        if re.search(r'^\s*(?:CREATE\s+DATABASE|USE\s|DROP\s)',dump,re.M|re.I):raise ValueError('Unsafe source dump refused')
        sql(dump,a.target_env)
        private_write(WORK/'demo-accounts.env','# Private synthetic role accounts only. Never publish administrator credentials.\n'+'\n'.join(k+'='+v for k,v in source.items() if re.fullmatch(r'BACKHAUL_DEMO_(?:CARRIER|SHIPPER|ADMIN)_(?:EMAIL|PASSWORD|PHONE)',k))+'\n')
        report('synthetic-import.json',{'status':'PASS','provenance':'Fresh approved local SyntheticDemoSeed; no development/experiment data',
            'source_schema':source['BACKHAUL_DEMO_DB_NAME'],'target_schema':target['MYSQL_DATABASE'],'target_empty_before_import':True,
            'duration_seconds':round(time.monotonic()-started,3),'credential_isolation':'Target database/quote secrets generated independently; role accounts intentionally provisioned from new synthetic demo',
            'schedule':'Read seed manifest for actual future departure; never silently reset expired/shared data'})
        print('Fresh synthetic import PASS; private role credentials retained; values suppressed')
    except Exception as error:safe_failure('Synthetic import',error)


if __name__=='__main__':main()
