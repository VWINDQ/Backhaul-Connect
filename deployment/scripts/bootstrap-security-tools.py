#!/usr/bin/env python3
"""Download only pinned official tool archives and verify SHA-256 before safe extraction/execution."""
import hashlib
import argparse
import json
import platform
import tarfile
import urllib.request
from common import ROOT,report,safe_failure

def main():
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--tool',choices=['all','trivy','gitleaks'],default='all');args=parser.parse_args()
    try:
        suffix={('Darwin','arm64'):'darwin',('Linux','x86_64'):'linux'}.get((platform.system(),platform.machine()))
        if suffix is None:raise ValueError('Unsupported host platform; add explicitly verified official archive first')
        tools=json.loads((ROOT/'deployment/config/security-tools.json').read_text());records=[]
        for name,tool in tools.items():
            if args.tool!='all' and name!=args.tool:continue
            asset=next(a for a in tool['assets'] if ('macOS' in a['name'] or 'darwin' in a['name'])==(suffix=='darwin'))
            destination=ROOT/'.local-tools/security'/name/tool['version'];destination.mkdir(parents=True,exist_ok=True)
            archive=destination/asset['name']
            if not archive.exists():
                with urllib.request.urlopen(asset['browser_download_url'],timeout=60) as response:archive.write_bytes(response.read())
            digest=hashlib.sha256(archive.read_bytes()).hexdigest()
            if 'sha256:'+digest!=asset['digest']:raise ValueError('Archive checksum differs; execution refused')
            with tarfile.open(archive) as stream:stream.extractall(destination,filter='data')
            binary=destination/name;binary.chmod(0o755)
            records.append({'name':name,'version':tool['version'],'source':asset['browser_download_url'],'archive_sha256':digest,
                'binary_sha256':hashlib.sha256(binary.read_bytes()).hexdigest(),'platform':suffix,'checksum_verified':True})
        report('security-tool-bootstrap.json',{'status':'PASS','tools':records,'signature_verification':'GitHub official release archive SHA-256 checked; no independent Sigstore verification claimed'})
        print('Official pinned security tools downloaded/verified; no repository data uploaded')
    except Exception as error:safe_failure('Security tool bootstrap',error)

if __name__=='__main__':main()
