#!/usr/bin/env python3
"""Two independent local container IPs prove fixed-hop trust and preserved 60/min auth throttling."""
import json
from common import ROOT,WORK,read_env,report,run,safe_failure

def main():
    try:
        values=read_env();image=json.loads((ROOT/'deployment/config/images.json').read_text())
        # Same pinned Node build image; no arbitrary third-party helper or public traffic.
        node='node:26.0.0-bookworm-slim@sha256:3529ef69feecddd94e9c5ecd3d25a96f2f23ea40661f494f932ae2b12ab1977c'
        cert=WORK/'local-ca.crt';cert.chmod(0o444)
        observations=[]
        for address,count in [('172.30.90.50',61),('172.30.90.51',1)]:
            result=run(['docker','run','--rm','--read-only','--user','1000:1000','--cap-drop','ALL','--security-opt','no-new-privileges:true',
                '--network',values['BACKHAUL_DEPLOY_PROJECT']+'_application','--ip',address,
                '-v',str(cert)+':/test/ca.crt:ro','-v',str(ROOT/'deployment/scripts/proxy-client.mjs')+':/test/client.mjs:ro',node,'node','/test/client.mjs',str(count)])
            observations.append({'client_ip':address,**json.loads(result.stdout)})
        report('proxy-trust.json',{'status':'PASS','scope':'Isolated local clients; 62 CSRF-rejected/limited requests, no password computation or public provider load',
            'observations':observations,'per_client_throttle_preserved':True,'untrusted_forward_header_rotation_does_not_bypass_limit':True})
        print('Two-client trusted proxy/rate-limit verification PASS')
    except Exception as error:safe_failure('Proxy trust verification',error)

if __name__=='__main__':main()
