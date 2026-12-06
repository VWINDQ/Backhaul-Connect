#!/usr/bin/env python3
"""Run approved browser journeys against built deployment assets, never Vite/dev-source imports."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import shutil
import socket
import ssl
import subprocess
from urllib.parse import urlsplit
from common import ROOT,WORK,report,safe_failure


def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--base-url',default='https://localhost:9443');p.add_argument('--name',default='local');a=p.parse_args()
    url=urlsplit(a.base_url)
    if url.scheme!='https' or not (url.hostname=='localhost' or url.hostname.endswith('.trycloudflare.com')):p.error('Only dedicated HTTPS localhost/temporary demo origins allowed')
    if a.name not in ['local','external']:p.error('Use local/external evidence label')
    try:
        directory=WORK/('browser-'+a.name);cases=directory/'cases';cases.mkdir(parents=True,exist_ok=False)
        os.symlink(ROOT/'frontend/node_modules',directory/'node_modules')
        (directory/'package.json').write_text('{"private":true,"type":"module"}\n')
        # Preserve originals. Production copies adapt credentials and one Vite-only setup helper.
        names=['public.spec.ts','real-demo-booking.spec.ts','real-demo-impact-admin.spec.ts','real-demo-shipper.spec.ts','real-demo-carrier.spec.ts','fixtures.ts','responsive.ts']
        hashes={}
        for name in names:
            source=ROOT/'frontend/e2e'/name;raw=source.read_text();hashes[name]=hashlib.sha256(raw.encode()).hexdigest()
            raw=raw.replace("new URL('../../.env.demo', import.meta.url)","new URL('../../seed.env', import.meta.url)")
            if name=='real-demo-carrier.spec.ts':
                original="    const moduleUrl = '/src/features/auth/Account.tsx';\n    const { session } = await import(moduleUrl) as typeof import('../src/features/auth/Account');"
                replacement="""    const csrf = await (await fetch('/api/v1/auth/csrf', {credentials:'same-origin',cache:'no-store'})).json();
    const session = {api:{POST:async(path, {body})=>{
      const response=await fetch(path,{method:'POST',credentials:'same-origin',cache:'no-store',
        headers:{'Content-Type':'application/json',[csrf.headerName]:csrf.token},body:JSON.stringify(body)});
      return {response,data:response.ok?await response.json():undefined};
    }}};"""
                if original not in raw:raise ValueError('Approved setup-helper shape changed; review production adaptation')
                raw=raw.replace(original,replacement)
            if name=='real-demo-shipper.spec.ts':
                start=raw.index('  // Keep actual transport unavailable/partial UI checks separate')
                end=raw.index("  await page.getByRole('link', { name: 'กลับไปรายการ' }).click();",start)
                raw=raw[:start]+"  // Transport-error UI simulation remains covered by unchanged regression; deployment uses real APIs only.\n"+raw[end:]
            if any('page.route(' in line and "'https://tile.openstreetmap.org/**'" not in line for line in raw.splitlines()):raise ValueError('Unexpected API interception in production journey')
            if name=='fixtures.ts':
                raw+='''
// Deployment-only diagnostics: categorical events, never bodies/tokens/URLs.
const fatalEvents = new WeakMap();
test.beforeEach(async ({page}) => {
  const events=[];fatalEvents.set(page,events);
  page.on('pageerror', error => events.push('PAGE_ERROR:'+error.name));
  page.on('console', message => {
    const text=message.text();
    if (/Content Security Policy|Content-Security-Policy|Refused to (load|execute|connect)/i.test(text)) events.push('CSP_VIOLATION');
    if (/Mixed Content/i.test(text)) events.push('MIXED_CONTENT');
  });
});
test.afterEach(async ({page}) => expect(fatalEvents.get(page)).toEqual([]));
'''
            (cases/name).write_text(raw)
        env=os.environ.copy();args=[]
        if url.hostname=='localhost':
            ca=str(WORK/'local-ca.crt');context=ssl.create_default_context(cafile=ca)
            with socket.create_connection(('localhost',url.port or 443),timeout=5) as connection:
                with context.wrap_socket(connection,server_hostname='localhost') as secure:certificate=secure.getpeercert(binary_form=True)
            pem=ssl.DER_cert_to_PEM_cert(certificate).encode()
            public=subprocess.run(['openssl','x509','-pubkey','-noout'],input=pem,capture_output=True,check=True).stdout
            der=subprocess.run(['openssl','pkey','-pubin','-outform','DER'],input=public,capture_output=True,check=True).stdout
            # Browser exception is scoped to this verified local leaf key; no global TLS bypass.
            args=['--ignore-certificate-errors-spki-list='+base64.b64encode(hashlib.sha256(der).digest()).decode()]
            env['NODE_EXTRA_CA_CERTS']=ca
        config={'testDir':'./cases','workers':1,'retries':0,'timeout':90000,'reporter':[['json',{'outputFile':'results.json'}]],
            'outputDir':'screenshots','use':{'baseURL':a.base_url,'browserName':'chromium','trace':'off','video':'off','screenshot':'off',
                'launchOptions':{'executablePath':env.get('BACKHAUL_BROWSER_EXECUTABLE','/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'),'args':args}}}
        (directory/'playwright.config.mjs').write_text('export default '+json.dumps(config)+';\n')
        env['BACKHAUL_REAL_DEMO']='1'
        with (directory/'execution.log').open('w') as log:
            result=subprocess.run(['node',str(ROOT/'frontend/node_modules/@playwright/test/cli.js'),'test','--config',str(directory/'playwright.config.mjs')],cwd=directory,env=env,stdout=log,stderr=subprocess.STDOUT)
        data=json.loads((directory/'results.json').read_text())
        report('browser-'+a.name+'.json',{'status':'PASS' if result.returncode==0 else 'FAIL','base_url':a.base_url,'stats':data['stats'],
            'retries':0,'source_test_sha256':hashes,'production_assets':True,'api_interception':False,
            'adaptations':['Private credential file path','Carrier setup uses same-origin fetch with initialized CSRF instead of Vite module','Shipper simulated error transport section remains in unchanged regression only; production smoke uses real APIs'],
            'basemap':'Controlled blank OSM tiles for automated checks only; no public tile load',
            'tls_scope':'Explicit verified local CA + browser leaf SPKI allowlist' if url.hostname=='localhost' else 'Default publicly trusted TLS validation',
            'diagnostics':'Per-case default page: zero uncaught page errors, CSP or mixed-content diagnostics required',
            'scope':'Deployment smoke; full unchanged 16 real-backend +4 public regression is recorded separately'})
        destination=ROOT/'tests/reports/phase9'/('browser-'+a.name)
        destination.mkdir(exist_ok=True)
        for source in (directory/'screenshots').rglob('*.png'):shutil.copy2(source,destination/(source.parent.name+'-'+source.name))
        print('Production browser '+a.name+' '+('PASS' if result.returncode==0 else 'FAIL')+'; no credentials/tokens/traces exported')
        raise SystemExit(result.returncode)
    except Exception as error:safe_failure('Production browser smoke',error)


if __name__=='__main__':main()
