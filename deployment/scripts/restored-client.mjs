// Private-network restore verification only; credentials are supplied through operator environment.
import assert from 'node:assert/strict';
let cookie='';let csrf;
const base='http://backend-private:8080';
async function call(path,method='GET',body) {
  const headers={'Content-Type':'application/json'};
  if(cookie)headers.Cookie=cookie;
  if(csrf)headers[csrf.headerName]=csrf.token;
  const response=await fetch(base+path,{method,headers,body:body===undefined?undefined:JSON.stringify(body)});
  for(const item of response.headers.getSetCookie())if(item.startsWith('JSESSIONID='))cookie=item.split(';')[0];
  const data=response.headers.get('content-type')?.includes('json')?await response.json():null;
  return {status:response.status,data};
}
assert.equal((await call('/api/v1/me')).status,401);
csrf=(await call('/api/v1/auth/csrf')).data;
assert.equal((await call('/api/v1/auth/login','POST',{email:process.env.BACKHAUL_TEST_EMAIL,password:process.env.BACKHAUL_TEST_PASSWORD})).status,200);
csrf=(await call('/api/v1/auth/csrf')).data;
assert.equal((await call('/api/v1/me')).status,200);
const created=await call('/api/v1/vehicles','POST',{licensePlate:'P9-RESTORE-'+crypto.randomUUID().slice(0,8),vehicleType:'TRUCK',
  maximumCapacity:{weightKg:'1000',volumeM3:'5'},supportedCargo:['GENERAL']});
assert.equal(created.status,201);
assert.equal((await call('/api/v1/vehicles/'+created.data.id)).status,200);
assert.equal((await call('/api/v1/admin/users')).status,403);
console.log(JSON.stringify({authenticated_read:200,representative_domain_write:201,read_after_write:200,role_denial:403,credentials_logged:false}));
