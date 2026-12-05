"""Supplement actual full-search workload at1/5/10/20 independent authenticated users. Loopback only."""
import argparse
from concurrent.futures import ThreadPoolExecutor
import json
import os
from pathlib import Path
import subprocess
import sys
import threading
import time
ROOT=Path(__file__).resolve().parents[2];sys.path.insert(0,str(ROOT/'experiments'));import run as runner
sys.path.insert(0,str(ROOT/'experiments/scripts'));import http_evaluation as h

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--run-id',required=True);a=p.parse_args();c=h.config();out,meta=runner.start_result('load',a.run_id);meta.update(route_provenance='CONTROLLED_LOOPBACK_HTTP_NOT_EXTERNAL_LIVE',scope='Supplement missing actual full-search operation in20-user workload; known20postfiltercandidates from1000persistedtrips; no truncation/retries')
    records=[];lock=threading.Lock();integrity=[];levels=[];searches=[];server=backend=None
    try:
        server=h.ThreadingHTTPServer(('127.0.0.1',8096),h.Provider);threading.Thread(target=server.serve_forever,daemon=True).start()
        env={k:v for k,v in os.environ.items() if not k.startswith(('BACKHAUL_','MYSQL_','SPRING_','SERVER_')) and k not in ['JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS']}
        env.update(BACKHAUL_DB_URL=c['url']+'?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true',MYSQL_USER='phase8_app',MYSQL_PASSWORD=c['db_password'],BACKHAUL_QUOTE_SECRET=c['quote_secret'],BACKHAUL_ROUTING_MODE='LIVE',BACKHAUL_ROUTING_BASE_URL='http://127.0.0.1:8096',SERVER_PORT='8084',SERVER_ADDRESS='127.0.0.1',BACKHAUL_ROUTING_CONCURRENCY='4',BACKHAUL_ROUTING_MINIMUM_INTERVAL_MS='0',BACKHAUL_ROUTING_RETRIES='0')
        with (h.WORK/f'backend-{a.run_id}.log').open('w') as log:backend=subprocess.Popen([str(runner.JAVA_HOME/'bin/java'),'-Xms512m','-Xmx2048m','-jar',str(h.WORK/'phase8-backend.jar')],cwd=ROOT,env=env,stdout=log,stderr=subprocess.STDOUT)
        probe=h.Client('probe',c['password'],records,lock)
        for _ in range(90):
            if backend.poll() is not None:raise RuntimeError('Owned backend exited')
            r=probe.call('GET','/api/v1/health',record=False)
            if r and r.get('status')=='UP':break
            time.sleep(1)
        else:raise RuntimeError('Readiness failed')
        clients=[h.Client('shipper'+str(i),c['password'],records,lock) for i in range(20)]
        for client in clients:client.login(record=False)
        for level in [1,5,10,20]:
            integrity+=h.snapshot(c,f'search-before-{level}')
            # Align arrivals after all actors' admission pacing; barrier must release actual operations together.
            delay=max(cl.next_match for cl in clients[:level])-time.monotonic()
            if delay>0:threading.Event().wait(delay)
            barrier=threading.Barrier(level);active=0;peak=0
            def worker(i):
                nonlocal active,peak
                barrier.wait()
                with lock:active+=1;peak=max(peak,active)
                try:answer=clients[i].matching(i+1,'concurrent-full-search',level)
                finally:
                    with lock:active-=1
                row={'level':level,'user_alias':clients[i].alias,'request_id':i+1,'expected_postfilter_candidates':20,'evaluated_count':answer['evaluatedCount'],'eligible_count':answer['eligibleCount'],'routing_unavailable_count':answer['routingUnavailableCount'],'partial':answer['partial'],'returned_items':len(answer['items'])}
                with lock:searches.append(row)
                # Preserve partial outcomes; do not retry, replace, or pretend full results.
            start=time.perf_counter()
            with ThreadPoolExecutor(max_workers=level) as pool:list(pool.map(worker,range(level)))
            elapsed=time.perf_counter()-start;levels.append({'level':level,'max_simultaneous_client_operations':peak,'independent_accounts_and_sessions':level,'searches':level,'elapsed_seconds_including_pacing':elapsed,'searches_per_second':level/elapsed})
            integrity+=h.snapshot(c,f'search-after-{level}');print(f'Concurrent actual fullsearch level{level} complete',flush=True)
        meta['status']='COMPLETE'
    except BaseException as error:meta['status']='ABORTED' if isinstance(error,KeyboardInterrupt) else 'FAILED';meta['exception_type']=type(error).__name__;meta['sanitized_error']=str(error)[:300];raise
    finally:
        if backend:backend.terminate();backend.wait(timeout=30)
        if server:server.shutdown();server.server_close()
        h.dump_csv(out/'http.csv',records);h.dump_csv(out/'searches.csv',searches);h.dump_csv(out/'integrity.csv',integrity);h.dump_csv(out/'search-load-levels.csv',levels);h.dump_csv(out/'provider.csv',h.Provider.events)
        meta['provider_http_calls']=len(h.Provider.events);meta['expected_provider_calls_without_unavailability']=36*40;meta['ended_at']=h.dt.datetime.now(h.dt.timezone.utc).isoformat();(out/'run.json').write_text(json.dumps(meta,indent=2)+'\n')
if __name__=='__main__':main()
