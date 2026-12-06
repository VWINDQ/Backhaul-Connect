// Bounded localhost-only deployment test. No credential/session/token acquisition or logging.
import https from 'node:https';
import fs from 'node:fs';
const count=Number(process.argv[2]??1);
if (![1,61].includes(count)) throw new Error('Bounded test sizes only');
const ca=fs.readFileSync('/test/ca.crt');
const statuses=[];
for(let index=0;index<count;index++) {
  const status=await new Promise((resolve,reject)=>{
    const request=https.request({hostname:'localhost',port:8443,path:'/api/v1/auth/login',method:'POST',ca,
      lookup:(_host,_options,callback)=>callback(null,[{address:'172.30.90.10',family:4}]),
      headers:{'Content-Type':'application/json','X-Forwarded-For':`198.51.100.${index+1}`,
        'Forwarded':`for=198.51.100.${index+1};proto=http;host=spoof.invalid`,
        'X-Forwarded-Proto':'http','X-Forwarded-Host':'spoof.invalid','X-Forwarded-Port':'80'},
      timeout:5000,agent:false},response=>{response.resume();response.on('end',()=>resolve(response.statusCode));});
    request.on('error',reject);request.on('timeout',()=>request.destroy(new Error('Timed out')));request.end('{}');
  });
  statuses.push(status);
}
const expected=count===61?[...Array(60).fill(403),429]:[403];
if(JSON.stringify(statuses)!==JSON.stringify(expected))throw new Error('Unexpected bounded status sequence: '+JSON.stringify(statuses));
console.log(JSON.stringify({requests:count,status_counts:statuses.reduce((a,s)=>(a[s]=(a[s]??0)+1,a),{}),spoofed_forward_headers_rejected:true,tls_chain_and_hostname_verified:true}));
