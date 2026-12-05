"""Loopback-only owned Phase8 database/provider/HTTP evaluation. No reset or external routes."""
import base64
from concurrent.futures import ThreadPoolExecutor
import csv
import datetime as dt
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import http.cookiejar
import json
import os
from pathlib import Path
import secrets
import shutil
import socket
import subprocess
import sys
import threading
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlsplit
from urllib.request import build_opener, HTTPCookieProcessor, Request
ROOT=Path(__file__).resolve().parents[2];EXP=ROOT/'experiments';WORK=EXP/'.work';PRIVATE=WORK/'db.json'
sys.path.insert(0,str(EXP));import run as runner
IMAGE='mysql:8.4.13.1@sha256:8c233bad33d520a7aae1c1e619c3a9775f4a1ba2d463d692fada04ec7f40be00'


def private_write(path,body):
    fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
    with os.fdopen(fd,'w') as f:f.write(body)

def config():
    if PRIVATE.stat().st_mode&0o077: raise ValueError('Private config permission required')
    c=json.loads(PRIVATE.read_text())
    import re
    if c.get('marker')!='SYNTHETIC_ONLY' or not re.fullmatch(r'backhaul_bench_[a-f0-9]{12}',c['database']) or c['container']!=c['database'].replace('_','-') or c['url']!=f"jdbc:mysql://127.0.0.1:13329/{c['database']}":raise ValueError('Unsafe benchmark configuration')
    return c

def docker(*args,**kwargs): return subprocess.run(['docker',*args],check=True,text=True,capture_output=True,**kwargs)

def sql(c,query):
    # Root credential already exists only in the owned container environment; never put it in argv/output.
    return docker('exec','-i',c['container'],'sh','-c','MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql --protocol=socket -uroot --batch --raw '+c['database'],input=query).stdout

def db():
    WORK.mkdir(parents=True,exist_ok=True)
    if PRIVATE.exists():raise SystemExit('Refused existing benchmark marker. No reset/overwrite performed.')
    with socket.socket() as s:
        if s.connect_ex(('127.0.0.1',13329))==0:raise SystemExit('Benchmark port already used; refusing')
    suffix=secrets.token_hex(6);name='backhaul_bench_'+suffix
    c={'marker':'SYNTHETIC_ONLY','database':name,'container':name.replace('_','-'),'url':f'jdbc:mysql://127.0.0.1:13329/{name}','db_password':secrets.token_urlsafe(32),'root_password':secrets.token_urlsafe(32),'password':secrets.token_urlsafe(24),'quote_secret':base64.b64encode(secrets.token_bytes(48)).decode()}
    if subprocess.run(['docker','volume','inspect',c['container']+'-data'],capture_output=True).returncode==0:raise SystemExit('Refused existing volume')
    private_write(PRIVATE,json.dumps(c));envfile=WORK/'mysql.env'
    private_write(envfile,f"MYSQL_DATABASE={name}\nMYSQL_USER=phase8_app\nMYSQL_PASSWORD={c['db_password']}\nMYSQL_ROOT_PASSWORD={c['root_password']}\nTZ=UTC\n")
    docker('run','-d','--name',c['container'],'--env-file',str(envfile),'-p','127.0.0.1:13329:3306','-v',c['container']+'-data:/var/lib/mysql',IMAGE,'--default-time-zone=+00:00','--character-set-server=utf8mb4','--collation-server=utf8mb4_bin','--performance-schema=ON','--slow-query-log=ON','--long-query-time=0.05','--log-output=TABLE')
    for _ in range(120):
        try:sql(c,'SELECT 1;');break
        except subprocess.CalledProcessError:time.sleep(1) # Explicit startup readiness poll, never test retry.
    else:raise RuntimeError('Owned MySQL did not become ready; marker retained')
    cp=runner.compile_java();env={k:v for k,v in os.environ.items() if not k.startswith(('BACKHAUL_','MYSQL_','SPRING_','SERVER_','P8_'))}
    env.update(P8_MARKER='SYNTHETIC_ONLY',P8_DB_URL=c['url'],P8_DB_PASSWORD=c['db_password'],P8_PASSWORD=c['password'],P8_QUOTE_SECRET=c['quote_secret'])
    log=WORK/'seed.log'
    with log.open('w') as f: result=subprocess.run([str(runner.JAVA_HOME/'bin/java'),'-Xms512m','-Xmx2048m','-cp',cp,'evaluation.BenchmarkSeed'],env=env,stdout=f,stderr=subprocess.STDOUT,cwd=ROOT)
    if result.returncode:raise RuntimeError('Seed failed; private diagnostic log retained, no reset/retry')
    manifest=next((line.split('=',1)[1] for line in log.read_text().splitlines() if line.startswith('P8_MANIFEST=')),None)
    if not manifest:raise RuntimeError('Missing seed manifest')
    (WORK/'seed-manifest.json').write_text(manifest+'\n')
    print('Created fresh isolated MySQL; synthetic1000 trips/2000 requests. Private credentials not printed.')


class Provider(BaseHTTPRequestHandler):
    events=[];lock=threading.Lock();mode='normal'
    def log_message(self,*args):pass
    def do_GET(self):
        start=time.perf_counter_ns();coords=urlsplit(self.path).path.rsplit('/',1)[-1].split(';')
        points=[[float(v) for v in p.split(',')] for p in coords]
        time.sleep(0.001) # Frozen controlled service delay; not test synchronization.
        count=len(points);distance=100000 if count==2 else 105000
        fractions=[1] if count==2 else [.1,.5,.4]
        body=json.dumps({'code':'Ok','data_version':'SYNTHETIC_PHASE8_NOT_OSRM','waypoints':[{'location':p} for p in points],'routes':[{'distance':distance,'duration':distance*.06,'legs':[{'distance':distance*f,'duration':distance*.06*f} for f in fractions],'geometry':{'type':'LineString','coordinates':points}}]},separators=(',',':')).encode()
        if self.mode=='malformed':body=b'{"code":"not valid route"}'
        self.send_response(200);self.send_header('Content-Type','application/json');self.send_header('Content-Length',str(len(body)));self.end_headers();self.wfile.write(body)
        with self.lock:self.events.append({'status':200,'bytes':len(body),'elapsed_ms':(time.perf_counter_ns()-start)/1e6,'waypoints':count,'mode':self.mode})

class Client:
    auth_lock=threading.Lock()
    next_auth=0.0
    def __init__(self,alias,password,records,lock):
        self.alias=alias;self.password=password;self.records=records;self.lock=lock;self.opener=build_opener(HTTPCookieProcessor(http.cookiejar.CookieJar()));self.csrf=None;self.next_match=0
    def call(self,method,path,body=None,scenario='setup',level=1,expected=None,record=True):
        if path=='/api/v1/auth/login':
            with Client.auth_lock:
                delay=Client.next_auth-time.monotonic()
                if delay>0:time.sleep(delay)
                Client.next_auth=time.monotonic()+1.1
        if '/matches' in path:
            wait=self.next_match-time.monotonic()
            if wait>0:time.sleep(wait)
            self.next_match=time.monotonic()+5.1
        if '/impact' in path:
            path=path.split('?')[0]+'?from=2026-01-01T00:00:00Z&to='+(dt.datetime.now(dt.timezone.utc)-dt.timedelta(seconds=1)).isoformat().replace('+00:00','Z')
        headers={'Accept':'application/json'}
        if body is not None:headers['Content-Type']='application/json'
        if method!='GET' and self.csrf:headers[self.csrf['headerName']]=self.csrf['token']
        request=Request('http://127.0.0.1:8084'+path,data=None if body is None else json.dumps(body).encode(),headers=headers,method=method)
        start=time.perf_counter_ns();code=None;trace=None;size=0
        try:
            with self.opener.open(request,timeout=180) as response:status=response.status;raw=response.read();trace=response.headers.get('X-Trace-Id')
            size=len(raw);data=json.loads(raw) if raw else None
        except HTTPError as error:
            status=error.code;raw=error.read();size=len(raw)
            try:data=json.loads(raw);code=data.get('error',{}).get('code') if isinstance(data.get('error'),dict) else data.get('code');trace=data.get('traceId')
            except (ValueError,AttributeError):data=None;code='NON_JSON_ERROR'
        except (URLError,TimeoutError):status=0;data=None;code='NETWORK_ERROR'
        elapsed=(time.perf_counter_ns()-start)/1e6
        if record:
            import re
            endpoint=re.sub(r'/\d+(?=/|$)','/{id}',urlsplit(path).path)
            row={'scenario':scenario,'level':level,'user_alias':self.alias,'endpoint':endpoint,'method':method,'status':status,'error_code':code,'elapsed_ms':elapsed,'trace_id':trace,'response_bytes':size}
            with self.lock:self.records.append(row)
        if expected is not None and status!=expected:raise RuntimeError(f'HTTP {method} {endpoint if record else path} {status}, expected {expected}; sanitized code={code}')
        return data
    def login(self,scenario='setup',record=True):
        self.csrf=self.call('GET','/api/v1/auth/csrf',record=False)
        result=self.call('POST','/api/v1/auth/login',{'email':self.alias+'@phase8.example.invalid','password':self.password},scenario=scenario,expected=200,record=record)
        # Single-flight sequential initialization AFTER authenticated session rotation.
        self.csrf=self.call('GET','/api/v1/auth/csrf',record=False)
        return result
    def matching(self,request_id,scenario,level=1):
        return self.call('GET',f'/api/v1/requests/{request_id}/matches',scenario=scenario,level=level,expected=200)


def dump_csv(path,rows,fields=None):
    if not rows and not fields:return
    with path.open('w',newline='') as f:
        writer=csv.DictWriter(f,fieldnames=fields or list(rows[0]),lineterminator='\n');writer.writeheader();writer.writerows(rows)


def snapshot(c,label):
    checks={
      'nonnegative_capacity':'SELECT COUNT(*) FROM backhaul_trips WHERE remaining_weight_kg<0 OR remaining_volume_m3<0 OR remaining_weight_kg>advertised_weight_kg OR remaining_volume_m3>advertised_volume_m3',
      'duplicate_active_request':"SELECT COUNT(*) FROM (SELECT request_id FROM bookings WHERE status IN ('PENDING','ACCEPTED','PICKED_UP','IN_TRANSIT') GROUP BY request_id HAVING COUNT(*)>1) q",
      'duplicate_confirmed_trip':"SELECT COUNT(*) FROM (SELECT trip_id FROM bookings WHERE status IN ('ACCEPTED','PICKED_UP','IN_TRANSIT') GROUP BY trip_id HAVING COUNT(*)>1) q",
      'open_capacity_restored':"SELECT COUNT(*) FROM backhaul_trips WHERE status='OPEN' AND (remaining_weight_kg<>advertised_weight_kg OR remaining_volume_m3<>advertised_volume_m3)",
      'active_admin':"SELECT IF(COUNT(*)>=1,0,1) FROM users WHERE role='ADMINISTRATOR' AND status='ACTIVE'",
      'fk_orphans':'SELECT COUNT(*) FROM bookings b LEFT JOIN backhaul_trips t ON t.id=b.trip_id LEFT JOIN shipment_requests r ON r.id=b.request_id WHERE t.id IS NULL OR r.id IS NULL',
      'missing_audit':'SELECT COUNT(*) FROM bookings b WHERE NOT EXISTS (SELECT 1 FROM booking_status_events e WHERE e.booking_id=b.id)',
      'reserved_state_capacity':"SELECT COUNT(*) FROM backhaul_trips t JOIN bookings b ON b.trip_id=t.id WHERE b.status IN ('ACCEPTED','PICKED_UP','IN_TRANSIT') AND (t.remaining_weight_kg+b.cargo_weight_snapshot_kg<>t.advertised_weight_kg OR t.remaining_volume_m3+b.cargo_volume_snapshot_m3<>t.advertised_volume_m3)"
    }
    return [{'phase':label,'check':k,'violations':int(sql(c,q).splitlines()[-1]),'expected':0,'timestamp':dt.datetime.now(dt.timezone.utc).isoformat()} for k,q in checks.items()]


def load(run_id,scenario_set="all"):
    if not run_id:raise SystemExit('--run-id required')
    c=config();out,meta=runner.start_result('load',run_id);records=[];lock=threading.Lock();integrity=[];searches=[];backend=None;provider=None
    meta.update(scenario_set=scenario_set,completed_prior_scenarios='http-v3:login/20/100/500 retained; 1000 partial finding preserved',replaces_failed_run='http-v1 auth pacing; http-v2 explicitly aborted for preidentified diagnostic-column bug; both preserved',auth_interarrival_seconds=1.1,provider_delay_ms=1,provider_concurrency=4,provider_minimum_interval_ms=0,provider_retries=0,jvm_flags=['-Xms512m','-Xmx2048m'],arrival_policy='250ms think time; matching >=5.1s per actor between arrivals; no retries',http_limitations='client wall includes parsing; localhost shared hardware; external LIVE capacity not verified')
    try:
        shutil.copyfile(WORK/'seed-manifest.json',out/'seed-manifest.json')
        (out/'database-before.tsv').write_text(sql(c,"SELECT 'trips' metric,COUNT(*) n FROM backhaul_trips UNION ALL SELECT 'requests',COUNT(*) FROM shipment_requests; SELECT VERSION(); SELECT role,status,COUNT(*) FROM users GROUP BY role,status; SELECT status,COUNT(*) FROM backhaul_trips GROUP BY status; SELECT status,COUNT(*) FROM shipment_requests GROUP BY status; SELECT @@transaction_isolation,@@innodb_buffer_pool_size,@@max_connections; SELECT SUM(data_length+index_length) storage_bytes FROM information_schema.tables WHERE table_schema=DATABASE();"))
        integrity+=snapshot(c,'before')
        (out/'explain.tsv').write_text(sql(c,"EXPLAIN SELECT * FROM backhaul_trips WHERE status='OPEN' AND departure_at>UTC_TIMESTAMP(6) AND remaining_weight_kg>=800 AND remaining_volume_m3>=1; EXPLAIN SELECT * FROM shipment_requests WHERE shipper_id=2 ORDER BY id DESC LIMIT 20;"))
        provider=ThreadingHTTPServer(('127.0.0.1',8096),Provider);threading.Thread(target=provider.serve_forever,daemon=True).start()
        env={k:v for k,v in os.environ.items() if not k.startswith(('BACKHAUL_','MYSQL_','SPRING_','SERVER_'))}
        env.update(BACKHAUL_DB_URL=c['url']+'?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true',MYSQL_USER='phase8_app',MYSQL_PASSWORD=c['db_password'],BACKHAUL_QUOTE_SECRET=c['quote_secret'],BACKHAUL_ROUTING_MODE='LIVE',BACKHAUL_ROUTING_BASE_URL='http://127.0.0.1:8096',SERVER_PORT='8084',SERVER_ADDRESS='127.0.0.1',BACKHAUL_ROUTING_CONCURRENCY='4',BACKHAUL_ROUTING_MINIMUM_INTERVAL_MS='0',BACKHAUL_ROUTING_RETRIES='0')
        jar=WORK/'phase8-backend.jar';shutil.copyfile(ROOT/'backend/target/backend-0.0.1.jar',jar)
        with (WORK/f'backend-{run_id}.log').open('w') as log:
            backend=subprocess.Popen([str(runner.JAVA_HOME/'bin/java'),'-Xms512m','-Xmx2048m','-jar',str(jar)],cwd=ROOT,env=env,stdout=log,stderr=subprocess.STDOUT)
        monitor=[];stop=threading.Event()
        def sample():
            while not stop.wait(1):
                p=subprocess.run(['ps','-p',str(backend.pid),'-o','%cpu=,rss='],capture_output=True,text=True)
                if p.returncode==0:monitor.append({'utc':dt.datetime.now(dt.timezone.utc).isoformat(),'java_cpu_percent':p.stdout.strip().split()[0],'java_rss_kib':p.stdout.strip().split()[1]})
        threading.Thread(target=sample,daemon=True).start()
        probe=Client('probe',c['password'],records,lock)
        for _ in range(90):
            if backend.poll() is not None:raise RuntimeError('Benchmark backend exited; private log retained')
            result=probe.call('GET','/api/v1/health',record=False)
            if result and result.get('status')=='UP':break
            time.sleep(1)
        else:raise RuntimeError('Benchmark backend not ready')
        shippers=[Client('shipper'+str(i),c['password'],records,lock) for i in range(20)];carriers=[Client('carrier'+str(i),c['password'],records,lock) for i in range(20)];admin=Client('admin',c['password'],records,lock)
        for client in shippers+carriers+[admin]:client.login(record=False)
        # Independent login/BCrypt observations; setup and post-login token initialization excluded.
        if scenario_set=='all':
            for i in range(110):Client('shipper'+str(i%20),c['password'],records,lock).login(scenario='login-warmup' if i<10 else 'login')
        for group,count in enumerate([20,100,500,1000]):
            if scenario_set=='remaining-after-http-v3' and count!=1000:continue
            for i in range(110):
                user=shippers[i%20];rid=group*20+i%20+1;start_calls=len(Provider.events)
                answer=user.matching(rid,f'matching-{count}-'+('warmup' if i<10 else 'measured'))
                attempts=len(Provider.events)-start_calls
                items=answer.get('items',[])
                searches.append({'scenario':count,'warmup':i<10,'user_alias':user.alias,'request_id':rid,'evaluated_count':answer.get('evaluatedCount'),'eligible_count':answer.get('eligibleCount'),'routing_unavailable_count':answer.get('routingUnavailableCount'),'partial':answer.get('partial'),'route_http_attempts':attempts,'returned_items':len(items),'expected_prefiltered_candidates':count,'note':'evaluatedCount is prefilter population; actual routed comparisons=attempts/2'})
                # Partial/unavailable outcomes are valid research observations, never silently retried or accepted as full results.
                unavailable=answer.get('routingUnavailableCount',0)
                if len(items)!=count and not (answer.get('partial') and len(items)+unavailable==count):raise RuntimeError('Unexplained candidate completeness mismatch; output retained')
                if not unavailable and attempts!=count*2:raise RuntimeError('Provider attempt count mismatch without reported unavailable; output retained')
            dump_csv(out/'http.csv',records);dump_csv(out/'searches.csv',searches);dump_csv(out/'provider.csv',Provider.events)
            print(f'Complete HTTP matching {count} candidates x100 recorded +10 warmup',flush=True)
        # Acquire one authoritative quote for booking/read setup; no payload is logged.
        quote=shippers[0].call('GET','/api/v1/requests/81/matches/1/route',expected=200,record=False)
        booking=shippers[0].call('POST','/api/v1/bookings',{'requestId':'81','tripId':'1','quoteToken':quote['quoteToken']},expected=201,record=False)
        booking_id=booking['id']
        endpoints=[(probe,'/api/v1/health'),(shippers[0],'/api/v1/me'),(carriers[0],'/api/v1/vehicles'),(carriers[0],'/api/v1/vehicles/1'),(carriers[0],'/api/v1/trips'),(carriers[0],'/api/v1/trips/1'),(shippers[0],'/api/v1/requests'),(shippers[0],'/api/v1/requests/81'),(shippers[0],'/api/v1/bookings'),(shippers[0],f'/api/v1/bookings/{booking_id}'),(shippers[0],f'/api/v1/bookings/{booking_id}/history'),(shippers[0],'/api/v1/impact/me'),(admin,'/api/v1/admin/users'),(admin,'/api/v1/admin/impact')]
        for client,path in endpoints:
            for i in range(110):client.call('GET',path,scenario='rest-warmup' if i<10 else 'rest',expected=200)
        # Valid profile updates, independent mutable row versions, measured separately from reads/login.
        me=shippers[0].call('GET','/api/v1/me',expected=200,record=False)
        for i in range(110):me=shippers[0].call('PATCH','/api/v1/me',{'rowVersion':me['rowVersion'],'name':f'SYNTHETIC P8 Edit {i}'},scenario='write-warmup' if i<10 else 'write',expected=200)
        departure=json.loads((WORK/'seed-manifest.json').read_text())['departure_at']
        start=dt.datetime.fromisoformat(departure.replace('Z','+00:00'))
        def ts(hours):return (start+dt.timedelta(hours=hours)).isoformat().replace('+00:00','Z')
        location=lambda label,lat,lon:{'label':'SYNTHETIC '+label,'latitude':lat,'longitude':lon}
        capacity=lambda w,v:{'weightKg':w,'volumeM3':v}
        def journey(i,level,repetition):
            shipper=shippers[i];carrier=carriers[i]
            vehicle=carrier.call('POST','/api/v1/vehicles',{'licensePlate':f'P8-{run_id}-L{level}-{i}-{repetition}','vehicleType':'TRUCK','maximumCapacity':capacity('3000','20'),'supportedCargo':['GENERAL']},scenario='normal-load',level=level,expected=201)
            trip=carrier.call('POST','/api/v1/trips',{'vehicleId':vehicle['id'],'origin':location('Origin','18.7','99'),'destination':location('Destination','13.7','100.5'),'departureAt':ts(0),'latestArrivalAt':ts(14),'advertisedCapacity':capacity('600','3'),'maxDetourKm':'50','basePriceThb':'100','detourRateThbPerKm':'10'},scenario='normal-load',level=level,expected=201)
            request=shipper.call('POST','/api/v1/requests',{'cargo':{'name':'SYNTHETIC load','category':'GENERAL','capacity':capacity('300','1'),'requiresTemperatureControl':False,'isHazardous':False},'pickup':location('Pickup','18.5','99.1'),'dropoff':location('Dropoff','13.8','100.6'),'earliestPickupAt':ts(0),'latestPickupAt':ts(3),'deliveryDeadlineAt':ts(13),'budgetThb':'2500','maxDetourKm':'50'},scenario='normal-load',level=level,expected=201)
            shipper.call('PATCH',f"/api/v1/requests/{request['id']}",{'rowVersion':request['rowVersion'],'budgetThb':'2501'},scenario='normal-load',level=level,expected=200)
            time.sleep(.25)
            for a in ['DISTANCE','COST','BALANCED']:
                quote=shipper.call('GET',f"/api/v1/requests/{request['id']}/matches/{trip['id']}/route?strategy={a}",scenario='normal-load',level=level,expected=200)
            b=shipper.call('POST','/api/v1/bookings',{'requestId':request['id'],'tripId':trip['id'],'quoteToken':quote['quoteToken']},scenario='normal-load',level=level,expected=201)
            carrier.call('POST',f"/api/v1/bookings/{b['id']}/accept",{},scenario='normal-load',level=level,expected=200)
            for action in ['pickup','start-delivery','deliver']:carrier.call('POST',f"/api/v1/bookings/{b['id']}/{action}",{},scenario='normal-load',level=level,expected=200)
            shipper.call('GET',f"/api/v1/bookings/{b['id']}/history",scenario='normal-load',level=level,expected=200)
            shipper.call('GET','/api/v1/impact/me',scenario='normal-load',level=level,expected=200)
            carrier.call('GET','/api/v1/trips',scenario='normal-load',level=level,expected=200)
        levels=[]
        for level in [1,5,10,20]:
            integrity+=snapshot(c,f'before-{level}')
            barrier=threading.Barrier(level)
            def worker(i):
                barrier.wait()
                for repetition in range(7 if level==1 else 2 if level==5 else 1):journey(i,level,repetition)
            started=time.perf_counter()
            with ThreadPoolExecutor(max_workers=level) as pool:list(pool.map(worker,range(level)))
            levels.append({'level':level,'independent_clients':level,'independent_accounts':level*2,'elapsed_seconds':time.perf_counter()-started,'status':'COMPLETE'})
            integrity+=snapshot(c,f'after-{level}')
            print(f'Independent workload level{level} complete',flush=True)
        # Intentional lifecycle contention and cancel/release are separate from normal denominator.
        carriers[0].call('POST',f'/api/v1/bookings/{booking_id}/accept',{},scenario='contention',expected=200)
        shippers[0].call('POST',f'/api/v1/bookings/{booking_id}/cancel',{},scenario='contention',expected=200)
        shippers[0].call('POST',f'/api/v1/bookings/{booking_id}/cancel',{},scenario='contention',expected=409)
        Provider.mode='malformed'
        shippers[0].call('GET','/api/v1/requests/81/matches/1/route',scenario='provider-malformed',expected=503)
        Provider.mode='normal'
        integrity+=snapshot(c,'final')
        dump_csv(out/'load-levels.csv',levels)
        (out/'database-after.tsv').write_text(sql(c,"SELECT status,COUNT(*) FROM backhaul_trips GROUP BY status; SELECT status,COUNT(*) FROM shipment_requests GROUP BY status; SELECT status,COUNT(*) FROM bookings GROUP BY status; SELECT event_name,COUNT_STAR,SUM_TIMER_WAIT FROM performance_schema.events_waits_summary_global_by_event_name WHERE event_name LIKE '%lock%' ORDER BY SUM_TIMER_WAIT DESC LIMIT 10; SELECT DIGEST_TEXT,COUNT_STAR,SUM_TIMER_WAIT,SUM_ROWS_EXAMINED,SUM_ROWS_SENT FROM performance_schema.events_statements_summary_by_digest WHERE SCHEMA_NAME=DATABASE() ORDER BY SUM_TIMER_WAIT DESC LIMIT 20; SHOW GLOBAL STATUS WHERE Variable_name IN ('Threads_connected','Threads_running','Innodb_deadlocks','Innodb_row_lock_waits','Innodb_row_lock_time','Questions','Slow_queries');"))
        (out/'gc-heap.txt').write_text(subprocess.check_output([str(runner.JAVA_HOME/'bin/jcmd'),str(backend.pid),'GC.heap_info'],text=True))
        dump_csv(out/'load-levels.csv',levels);meta['status']='COMPLETE'
    except BaseException as error:
        meta['status']='ABORTED' if isinstance(error,KeyboardInterrupt) else 'FAILED';meta['exception_type']=type(error).__name__;meta['sanitized_error']=str(error)[:400];raise
    finally:
        if 'stop' in locals():stop.set();dump_csv(out/'resources.csv',monitor)
        dump_csv(out/'http.csv',records);dump_csv(out/'searches.csv',searches);dump_csv(out/'integrity.csv',integrity);dump_csv(out/'provider.csv',Provider.events)
        meta['ended_at']=dt.datetime.now(dt.timezone.utc).isoformat();(out/'run.json').write_text(json.dumps(meta,indent=2)+'\n')
        if backend:backend.terminate();backend.wait(timeout=30)
        if provider:provider.shutdown();provider.server_close()
        print('Private credentials/cookies/quotes excluded; owned backend/provider stopped; MySQL volume retained.')


def fixture(run_id):
    if not run_id:raise SystemExit('--run-id required')
    c=config();out,meta=runner.start_result('fixture',run_id);meta['route_provenance']='APPLICATION_FINITE_FIXTURE_NOT_EXTERNAL_LIVE';records=[];searches=[];lock=threading.Lock();backend=None
    try:
        env={k:v for k,v in os.environ.items() if not k.startswith(('BACKHAUL_','MYSQL_','SPRING_','SERVER_'))}
        env.update(BACKHAUL_DB_URL=c['url']+'?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true',MYSQL_USER='phase8_app',MYSQL_PASSWORD=c['db_password'],BACKHAUL_QUOTE_SECRET=c['quote_secret'],BACKHAUL_ROUTING_MODE='FIXTURE',SERVER_PORT='8084',SERVER_ADDRESS='127.0.0.1')
        jar=WORK/'phase8-backend.jar'
        with (WORK/f'backend-{run_id}.log').open('w') as log:backend=subprocess.Popen([str(runner.JAVA_HOME/'bin/java'),'-Xms512m','-Xmx2048m','-jar',str(jar)],cwd=ROOT,env=env,stdout=log,stderr=subprocess.STDOUT)
        probe=Client('probe',c['password'],records,lock)
        for _ in range(90):
            if backend.poll() is not None:raise RuntimeError('Owned fixture backend exited')
            data=probe.call('GET','/api/v1/health',record=False)
            if data and data.get('status')=='UP':break
            time.sleep(1)
        else:raise RuntimeError('Owned fixture backend not ready')
        clients=[Client('shipper'+str(i),c['password'],records,lock) for i in range(20)]
        for cl in clients:cl.login(record=False)
        for i in range(110):
            answer=clients[i%20].matching(i%20+1,'fixture-matching-20-'+('warmup' if i<10 else 'measured'))
            if answer['sourceKinds']!=['FIXTURE'] or answer['eligibleCount']!=20 or answer['partial']:raise RuntimeError('Unexpected finite FIXTURE completeness')
            searches.append({'iteration':i,'warmup':i<10,'eligible_count':answer['eligibleCount'],'evaluated_count':answer['evaluatedCount'],'source_kind':'FIXTURE','route_provider_http_calls':0})
        # Separate intentional shared-resource race; never pooled with normal-load/latency outcomes.
        carrier_a=Client('carrier0',c['password'],records,lock);carrier_b=Client('carrier0',c['password'],records,lock)
        administrator=Client('admin',c['password'],records,lock)
        for cl in [carrier_a,carrier_b,administrator]:cl.login(record=False)
        booking_ids=[]
        for rid in ['81','101']:
            quote=clients[0].call('GET',f'/api/v1/requests/{rid}/matches/1/route',scenario='guard-contention',expected=200)
            b=clients[0].call('POST','/api/v1/bookings',{'requestId':rid,'tripId':'1','quoteToken':quote['quoteToken']},scenario='guard-contention',expected=201);booking_ids.append(b['id'])
        barrier=threading.Barrier(2)
        def accept(pair):
            cl,bid=pair;barrier.wait();return cl.call('POST',f'/api/v1/bookings/{bid}/accept',{},scenario='guard-contention')
        before=len(records)
        with ThreadPoolExecutor(max_workers=2) as pool:outcomes=list(pool.map(accept,zip([carrier_a,carrier_b],booking_ids)))
        statuses=sorted(r['status'] for r in records[before:])
        if statuses!=[200,409]:raise RuntimeError('Concurrent shared-trip accept did not preserve one winner/one conflict')
        winner=next(b for b in outcomes if b.get('status')=='ACCEPTED')
        clients[0].call('POST',f"/api/v1/bookings/{winner['id']}/cancel",{},scenario='guard-contention',expected=200)
        clients[0].call('POST',f"/api/v1/bookings/{winner['id']}/cancel",{},scenario='guard-contention',expected=409)
        trip=carrier_a.call('GET','/api/v1/trips/1',scenario='guard-contention',expected=200)
        if trip['remainingCapacity']!=trip['advertisedCapacity']:raise RuntimeError('Cancellation failed exact capacity restoration')
        admin_id=json.loads((WORK/'seed-manifest.json').read_text())['administrator_id']
        administrator.call('POST',f'/api/v1/admin/users/{admin_id}/suspend',{},scenario='admin-safety',expected=409)
        dump_csv(out/'integrity.csv',snapshot(c,'after-explicit-contention'))
        import importlib.util
        spec=importlib.util.spec_from_file_location('pagination_audit',EXP/'scripts/pagination_audit.py');pagination=importlib.util.module_from_spec(spec);spec.loader.exec_module(pagination)
        from types import SimpleNamespace
        pagination.verify(SimpleNamespace(sql=sql),c,carrier_a,clients[0],administrator,out)
        meta['explicit_contention']={'accept_statuses':statuses,'exact_capacity_restoration':True,'repeat_cancel_status':409,'self_suspension_status':409,'auth':'two independently initialized real sessions for authorized carrier; real Spring filters/write guard'}
        meta['status']='COMPLETE'
    except BaseException as error:meta['status']='ABORTED' if isinstance(error,KeyboardInterrupt) else 'FAILED';meta['exception_type']=type(error).__name__;meta['sanitized_error']=str(error)[:300];raise
    finally:
        dump_csv(out/'http.csv',records);dump_csv(out/'searches.csv',searches);meta['ended_at']=dt.datetime.now(dt.timezone.utc).isoformat();(out/'run.json').write_text(json.dumps(meta,indent=2)+'\n')
        if backend:backend.terminate();backend.wait(timeout=30)
    print('Supplementary finite application FIXTURE110 searches complete; backend stopped; no external provider.')


def main(command,run_id,scenario_set="all"):
    if command=='db':return db()
    if command=='fixture':return fixture(run_id)
    return load(run_id,scenario_set)
