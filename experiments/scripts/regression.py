"""Full preserved regression gate. Separate from timing workloads; no automatic retries."""
import datetime as dt
import json
import os
from pathlib import Path
import subprocess
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[2];REPORT=ROOT/'tests/reports/phase8';WORK=ROOT/'experiments/.work'

def coverage():
    root=ET.parse(ROOT/'backend/target/site/jacoco/jacoco.xml').getroot();result={}
    for label,predicate in [('domain',lambda n:'/domain' in n),('matching',lambda n:'/matching' in n)]:
        covered=missed=0
        for package in root.findall('package'):
            if predicate(package.get('name')):
                c=next((x for x in package.findall('counter') if x.get('type')=='LINE'),None)
                if c is not None:covered+=int(c.get('covered'));missed+=int(c.get('missed'))
        result[label]=covered/(covered+missed)*100
        result[label+'_lines']={'covered':covered,'missed':missed}
    return result

def backend_counts():
    result={k:0 for k in ['tests','failures','errors','skipped']}
    for folder in ['surefire-reports','failsafe-reports']:
        for p in (ROOT/'backend/target'/folder).glob('TEST-*.xml'):
            root=ET.parse(p).getroot()
            for k in result:result[k]+=int(root.get(k,0))
    return result

def main():
    REPORT.mkdir(exist_ok=True,parents=True);folder=REPORT/'regression';folder.mkdir(exist_ok=False)
    steps=[
        ('backend-clean-verify',['python3','scripts/backend.py','clean','verify'],ROOT,{}),
        ('python-demo',['python3','-m','unittest','discover','-s','tests','-p','test_demo_scripts.py','-v'],ROOT,{}),
        ('python-bootstrap',['python3','-m','unittest','discover','-s','tests','-p','test_maven_bootstrap.py','-v'],ROOT,{}),
        ('contracts',['python3','scripts/validate-contract-artifacts.py'],ROOT,{}),
        ('experiment-tests',['python3','-m','unittest','discover','-s','experiments/tests','-v'],ROOT,{}),
        ('frontend-install',['npm','ci'],ROOT/'frontend',{}),
        ('frontend-lint',['npm','run','lint'],ROOT/'frontend',{}),
        ('frontend-typecheck',['npm','run','typecheck'],ROOT/'frontend',{}),
        ('frontend-unit',['npm','test'],ROOT/'frontend',{}),
        ('frontend-build',['npm','run','build'],ROOT/'frontend',{}),
        ('frontend-types',['node','node_modules/openapi-typescript/bin/cli.js','../backend/src/main/resources/openapi/phase5.json','-o','src/api/generated/phase5.ts','--check'],ROOT/'frontend',{}),
        ('browser-public',['npm','run','test:e2e','--','e2e/public.spec.ts','--workers=1','--reporter=json'],ROOT/'frontend',{'BACKHAUL_REAL_DEMO':'0'}),
        ('browser-real-backend',['npm','run','test:e2e','--','--workers=1','--reporter=json'],ROOT/'frontend',{'BACKHAUL_REAL_DEMO':'1'})
    ]
    results=[];summary={'status':'RUNNING','started_at':dt.datetime.now(dt.timezone.utc).isoformat(),'steps':results,'retry_count':0}
    try:
        for name,command,cwd,extra in steps:
            start=dt.datetime.now(dt.timezone.utc).isoformat();env=os.environ.copy();env.update(extra)
            # Playwright fixtures read only existing private synthetic .env.demo; never print it.
            with (folder/f'{name}.txt').open('w') as log:r=subprocess.run(command,cwd=cwd,env=env,stdout=log,stderr=subprocess.STDOUT)
            results.append({'name':name,'command':command,'cwd':str(cwd.relative_to(ROOT)) or '.', 'exit_code':r.returncode,'started_at':start,'ended_at':dt.datetime.now(dt.timezone.utc).isoformat()})
            print(name+(' PASS' if r.returncode==0 else ' FAILED'),flush=True)
            if r.returncode:raise RuntimeError(name+' failed; evidence retained, no retry')
        summary['backend']=backend_counts();summary['coverage']=coverage()
        if summary['backend']!={'tests':172,'failures':0,'errors':0,'skipped':0}:raise RuntimeError('Unexpected backend test counts')
        if any(summary['coverage'][x]<80 for x in ['domain','matching']):raise RuntimeError('Coverage gate failed')
        summary['status']='PASS'
    except Exception as e:summary['status']='FAILED';summary['exception_type']=type(e).__name__;summary['error']=str(e);raise
    finally:
        summary['ended_at']=dt.datetime.now(dt.timezone.utc).isoformat();(REPORT/'regression-summary.json').write_text(json.dumps(summary,indent=2)+'\n')
