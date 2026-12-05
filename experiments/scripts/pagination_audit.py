"""Actual HTTP pagination/filter/ownership audit over the persisted benchmark dataset."""
import json

def verify(h,c,carrier,shipper,admin,out):
    ids=h.sql(c,"SELECT id,role,email FROM users WHERE email IN ('carrier0@phase8.example.invalid','shipper0@phase8.example.invalid');").splitlines()[1:]
    userids={r.split('\t')[1]:int(r.split('\t')[0]) for r in ids}
    ca=userids['CARRIER'];sh=userids['SHIPPER']
    cases=[
      (carrier,'/api/v1/vehicles',f'SELECT id FROM vehicles WHERE owner_id={ca}'),
      (carrier,'/api/v1/trips',f'SELECT t.id FROM backhaul_trips t JOIN vehicles v ON v.id=t.vehicle_id WHERE v.owner_id={ca}'),
      (carrier,'/api/v1/trips?status=OPEN',f"SELECT t.id FROM backhaul_trips t JOIN vehicles v ON v.id=t.vehicle_id WHERE v.owner_id={ca} AND t.status='OPEN'"),
      (shipper,'/api/v1/requests',f'SELECT id FROM shipment_requests WHERE shipper_id={sh}'),
      (shipper,'/api/v1/requests?status=OPEN',f"SELECT id FROM shipment_requests WHERE shipper_id={sh} AND status='OPEN'"),
      (shipper,'/api/v1/bookings',f'SELECT b.id FROM bookings b JOIN shipment_requests r ON r.id=b.request_id WHERE r.shipper_id={sh}'),
      (admin,'/api/v1/admin/users','SELECT id FROM users'),
      (admin,'/api/v1/admin/trips','SELECT id FROM backhaul_trips'),
      (admin,'/api/v1/admin/trips?status=COMPLETED',"SELECT id FROM backhaul_trips WHERE status='COMPLETED'"),
      (admin,'/api/v1/admin/requests','SELECT id FROM shipment_requests'),
      (admin,'/api/v1/admin/requests?status=COMPLETED',"SELECT id FROM shipment_requests WHERE status='COMPLETED'"),
      (admin,'/api/v1/admin/bookings','SELECT id FROM bookings')]
    results=[]
    for client,path,query in cases:
        expected=set(h.sql(c,query).splitlines()[1:]);actual=[];page=0
        while True:
            sep='&' if '?' in path else '?';result=client.call('GET',f'{path}{sep}page={page}&size=100',scenario='pagination-integrity',expected=200)
            if result['page']!=page or result['size']!=100 or result['total']!=len(expected):raise RuntimeError('Pagination metadata/count mismatch')
            actual.extend(item['id'] for item in result['items'])
            if len(actual)>=result['total']:break
            if not result['items']:raise RuntimeError('Unexpected empty page before total')
            page+=1
        if len(actual)!=len(set(actual)) or set(actual)!=expected:raise RuntimeError('Pagination omission/duplicate/ownership/filter mismatch')
        results.append({'user_alias':client.alias,'path':path,'pages':page+1,'actual_items':len(actual),'mysql_expected_items':len(expected),'duplicates':0,'omissions':0,'wrong_owner_or_filter':0,'status':'PASS'})
    (out/'pagination-integrity.json').write_text(json.dumps(results,indent=2)+'\n')
    print('Actual HTTP/MySQL pagination/filter/ownership12scenarios PASS',flush=True)
