#!/usr/bin/env python3
"""Bounded real HTTPS/session/CSRF checks; report booleans/status only, never tokens or credentials."""
import concurrent.futures
import http.cookiejar
import json
import ssl
import time
import urllib.error
import urllib.request
from common import WORK,report,safe_failure

BASE='https://localhost:9443'


class Client:
    def __init__(self):
        self.jar=http.cookiejar.CookieJar()
        self.opener=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar),urllib.request.HTTPSHandler(context=ssl.create_default_context(cafile=str(WORK/'local-ca.crt'))))
        self.csrf=None
    def call(self,path,method='GET',body=None,token=True,extra=None):
        headers={'Content-Type':'application/json'}
        if token and self.csrf:headers[self.csrf['headerName']]=self.csrf['token']
        if extra:headers.update(extra)
        request=urllib.request.Request(BASE+path,None if body is None else json.dumps(body).encode(),headers,method=method)
        start=time.monotonic()
        try:response=self.opener.open(request,timeout=15)
        except urllib.error.HTTPError as e:response=e
        raw=response.read();kind=response.headers.get('Content-Type','')
        data=json.loads(raw) if 'json' in kind else None
        return response.status,data,dict(response.headers),round((time.monotonic()-start)*1000,3)
    def initialize(self):
        code,self.csrf,_,_=self.call('/api/v1/auth/csrf',token=False)
        assert code==200
    def login(self,email,password):
        self.initialize();old_csrf=self.csrf.copy();old_cookies=[(x.name,x.value) for x in self.jar]
        code,body,headers,_=self.call('/api/v1/auth/login','POST',{'email':email,'password':password})
        assert code==200
        assert old_cookies!=[(x.name,x.value) for x in self.jar]
        self.initialize()
        assert old_csrf['token']!=self.csrf['token']
        cookie=next(x for x in self.jar if x.name=='JSESSIONID')
        assert cookie.secure and 'HttpOnly' in cookie._rest and cookie._rest.get('SameSite','').lower()=='lax'
        return old_csrf,body


def accounts():
    return dict(line.split('=',1) for line in (WORK/'demo-accounts.env').read_text().splitlines() if line and not line.startswith('#'))


def main():
    checks={};latencies=[]
    try:
        class NoRedirect(urllib.request.HTTPRedirectHandler):
            def redirect_request(self,*args,**kwargs):return None
        try:redirect=urllib.request.build_opener(NoRedirect).open('http://localhost:8089/api/v1/health',timeout=5)
        except urllib.error.HTTPError as error:redirect=error
        assert redirect.status==308 and redirect.headers['Location']=='https://localhost:9443/api/v1/health'
        checks['http_to_https_redirect']=308
        anonymous=Client()
        for path,status in [('/api/v1/health',200),('/api/v1/me',401),('/.env',404),('/.git/config',404),('/deployment/config/environment.example',404),('/actuator/health',404)]:
            code,body,headers,elapsed=anonymous.call(path);assert code==status,(path,code)
            checks[path]=code;latencies.append({'path':path,'milliseconds':elapsed})
        code,_,headers,_=anonymous.call('/')
        assert code==200
        for header in ['Content-Security-Policy','X-Content-Type-Options','X-Frame-Options','Referrer-Policy','Permissions-Policy']:assert header in headers
        assert "script-src 'self'" in headers['Content-Security-Policy'] and "'unsafe-eval'" not in headers['Content-Security-Policy']
        checks['security_headers']=True
        credentials=accounts();clients={}
        for role in ['CARRIER','SHIPPER','ADMIN']:
            client=Client();old,_=client.login(credentials['BACKHAUL_DEMO_'+role+'_EMAIL'],credentials['BACKHAUL_DEMO_'+role+'_PASSWORD']);clients[role]=client
            assert client.call('/api/v1/me')[0]==200
            assert client.call('/api/v1/me','PATCH',{'name':'SYNTHETIC','rowVersion':'0'},token=False)[0]==403
            assert client.call('/api/v1/me','PATCH',{'name':'SYNTHETIC','rowVersion':'0'},token=False,extra={old['headerName']:old['token']})[0]==403
            checks[role.lower()+'_session_rotation_secure_cookie_csrf']=True
        carrier=clients['CARRIER'];shipper=clients['SHIPPER'];admin=clients['ADMIN']
        assert carrier.call('/api/v1/admin/users')[0]==403
        assert shipper.call('/api/v1/vehicles','POST',{'licensePlate':'SYNTHETIC-DENIED'})[0]==403
        assert shipper.call('/api/v1/vehicles/1')[0]==403
        import secrets
        identity={'name':'SYNTHETIC ownership probe','email':secrets.token_hex(8)+'@example.invalid','password':secrets.token_urlsafe(24),'phone':'+66812345678','role':'CARRIER'}
        anonymous.initialize()
        assert anonymous.call('/api/v1/auth/register','POST',identity)[0]==201
        unrelated=Client();unrelated.login(identity['email'],identity['password'])
        assert unrelated.call('/api/v1/vehicles/1')[0]==404
        checks['role_and_ownership']=True
        # A sequential authenticated CSRF acquisition above precedes two real concurrent writes.
        def vehicle(number):return carrier.call('/api/v1/vehicles','POST',{'licensePlate':'P9-'+str(time.time_ns())+'-'+str(number),'vehicleType':'TRUCK','maximumCapacity':{'weightKg':'1000','volumeM3':'5'},'supportedCargo':['GENERAL']})[0]
        with concurrent.futures.ThreadPoolExecutor(2) as pool:codes=list(pool.map(vehicle,[1,2]))
        assert codes==[201,201];checks['concurrent_csrf_initialized_writes']=codes
        _,me,_,_=admin.call('/api/v1/me')
        code,body,_,_=admin.call('/api/v1/admin/users/'+me['id']+'/suspend','POST',{'rowVersion':me['rowVersion']})
        assert code==409
        checks['administrator_self_suspension']=code
        code,_,headers,_=shipper.call('/api/v1/bookings')
        assert code==200 and headers.get('Cache-Control')=='no-store';checks['private_api_no_store']=True
        code,_,_,_=anonymous.call('/api/v1/auth/register','POST',{'name':'SYNTHETIC ADMIN DENIED','email':'denied@example.invalid','password':'not-used-private-probe','phone':'+66812345678','role':'ADMINISTRATOR'})
        assert code==400;checks['public_admin_registration_denied']=code
        report('security-smoke.json',{'status':'PASS','scope':'Local production containers; explicit local CA trust; no publicly trusted/external HTTPS claim','checks':checks,'bounded_http_timings':latencies,'secret_values_logged':False})
        print('Local HTTPS/security smoke PASS; sanitized report written')
    except Exception as error:
        report('security-smoke-failure.json',{'status':'FAIL','exception_type':type(error).__name__,'completed_checks':checks})
        safe_failure('Security smoke',error)


if __name__=='__main__':main()
