"""Review current closure exports, preserving original historical evidence byte-for-byte."""
import json
from pathlib import Path
import re
import subprocess

ROOT=Path(__file__).resolve().parents[2]
REPORT=ROOT/'tests/reports/phase8-final-verification'


def main():
    secrets=set()
    private=ROOT/'experiments/.work/db.json'
    if private.exists():
        data=json.loads(private.read_text())
        secrets.update(v for k,v in data.items() if any(x in k.lower() for x in ['password','secret']) and isinstance(v,str) and len(v)>=12)
    for filename in ['.env','.env.demo']:
        p=ROOT/filename
        if p.exists():
            for line in p.read_text().splitlines():
                key,sep,value=line.partition('=')
                value=value.strip().strip('\"\'')
                if sep and any(x in key.upper() for x in ['PASSWORD','SECRET']) and len(value)>=12:
                    secrets.add(value)
    paths=set(subprocess.check_output(['git','ls-files'],cwd=ROOT,text=True).splitlines())
    paths.update(str(p.relative_to(ROOT)) for p in REPORT.rglob('*') if p.is_file())
    for name in ['closure-http-a','closure-http-b','closure-http-diagnostic','sensitivity-trip-fixed-v1']:
        paths.update(str(p.relative_to(ROOT)) for p in (ROOT/'experiments/results'/name).rglob('*') if p.is_file())
    hits=[];historical_paths=[];current_paths=[];scanned=0
    historical_prefix=('tests/reports/phase8/history/','tests/reports/phase8/regression-20261205T022437/')
    for name in sorted(paths):
        p=ROOT/name
        if not p.is_file():continue
        raw=p.read_bytes();scanned+=1
        if any(s.encode() in raw for s in secrets):hits.append(name)
        public_scope=name.startswith(('tests/reports/phase8/','tests/reports/phase8-final-verification/','experiments/results/closure-','experiments/results/sensitivity-trip-fixed-')) or name in ['README.md','PLAN.md','PROGRESS.md','docs/11-DECISIONS.md','docs/23-PERFORMANCE-EVALUATION.md']
        if public_scope and p.suffix in ['.md','.json','.txt','.csv','.tsv']:
            text=raw.decode('utf-8',errors='replace')
            count=len(re.findall(r'/Users/[^/\s]+',text))
            if count:
                (historical_paths if name.startswith(historical_prefix) else current_paths).append({'path':name,'home_path_occurrences':count})
    result={'status':'PASS' if not hits and not current_paths else 'REVIEW_REQUIRED','files_scanned':scanned,
        'private_credential_values_checked':len(secrets),'credential_match_files':hits,
        'current_public_home_path_files':current_paths,'historical_home_path_files':historical_paths,
        'historical_action':'Original archived reports retain workstation paths in the explicitly listed old JSON/log files; no raw evidence/history rewritten. Current/new public exports use symbolic paths; Git history is not purged.',
        'private_artifacts':'db/environment credentials, backend logs and rawJFR remain ignored; no human data/real participants',
        'scope':'Exact known-secret value scan and home-path review, not proof no arbitrary confidential data exists.'}
    REPORT.mkdir(parents=True,exist_ok=True)
    (REPORT/'privacy-review.json').write_text(json.dumps(result,indent=2)+'\n')
    if hits or current_paths:raise RuntimeError('Current public path/credential review requires action; values suppressed')
    print('Current public path/known-credential review PASS; historical paths explicitly retained as evidence')


if __name__=='__main__':main()
