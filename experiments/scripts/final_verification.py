"""P8-001 follow-up: fixed, predeclared complete-search cohorts on owned loopback infrastructure.

No production edits, fault injection in measurement cohorts, request retries or evidence replacement.
"""
import argparse
from collections import Counter
import datetime as dt
import hashlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os
from pathlib import Path
import platform
import socket
import subprocess
import sys
import threading
import time
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'experiments'))
import run as runner
sys.path.insert(0, str(ROOT / 'experiments/scripts'))
import http_evaluation as h

BASELINE = '610d0496562c41f07895f02b23e6c12c85a12f94'


def provider_body(points):
    count = len(points)
    distance = 100000 if count == 2 else 105000
    fractions = [1] if count == 2 else [.1, .5, .4]
    return json.dumps({'code': 'Ok', 'data_version': 'SYNTHETIC_PHASE8_NOT_OSRM',
        'waypoints': [{'location': p} for p in points], 'routes': [{'distance': distance,
        'duration': distance * .06, 'legs': [{'distance': distance * f, 'duration': distance * .06 * f}
        for f in fractions], 'geometry': {'type': 'LineString', 'coordinates': points}}]}, separators=(',', ':')).encode()


class ObservedProvider(BaseHTTPRequestHandler):
    # Match original BaseHTTPRequestHandler HTTP/1.0, one connection/request and 1ms service delay.
    lock = threading.Lock()
    counts = Counter()
    hashes = Counter()
    def log_message(self, *args):
        pass
    def do_GET(self):
        started = time.perf_counter_ns()
        points = [[float(x) for x in p.split(',')] for p in urlsplit(self.path).path.rsplit('/', 1)[-1].split(';')]
        time.sleep(.001)  # Declared provider service delay; never test synchronization.
        body = provider_body(points)
        complete = False
        error = ''
        try:
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.send_header('Content-Length', str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            self.wfile.flush()
            complete = True
        except (OSError, ValueError) as e:
            error = type(e).__name__  # No addresses, URI or arbitrary error text.
        finally:
            with self.lock:
                self.counts['attempts'] += 1
                self.counts['completed_writes'] += int(complete)
                self.counts['write_errors'] += int(bool(error))
                self.counts['body_bytes'] += len(body)
                self.counts['elapsed_ns_sum'] += time.perf_counter_ns() - started
                if error:
                    self.counts['error_type:' + error] += 1
                self.hashes[hashlib.sha256(body).hexdigest()] += 1

    @classmethod
    def values(cls):
        with cls.lock:
            return dict(cls.counts), dict(cls.hashes)


def difference(after, before):
    return {k: after.get(k, 0) - before.get(k, 0) for k in after.keys() | before.keys()}


def diagnostics(path, expected):
    # Read-only observer readiness, outside HTTP latency. Never repeat the application request.
    deadline = time.monotonic() + 3
    while time.monotonic() < deadline:
        if path.exists():
            data = json.loads(path.read_text())
            if data['completed_comparisons'] >= expected:
                return data
        threading.Event().wait(.02)
    raise RuntimeError('Evaluation diagnostic snapshot did not reach expected comparison count')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run-id', required=True)
    parser.add_argument('--diagnostic', action='store_true')
    args = parser.parse_args()
    c = h.config()
    cp = runner.compile_java()
    out, meta = runner.start_result('load', args.run_id)
    meta.update(merged_baseline=BASELINE, scope='P8-001 complete1000 candidate follow-up; diagnostic timing excluded from NFR03',
        diagnostic=args.diagnostic, warmups=10, measured_searches=100, expected_candidates=1000,
        retries=0, provider_delay_ms=1, provider_http_version='HTTP/1.0', provider_concurrency=4,
        provider_minimum_interval_ms=0, request_timeout_ms=5000, comparison_timeout_ms=15000,
        connect_timeout_ms=2000, queue_timeout_ms=1000, max_response_bytes=2000000,
        jvm_flags=['-Xms512m', '-Xmx2048m'], paired_original_cohorts_preserved=['http-v3', 'http-v4'],
        measurement_environment={'platform': platform.platform(), 'python': platform.python_version(),
            'logical_cores': os.cpu_count(), 'capture_utc': dt.datetime.now(dt.timezone.utc).isoformat(),
            'ram_bytes': int(subprocess.check_output(['sysctl', '-n', 'hw.memsize'], text=True)),
            'docker': subprocess.check_output(['docker', 'version', '--format', '{{.Server.Version}}'], text=True).strip()},
        route_provenance='CONTROLLED_LOOPBACK_HTTP_NOT_EXTERNAL_LIVE')
    rows = []
    records = []
    lock = threading.Lock()
    integrity = []
    backend = server = None
    diag = h.WORK / (args.run_id + '-counters.json')
    raw_jfr = h.WORK / (args.run_id + '.jfr')
    failure_path = out / 'adapter-failures.jsonl'
    monitor = []
    stop = threading.Event()
    try:
        for port in [8084, 8096]:
            with socket.socket() as sock:
                if sock.connect_ex(('127.0.0.1', port)) == 0:
                    raise RuntimeError('Owned measurement port already occupied; refuse to replace process')
        # Existing synthetic benchmark DB only. No seed/reset or changes to requests/trips.
        (out / 'database-before.tsv').write_text(h.sql(c, "SELECT VERSION(); SELECT status,COUNT(*) FROM backhaul_trips GROUP BY status; SELECT status,COUNT(*) FROM shipment_requests GROUP BY status; SELECT COUNT(*) FROM backhaul_trips WHERE status='OPEN' AND remaining_weight_kg>=700;"))
        integrity += h.snapshot(c, 'before')
        server = ThreadingHTTPServer(('127.0.0.1', 8096), ObservedProvider)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        env = {k: v for k, v in os.environ.items() if not k.startswith(('BACKHAUL_', 'MYSQL_', 'SPRING_', 'SERVER_', 'P8_')) and k not in ['JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS']}
        env.update(BACKHAUL_DB_URL=c['url']+'?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true',
            MYSQL_USER='phase8_app', MYSQL_PASSWORD=c['db_password'], BACKHAUL_QUOTE_SECRET=c['quote_secret'],
            BACKHAUL_ROUTING_MODE='LIVE', BACKHAUL_ROUTING_BASE_URL='http://127.0.0.1:8096', SERVER_PORT='8084',
            SERVER_ADDRESS='127.0.0.1', BACKHAUL_ROUTING_CONCURRENCY='4', BACKHAUL_ROUTING_MINIMUM_INTERVAL_MS='0',
            BACKHAUL_ROUTING_RETRIES='0')
        flags = [str(runner.JAVA_HOME/'bin/java'), '-Xms512m', '-Xmx2048m']
        if args.diagnostic:
            env['P8_DIAGNOSTIC_MARKER'] = 'SYNTHETIC_ONLY'
            command = flags + ['-cp', cp, 'evaluation.DiagnosticBackend', str(diag), str(failure_path), str(raw_jfr)]
        else:
            jar = ROOT / 'backend/target/backend-0.0.1.jar'
            meta['application_jar_sha256'] = runner.sha(jar)
            command = flags + ['-jar', str(jar)]
        with (h.WORK / ('backend-' + args.run_id + '.log')).open('w') as log:
            backend = subprocess.Popen(command, cwd=ROOT, env=env, stdout=log, stderr=subprocess.STDOUT)
        def sample():
            while not stop.wait(1):
                r = subprocess.run(['ps', '-p', str(backend.pid), '-o', '%cpu=,rss='], capture_output=True, text=True)
                if r.returncode == 0:
                    cpu, rss = r.stdout.split()
                    monitor.append({'utc':dt.datetime.now(dt.timezone.utc).isoformat(), 'java_cpu_percent':cpu, 'java_rss_kib':rss})
        threading.Thread(target=sample, daemon=True).start()
        probe = h.Client('probe', c['password'], records, lock)
        for _ in range(90):
            if backend.poll() is not None:
                raise RuntimeError('Owned backend exited; private sanitized review required')
            value = probe.call('GET', '/api/v1/health', record=False)
            if value and value.get('status') == 'UP':
                break
            threading.Event().wait(1)
        else:
            raise RuntimeError('Owned backend readiness timeout')
        clients = [h.Client('shipper'+str(i), c['password'], records, lock) for i in range(20)]
        for client in clients:
            client.login(record=False)
        # Requests61–80 remain OPEN and route all original1000trips; later lifecycle trips have capacity600,
        # so weight700 filters those while preserving1000original post-SQL candidates. No truncation.
        meta['selected_request_ids'] = list(range(61,81))
        for i in range(110):
            before, hashes_before = ObservedProvider.values()
            answer = clients[i % 20].matching(61+i % 20, 'closure-warmup' if i<10 else 'closure-measured')
            after, hashes_after = ObservedProvider.values()
            delta = difference(after, before)
            row = {'iteration':i, 'warmup':i<10, 'expected_candidates':1000,
                'evaluated_count':answer['evaluatedCount'], 'eligible_count':answer['eligibleCount'],
                'unavailable_count':answer['routingUnavailableCount'], 'partial':answer['partial'],
                'returned_items':len(answer['items']), 'provider_calls':delta.get('attempts',0),
                'provider_completed_writes':delta.get('completed_writes',0), 'provider_write_errors':delta.get('write_errors',0),
                'provider_body_bytes':delta.get('body_bytes',0), 'elapsed_ms':records[-1]['elapsed_ms'],
                'http_status':records[-1]['status'], 'trace_id':records[-1]['trace_id']}
            if args.diagnostic:
                values = diagnostics(diag, (i+1)*1000)
                row['observer_cumulative'] = values
            rows.append(row)
            # Keep partial evidence, without repeating/replacing a request. Stop only unrelated inconsistent counts.
            if row['eligible_count']+row['unavailable_count'] != 1000 or row['returned_items']!=row['eligible_count']:
                raise RuntimeError('Candidate count inconsistent with predeclared1000; preserve run')
            (out/'searches.json').write_text(json.dumps(rows, indent=2)+'\n')
            if i%10==9:
                print(f'{args.run_id}: {i+1}/110 searches; partials={sum(bool(r["partial"]) for r in rows)}', flush=True)
        integrity += h.snapshot(c, 'after')
        counts, hashes = ObservedProvider.values()
        meta.update(status='COMPLETE', provider_totals=counts, provider_body_sha256_counts=hashes,
            partial_searches=sum(bool(r['partial']) for r in rows), unavailable_comparisons=sum(r['unavailable_count'] for r in rows))
    except BaseException as e:
        meta.update(status='ABORTED' if isinstance(e, KeyboardInterrupt) else 'FAILED', exception_type=type(e).__name__)
        raise
    finally:
        stop.set()
        if backend:
            backend.terminate(); backend.wait(timeout=40)
        if server:
            server.shutdown(); server.server_close()
        if args.diagnostic and raw_jfr.exists():
            subprocess.run([str(runner.JAVA_HOME/'bin/java'), '-cp', cp, 'evaluation.JfrSummary', str(raw_jfr), str(out/'jfr-summary.json')], check=True)
        if args.diagnostic:
            meta['jfr_export_status']='RETAINED' if raw_jfr.exists() else 'MISSING'
            if diag.exists():meta['observer_final'] = json.loads(diag.read_text())
        h.dump_csv(out/'http.csv', records)
        h.dump_csv(out/'resources.csv', monitor)
        h.dump_csv(out/'integrity.csv', integrity)
        (out/'searches.json').write_text(json.dumps(rows, indent=2)+'\n')
        meta['ended_at'] = dt.datetime.now(dt.timezone.utc).isoformat()
        (out/'run.json').write_text(json.dumps(meta, indent=2)+'\n')


if __name__ == '__main__':
    main()
