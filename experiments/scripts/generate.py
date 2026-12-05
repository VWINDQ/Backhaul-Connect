"""Deterministic synthetic inputs; no database/network access, no real identities."""
import csv
import hashlib
import json
from pathlib import Path
import random

ROOT = Path(__file__).resolve().parents[2]
CONFIG = ROOT / 'experiments/config/experiment-config.json'
VERSION = '1.0.0'
TRIP_FIELDS = ['id','weight','volume','max_weight','max_volume','load_weight','load_volume','max_detour','base_price','rate','category','departure_min','duration_min']
REQUEST_FIELDS = ['id','weight','volume','budget','max_detour','category','earliest_min','latest_min','deadline_min','baseline']
ROUTE_RECIPE = 'v1: mix64(seed*1000003+tripId*10007+requestId*97); unsigned-shift xor/multiply SplitMix64; floorMod; original=100+floorMod(h,200000)/1000; new=original+floorMod(mix64(h),70000)/1000-5; travel=new*60sec; legs=10%,50%,40%; no road claim'

def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def write_tsv(path, fields, rows):
    with path.open('w', newline='') as f:
        w = csv.DictWriter(f, fieldnames=fields, delimiter='\t', lineterminator='\n'); w.writeheader(); w.writerows(rows)

def realize(scale, seed, ntrips, nrequests, output):
    # Explicit versioned namespace; stable integer avoids randomized Python hash().
    rng = random.Random(f'BACKHAUL_PHASE8_V1:{scale}:{seed}')
    directory = output / f'{scale}-{seed}'
    directory.mkdir(parents=True, exist_ok=False)
    trips = []
    for i in range(1, ntrips + 1):
        w, v = rng.randrange(200,1501,50), rng.randrange(2,11)
        trips.append(dict(zip(TRIP_FIELDS,[i,w,v,3000,20,'' if i%4==0 else rng.randrange(0,1001,50),'' if i%3==0 else rng.randrange(0,6),rng.choice([5,10,20,50]),rng.randrange(100,1201,50),rng.choice([5,10,20,40]),rng.choice(['GENERAL','GENERAL','GENERAL','AGRICULTURAL']),rng.randrange(0,61,15),720])))
    requests = []
    for i in range(1, nrequests + 1):
        # Deliberate valid incompatibilities: overweight / tight time / low budget / high volume.
        weight = 4000 if i%17==0 else rng.randrange(50,1801,50)
        volume = 15 if i%19==0 else rng.randrange(5,101,5)/10
        earliest = rng.randrange(0,31,15)
        latest = earliest+5 if i%7==0 else 180
        requests.append(dict(zip(REQUEST_FIELDS,[i,weight,f'{volume:.3f}',100 if i%11==0 else rng.choice([500,1000,1500,2500]),rng.choice([5,10,20,50]),rng.choice(['GENERAL','GENERAL','AGRICULTURAL']),earliest,latest,600,0 if i%5==0 else 1])))
    write_tsv(directory/'trips.tsv', TRIP_FIELDS, trips)
    write_tsv(directory/'requests.tsv', REQUEST_FIELDS, requests)
    body = {'dataset_id':directory.name,'scale':scale,'seed':seed,'generator_version':VERSION,'trips':ntrips,'requests':nrequests,'route_provenance':'SYNTHETIC_ROUTE_METRICS','route_recipe':ROUTE_RECIPE,'trip_sha256':digest(directory/'trips.tsv'),'request_sha256':digest(directory/'requests.tsv'),'clock':'2030-01-01T00:00:00Z','schedule':'2030-01-08T00:00:00Z','unique_vehicle_per_trip':True,'synthetic_only':True,'distribution':{'cargo':{c:sum(t['category']==c for t in trips) for c in ['GENERAL','AGRICULTURAL']},'deliberate_overweight_requests':sum(t['weight']>3000 for t in requests),'tight_windows':sum(t['latest_min']-t['earliest_min']==5 for t in requests),'missing_baselines':sum(not t['baseline'] for t in requests)}}
    body['dataset_sha256'] = hashlib.sha256(json.dumps(body,sort_keys=True,separators=(',',':')).encode()).hexdigest()
    (directory/'manifest.json').write_text(json.dumps(body,sort_keys=True,indent=2)+'\n')
    return body

def generate(output):
    c=json.loads(CONFIG.read_text()); output.mkdir(parents=True,exist_ok=True)
    return [realize(scale,s,*sizes,output) for scale,sizes in c['scales'].items() for s in c['seeds']]

def validate(output):
    manifests=[]
    for path in sorted(output.glob('*/manifest.json')):
        m=json.loads(path.read_text()); d=path.parent
        body={k:v for k,v in m.items() if k!='dataset_sha256'}
        assert hashlib.sha256(json.dumps(body,sort_keys=True,separators=(',',':')).encode()).hexdigest()==m['dataset_sha256']
        assert digest(d/'trips.tsv')==m['trip_sha256']
        assert digest(d/'requests.tsv')==m['request_sha256']
        for name, count in [('trips',m['trips']),('requests',m['requests'])]:
            with (d/f'{name}.tsv').open() as source:
                rows=list(csv.DictReader(source,delimiter='\t'))
            assert len(rows)==count and [int(x['id']) for x in rows]==list(range(1,count+1))
            assert all(float(x['weight'])>0 and float(x['volume'])>0 for x in rows)
            if name=='trips':
                for x in rows:
                    assert float(x['weight'])+float(x['load_weight'] or 0)<=float(x['max_weight'])
                    assert float(x['volume'])+float(x['load_volume'] or 0)<=float(x['max_volume'])
            else:
                assert all(int(x['earliest_min'])<=int(x['latest_min'])<int(x['deadline_min']) for x in rows)
        manifests.append(m)
    assert len(manifests)==30 and len({m['dataset_sha256'] for m in manifests})==30
    return {'datasets':30,'trips':sum(m['trips'] for m in manifests),'requests':sum(m['requests'] for m in manifests),'distinct_hashes':30,'valid':True}
