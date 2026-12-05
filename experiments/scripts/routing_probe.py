"""Bounded separate routing-adapter diagnostic, controlled loopback only; never public routing."""
import argparse
import json
from pathlib import Path
import subprocess
import sys
import threading
ROOT=Path(__file__).resolve().parents[2];sys.path.insert(0,str(ROOT/'experiments'));import run as runner
sys.path.insert(0,str(ROOT/'experiments/scripts'));import http_evaluation as h

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--run-id',required=True);p.add_argument('--comparisons',type=int,default=5000,choices=range(1,10001));a=p.parse_args()
    cp=runner.compile_java();out,meta=runner.start_result('routing-diagnostic',a.run_id);meta['route_provenance']='CONTROLLED_LOOPBACK_HTTP_NOT_EXTERNAL_LIVE';meta['scope']='JFR exception diagnostic, not primary/NFR timing';server=None
    try:
        server=h.ThreadingHTTPServer(('127.0.0.1',8096),h.Provider);threading.Thread(target=server.serve_forever,daemon=True).start()
        result=subprocess.run([str(runner.JAVA_HOME/'bin/java'),'-Xms512m','-Xmx2048m','-cp',cp,'evaluation.RoutingProbe',str(a.comparisons),str(out),str(h.WORK/f'{a.run_id}.jfr')],cwd=ROOT)
        if result.returncode:raise RuntimeError('Routing diagnostic JVM failed; no retry')
        summary=json.loads((out/'probe-summary.json').read_text());meta['status']='COMPLETE';meta['findings']=summary
        print(json.dumps(summary,indent=2))
    except BaseException as error:meta['status']='ABORTED' if isinstance(error,KeyboardInterrupt) else 'FAILED';meta['exception_type']=type(error).__name__;raise
    finally:
        h.dump_csv(out/'provider.csv',h.Provider.events);meta['ended_at']=h.dt.datetime.now(h.dt.timezone.utc).isoformat();(out/'run.json').write_text(json.dumps(meta,indent=2)+'\n')
        if server:server.shutdown();server.server_close()
if __name__=='__main__':main()
