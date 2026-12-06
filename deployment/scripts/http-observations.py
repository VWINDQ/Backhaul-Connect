#!/usr/bin/env python3
"""Four bounded local FIXTURE searches; raw timings/counts, no percentile/scalability extrapolation."""
from datetime import datetime,timezone
from decimal import Decimal
import importlib.util
from common import ROOT,report,safe_failure

def main():
    stages=[]
    try:
        spec=importlib.util.spec_from_file_location('smoke',ROOT/'deployment/scripts/security-smoke.py');smoke=importlib.util.module_from_spec(spec);spec.loader.exec_module(smoke)
        credentials=smoke.accounts();client=smoke.Client();client.login(credentials['BACKHAUL_DEMO_SHIPPER_EMAIL'],credentials['BACKHAUL_DEMO_SHIPPER_PASSWORD'])
        code,page,_,_=client.call('/api/v1/requests?status=OPEN&size=100');assert code==200
        source=next(item for item in page['items'] if item['cargo']['name']=='SYNTHETIC DEMO OPEN MATCHING')
        samples=[]
        for strategy in ['BALANCED','DISTANCE','COST']:
            code,data,_,elapsed=client.call('/api/v1/requests/'+source['id']+'/matches?strategy='+strategy)
            stages.append({'stage':strategy,'http_status':code,'error_code':data.get('code')})
            assert code==200
            samples.append({'strategy':strategy,'http_status':code,'elapsed_ms':elapsed,
                'search_fields':{k:v for k,v in data.items() if k!='items'},'server_order_trip_ids':[item['tripId'] for item in data['items']]})
        body={key:source[key] for key in ['cargo','pickup','dropoff','earliestPickupAt','latestPickupAt','deliveryDeadlineAt','budgetThb','maxDetourKm']}
        body['cargo']={**body['cargo'],'name':'SYNTHETIC PHASE9 UNKNOWN FIXTURE'}
        body['pickup']={**body['pickup'],'label':'SYNTHETIC UNKNOWN FIXTURE','latitude':str(Decimal(body['pickup']['latitude'])+Decimal('0.001'))}
        code,created,_,_=client.call('/api/v1/requests','POST',body)
        stages.append({'stage':'create_unknown_fixture_request','http_status':code,'error_code':created.get('code'),'error_fields':[item.get('field') for item in created.get('fieldErrors',[])]});assert code==201
        code,data,_,elapsed=client.call('/api/v1/requests/'+created['id']+'/matches?strategy=BALANCED')
        stages.append({'stage':'unknown_fixture_search','http_status':code,'error_code':data.get('code'),'partial':data.get('partial'),'routing_unavailable_count':data.get('routingUnavailableCount'),'result_count':len(data.get('items',[]))})
        # Approved API08: all comparisons unavailable =>503, partial200 requires some usable routes.
        assert code==503 and data['code']=='ROUTING_UNAVAILABLE'
        report('bounded-http-observations.json',{'observed_at_utc':datetime.now(timezone.utc).isoformat(),
            'scope':'Local production containers, four sequential FIXTURE searches within unchanged12/actor/min; not Phase8 full-search benchmark or public-provider capacity',
            'actual_provider_http_attempts':0,'hidden_retries':0,'public_provider_load':False,'samples':samples,
            'unsupported_fixture':{'http_status':code,'error_code':data['code'],'elapsed_ms':elapsed,'counts':None,'counts_reason':'All-unavailable503 error contract does not expose search counts','no_synthetic_fallback':True},
            'harness_correction':'Prior two smoke setup assertions incorrectly expected partial200 for all-unavailable; API08 requires503. Failure evidence retained; no application change or automatic retries.',
            'percentiles':'Not estimated from this tiny smoke sample','external_live_capacity':'NOT_VERIFIED'})
        print('Bounded local FIXTURE observations and unsupported-tuple failure handling recorded')
    except Exception as error:
        report('bounded-http-failure.json',{'status':'FAIL','exception_type':type(error).__name__,'stages':stages})
        safe_failure('Bounded HTTP observations',error)

if __name__=='__main__':main()
