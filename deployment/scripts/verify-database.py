#!/usr/bin/env python3
"""Read-only referential/state/capacity/admin validation after synthetic restore."""
import argparse
from pathlib import Path
from common import DEFAULT_ENV,report,safe_failure,sql

def validate(env):
    checks={}
    relationships=[('vehicles','owner_id','users'),('vehicle_cargo_categories','vehicle_id','vehicles'),
        ('backhaul_trips','vehicle_id','vehicles'),('shipment_requests','shipper_id','users'),('bookings','trip_id','backhaul_trips'),
        ('bookings','request_id','shipment_requests'),('booking_status_events','booking_id','bookings'),
        ('booking_status_events','actor_user_id','users'),('impact_baselines','booking_id','bookings')]
    for child,key,parent in relationships:
        query=f'SELECT COUNT(*) FROM {child} c LEFT JOIN {parent} p ON c.{key}=p.id WHERE c.{key} IS NOT NULL AND p.id IS NULL;'
        count=int(sql(query,env).splitlines()[-1]);assert count==0;checks[child+'.'+key+'.orphans']=count
    queries={
        'active_request_duplicates':"SELECT COUNT(*) FROM (SELECT request_id FROM bookings WHERE status IN ('PENDING','ACCEPTED','PICKED_UP','IN_TRANSIT') GROUP BY request_id HAVING COUNT(*)>1) q;",
        'active_trip_duplicates':"SELECT COUNT(*) FROM (SELECT trip_id FROM bookings WHERE status IN ('ACCEPTED','PICKED_UP','IN_TRANSIT') GROUP BY trip_id HAVING COUNT(*)>1) q;",
        'capacity_bounds':"SELECT COUNT(*) FROM backhaul_trips WHERE remaining_weight_kg<0 OR remaining_weight_kg>advertised_weight_kg OR remaining_volume_m3<0 OR remaining_volume_m3>advertised_volume_m3;",
        'reserved_capacity_equations':"SELECT COUNT(*) FROM backhaul_trips t JOIN bookings b ON b.trip_id=t.id AND b.status IN ('ACCEPTED','PICKED_UP','IN_TRANSIT','DELIVERED') WHERE t.remaining_weight_kg<>t.advertised_weight_kg-b.cargo_weight_snapshot_kg OR t.remaining_volume_m3<>t.advertised_volume_m3-b.cargo_volume_snapshot_m3;",
        'booking_state_inconsistency':"SELECT COUNT(*) FROM bookings b JOIN backhaul_trips t ON b.trip_id=t.id JOIN shipment_requests r ON b.request_id=r.id WHERE (b.status='ACCEPTED' AND (t.status<>'RESERVED' OR r.status<>'BOOKED')) OR (b.status='PICKED_UP' AND (t.status<>'IN_PROGRESS' OR r.status<>'IN_TRANSIT')) OR (b.status='IN_TRANSIT' AND (t.status<>'IN_PROGRESS' OR r.status<>'IN_TRANSIT')) OR (b.status='DELIVERED' AND (t.status<>'COMPLETED' OR r.status<>'COMPLETED' OR b.delivered_at IS NULL));",
        'failed_migrations':"SELECT COUNT(*) FROM flyway_schema_history WHERE success<>1;"}
    for name,query in queries.items():
        count=int(sql(query,env).splitlines()[-1]);assert count==0,name;checks[name]=count
    admins=int(sql("SELECT COUNT(*) FROM users WHERE role='ADMINISTRATOR' AND status='ACTIVE';",env).splitlines()[-1]);assert admins>=1
    checks['active_administrators']=admins
    return checks

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--env-file',type=Path,default=DEFAULT_ENV);p.add_argument('--report-name',default='database-integrity.json');a=p.parse_args()
    if Path(a.report_name).name!=a.report_name:p.error('Report basename only')
    try:
        report(a.report_name,{'status':'PASS','scope':'Dedicated synthetic database; read-only post-import/restore validation','checks':validate(a.env_file)})
        print('Database integrity verification PASS')
    except Exception as error:safe_failure('Database integrity',error)

if __name__=='__main__':main()
