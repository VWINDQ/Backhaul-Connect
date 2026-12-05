"""Additional read-only persisted cohort audit; never changes benchmark/application data."""
import csv
import json
from pathlib import Path
import sys
ROOT=Path(__file__).resolve().parents[2];sys.path.insert(0,str(ROOT/'experiments/scripts'));import http_evaluation as h


def audit(out):
    c=h.config();query="""
SELECT b.id,b.status,v.license_plate,v.owner_id,r.shipper_id,
JSON_UNQUOTE(JSON_EXTRACT(b.booking_input_snapshot_json,'$.carrierId')) snapshot_carrier,
JSON_UNQUOTE(JSON_EXTRACT(b.booking_input_snapshot_json,'$.shipperId')) snapshot_shipper,
t.status trip_status,r.status request_status
FROM bookings b JOIN backhaul_trips t ON t.id=b.trip_id JOIN vehicles v ON v.id=t.vehicle_id
JOIN shipment_requests r ON r.id=b.request_id ORDER BY b.id;
"""
    bookings=list(csv.DictReader(h.sql(c,query).splitlines(),delimiter='\t'))
    events=list(csv.DictReader(h.sql(c,'SELECT booking_id,previous_status,next_status,actor_kind,actor_user_id FROM booking_status_events ORDER BY id;').splitlines(),delimiter='\t'))
    allowed={None:{'PENDING'},'PENDING':{'ACCEPTED','REJECTED','CANCELLED'},'ACCEPTED':{'PICKED_UP','CANCELLED'},'PICKED_UP':{'IN_TRANSIT'},'IN_TRANSIT':{'DELIVERED'},'DELIVERED':set(),'REJECTED':set(),'CANCELLED':set()}
    results=[]
    for b in bookings:
        es=[e for e in events if e['booking_id']==b['id']];previous=None;legal=bool(es)
        for event in es:
            old=None if event['previous_status']=='NULL' else event['previous_status']
            legal=legal and old==previous and event['next_status'] in allowed.get(previous,set());previous=event['next_status']
        ownership=b['owner_id']==b['snapshot_carrier'] and b['shipper_id']==b['snapshot_shipper']
        coupled=True
        if b['status']=='DELIVERED':coupled=b['trip_status']=='COMPLETED' and b['request_status']=='COMPLETED'
        elif b['status']=='ACCEPTED':coupled=b['trip_status']=='RESERVED' and b['request_status']=='BOOKED'
        results.append({'booking_id':b['id'],'vehicle_alias':b['license_plate'],'status':b['status'],'audit_chain_legal':legal and previous==b['status'],'ownership_snapshot_consistent':ownership,'coupled_state_consistent':coupled,'events':len(es)})
    h.dump_csv(out/'persisted-cohort-audit.csv',results)
    summary={'bookings':len(results),'illegal_audit_chains':sum(not r['audit_chain_legal'] for r in results),'ownership_mismatches':sum(not r['ownership_snapshot_consistent'] for r in results),'coupled_state_mismatches':sum(not r['coupled_state_consistent'] for r in results),'source':'Actual owned MySQL, read-only post-run audit. Per-level resource cohorts identifiable in synthetic vehicle aliases; not continuous monitoring.'}
    (out/'persisted-cohort-audit.json').write_text(json.dumps(summary,indent=2)+'\n');print(json.dumps(summary))
    if any(summary[k] for k in ['illegal_audit_chains','ownership_mismatches','coupled_state_mismatches']):raise RuntimeError('Persisted integrity mismatch')

if __name__=='__main__':audit(Path(sys.argv[1]))
