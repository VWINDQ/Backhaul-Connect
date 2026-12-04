#!/usr/bin/env python3
"""Start only a loopback FIXTURE acceptance backend using an explicit private synthetic environment."""
import argparse
import base64
import importlib.util
import os
from pathlib import Path
import re
import shutil
import subprocess
from urllib.parse import urlsplit


def main():
    root = Path(__file__).resolve().parents[2]
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--env-file', type=Path, required=True)
    parser.add_argument('--jar', type=Path, default=root / 'backend/target/backend-0.0.1.jar')
    parser.add_argument('--port', type=int, default=8081, choices=range(8081, 8091))
    args = parser.parse_args()
    spec = importlib.util.spec_from_file_location('acceptance_demo_env', root / 'scripts/seed-synthetic-demo.py')
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    try:
        values = module.read_demo_environment(args.env_file)
        url = values['BACKHAUL_DEMO_DB_URL']
        parsed = urlsplit(url.removeprefix('jdbc:'))
        if (values.get('BACKHAUL_DEMO_SEED') != 'SYNTHETIC_ONLY' or not url.startswith('jdbc:mysql://')
                or parsed.hostname != '127.0.0.1' or not parsed.port or parsed.username or parsed.password
                or parsed.query or parsed.fragment or not re.fullmatch(r'/backhaul_demo_[a-z0-9]+', parsed.path)
                or parsed.path[1:] != values['BACKHAUL_DEMO_DB_NAME']
                or len(base64.b64decode(values['BACKHAUL_DEMO_QUOTE_SECRET'], validate=True)) < 32):
            raise ValueError('Invalid isolated configuration')
        if not args.jar.is_file():
            raise ValueError('Build the backend JAR first')
    except (OSError, KeyError, ValueError):
        raise SystemExit('Refused invalid/private synthetic configuration or missing JAR; values not printed') from None
    local_java = root / '.local-tools/jdk/jdk-21.0.13.1+2/Contents/Home/bin/java'
    java = str(Path(os.environ['JAVA_HOME']) / 'bin/java') if os.environ.get('JAVA_HOME') else str(local_java) if local_java.is_file() else shutil.which('java')
    if not java:
        raise SystemExit('Java21 required')
    # Remove all inherited Spring/security/provider/bootstrap overrides; credentials stay in process env.
    env = {key: value for key, value in os.environ.items()
           if not key.startswith(('BACKHAUL_', 'MYSQL_', 'SPRING_', 'SERVER_'))}
    env.update(BACKHAUL_DB_URL=url + '?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true',
               MYSQL_USER=values['BACKHAUL_DEMO_DB_USER'], MYSQL_PASSWORD=values['BACKHAUL_DEMO_DB_PASSWORD'],
               BACKHAUL_QUOTE_SECRET=values['BACKHAUL_DEMO_QUOTE_SECRET'], BACKHAUL_ROUTING_MODE='FIXTURE',
               SPRING_PROFILES_ACTIVE='synthetic-demo', SERVER_ADDRESS='127.0.0.1', SERVER_PORT=str(args.port))
    return subprocess.call([java, '-jar', str(args.jar.resolve())], cwd=root, env=env)


if __name__ == '__main__':
    raise SystemExit(main())
