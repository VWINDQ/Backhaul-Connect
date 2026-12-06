#!/usr/bin/env python3
"""Prove approved application, existing workflows and complete Phase8 evidence remain byte-identical."""
import hashlib
import json
import subprocess
from pathlib import Path
from common import ROOT,report

BASE='be561e3328d93a8aea602ac791f88c2e5d33a128'
PREFIXES=('backend/','frontend/','experiments/','tests/reports/phase8/','tests/reports/phase8-final-verification/',
          'tests/reports/phase8-owner-acceptance/','.agents/skills/','docs/uml/')
EXACT=('.github/workflows/backend.yml','.github/workflows/frontend.yml','scripts/backend.py','scripts/bootstrap-maven.py',
       'scripts/seed-synthetic-demo.py','scripts/init-demo-env.py','compose.demo.yaml')
ALLOWED=('docs/uml/17-deployment.puml',)

def main():
    tree=subprocess.check_output(['git','ls-tree','-r','--full-tree',BASE],cwd=ROOT,text=True)
    failures=[];count=0;inventory=hashlib.sha256();allowed=[];entries=[]
    for line in tree.splitlines():
        metadata,path=line.split('\t',1);old=metadata.split()[2]
        if not (path.startswith(PREFIXES) or path in EXACT):continue
        if path in ALLOWED:allowed.append(path);continue
        if '\n' in path:raise ValueError('Unexpected baseline path delimiter')
        entries.append((path,old))
    existing=[path for path,old in entries if (ROOT/path).is_file()]
    hashes=subprocess.check_output(['git','hash-object','--stdin-paths'],input='\n'.join(existing)+'\n',cwd=ROOT,text=True).splitlines()
    actual=dict(zip(existing,hashes,strict=True))
    for path,old in entries:
        count+=1;current=actual.get(path)
        if current!=old:failures.append(path)
        inventory.update((path+'\0'+old+'\n').encode())
    data={'baseline':BASE,'protected_files_checked':count,'changed':failures,'status':'PASS' if not failures else 'FAIL',
        'inventory_sha256':inventory.hexdigest(),'explicit_deployment_diagram_exception':allowed,
        'scope':'All baseline backend/frontend/experiments/Phase8 reports/custom skills/UML except authorized17, existing workflows and bootstrap/seed scripts'}
    report('final-integrity.json',data)
    print('Protected baseline: '+str(count)+' files; '+data['status'])
    raise SystemExit(bool(failures))

if __name__=='__main__':main()
