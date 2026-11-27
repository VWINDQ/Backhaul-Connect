#!/usr/bin/env python3
"""Explicit operator-only, bounded OSRM/MySQL journey. Review provider policy before use."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--provider', required=True, help='Explicit reviewed server-configured provider origin, e.g. https://router.project-osrm.org')
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
backend = root / 'backend'
classpath_file = backend / 'target/smoke-classpath.txt'
if not classpath_file.exists():
    raise SystemExit('First run: python3 scripts/backend.py test-compile dependency:build-classpath -Dmdep.outputFile=target/smoke-classpath.txt -DincludeScope=test')
local_jdk = root / '.local-tools/jdk/jdk-21.0.13.1+2/Contents/Home'
java = str(Path(os.environ['JAVA_HOME']) / 'bin/java') if os.environ.get('JAVA_HOME') else str(local_jdk / 'bin/java') if local_jdk.exists() else shutil.which('java')
if not java:
    raise SystemExit('Java 21 required')
classpath = os.pathsep.join([str(backend / 'target/test-classes'), str(backend / 'target/classes'), classpath_file.read_text().strip()])
raise SystemExit(subprocess.call([java, '-Dbackhaul.routing.base-url=' + args.provider, '-cp', classpath,
                                'com.backhaulconnect.LiveBackendFlowSmoke'], cwd=backend))
