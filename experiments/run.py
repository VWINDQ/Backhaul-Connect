#!/usr/bin/env python3
"""Explicit Phase8 runner; commands never silently reset DBs or contact public routing."""
import argparse
import datetime as dt
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import shutil
import sys
ROOT=Path(__file__).resolve().parents[1]
EXP=ROOT/'experiments'
LOCAL_JDK=ROOT/'.local-tools/jdk/jdk-21.0.13.1+2/Contents/Home'
JAVA_HOME=Path(os.environ['JAVA_HOME']) if os.environ.get('JAVA_HOME') else LOCAL_JDK if LOCAL_JDK.exists() else Path(shutil.which('java') or '/JAVA21_REQUIRED/bin/java').resolve().parent.parent

def module(name):
    spec=importlib.util.spec_from_file_location(name,EXP/'scripts'/f'{name}.py'); m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m

def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
def git(*args): return subprocess.check_output(['git',*args],cwd=ROOT,text=True).strip()
def compile_java():
    path=ROOT/'backend/target/phase8-classpath.txt'
    if not path.exists(): raise SystemExit('Build first: python3 scripts/backend.py -DskipTests package dependency:build-classpath -Dmdep.outputFile=target/phase8-classpath.txt -DincludeScope=runtime')
    cp=os.pathsep.join([str(ROOT/'backend/target/classes'),path.read_text().strip()])
    target=EXP/'.work/classes';target.mkdir(parents=True,exist_ok=True)
    subprocess.run([str(JAVA_HOME/'bin/javac'),'-cp',cp,'-d',str(target),*map(str,sorted((EXP/'java').glob('*.java')))],check=True,cwd=ROOT)
    return os.pathsep.join([str(target),cp])

FROZEN_V1_CONFIG_SHA256='e9acab05ecbfb85521d01c32dc051709984d0047c82e966e17febd7bf577d288'

def start_result(kind,name):
    if sha(EXP/'config/experiment-config.json')!=FROZEN_V1_CONFIG_SHA256:
        raise SystemExit('Frozen v1 configuration changed: version design and Java harness together before measurements')
    if git('status','--porcelain','--untracked-files=normal'):
        raise SystemExit('Commit experiment source/design before final observations; working tree must be clean')
    out=EXP/'results'/name;out.mkdir(parents=True,exist_ok=False)
    meta={'kind':kind,'run_id':name,'source_commit':git('rev-parse','HEAD'),'baseline_commit':'42de829c8b47567a5f317f235b9d1891902a2b29','started_at':dt.datetime.now(dt.timezone.utc).isoformat(),'status':'RUNNING','config_sha256':sha(EXP/'config/experiment-config.json'),'environment':json.loads((EXP/'config/environment.json').read_text()),'route_provenance':'SYNTHETIC_ROUTE_METRICS' if kind!='load' else 'CONTROLLED_LOOPBACK_HTTP_NOT_EXTERNAL_LIVE'}
    (out/'run.json').write_text(json.dumps(meta,indent=2)+'\n');return out,meta

def java(cp,*args):
    result=subprocess.run([str(JAVA_HOME/'bin/java'),'-Xms512m','-Xmx2048m','-cp',cp,'evaluation.Evaluation',*map(str,args)],cwd=ROOT)
    if result.returncode: raise RuntimeError('Evaluation JVM failed; see sanitized diagnostic above')

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('command',choices=['env','generate','validate','test','algorithms','benchmark','db','load','fixture','export','analyze','charts','nfr','regression','usability']);p.add_argument('--run-id');p.add_argument('--scenario-set',choices=['all','remaining-after-http-v3'],default='all');p.add_argument('--input',type=Path);p.add_argument('--output',type=Path);a=p.parse_args()
    if a.command=='env': print((EXP/'config/environment.json').read_text());return
    if a.command=='generate': print(json.dumps({'generated':len(module('generate').generate(a.output or EXP/'data'))}));return
    if a.command=='validate': print(json.dumps(module('generate').validate(a.input or EXP/'data'),indent=2));return
    if a.command=='test':
        subprocess.run([sys.executable,'-m','unittest','discover','-s',str(EXP/'tests'),'-v'],check=True);java(compile_java(),'test');return
    if a.command in ['algorithms','benchmark']:
        if not a.run_id: raise SystemExit('--run-id required; existing output refused')
        cp=compile_java();out,meta=start_result(a.command,a.run_id)
        try:
            if a.command=='algorithms': java(cp,'allocate',a.input or EXP/'data',out)
            else:
                for fork in range(1,4): java(cp,'benchmark',fork,out/f'fork-{fork}.csv')
            meta['status']='COMPLETE'
        except Exception as error:
            meta['status']='FAILED';meta['exception_type']=type(error).__name__;raise
        finally:
            meta['ended_at']=dt.datetime.now(dt.timezone.utc).isoformat();(out/'run.json').write_text(json.dumps(meta,indent=2)+'\n')
        return
    if a.command in ['db','load','fixture']: return module('http_evaluation').main(a.command,a.run_id,a.scenario_set)
    if a.command in ['export','analyze','charts','nfr']: return module('analyze').main(a.command)
    if a.command=='usability': return module('usability').main(a.input)
    if a.command=='regression': return module('regression').main()
if __name__=='__main__': main()
