#!/usr/bin/env python3
"""Run the backend Wrapper with project-local tooling/cache and optional local env."""
import os
from pathlib import Path
import subprocess
import sys

root = Path(__file__).resolve().parents[1]
env = os.environ.copy()
env_file = root / ".env"
if env_file.exists():
    for line in env_file.read_text().splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        key, separator, value = line.partition("=")
        if not separator or not key.replace("_", "").isalnum():
            raise SystemExit("Invalid local environment file syntax; values were not printed")
        if len(value) >= 2 and value[0] == value[-1] and value[0] in "\"'":
            value = value[1:-1]
        env.setdefault(key, value)

local_jdk = root / ".local-tools/jdk/jdk-21.0.13.1+2/Contents/Home"
if "JAVA_HOME" not in env and local_jdk.exists():
    env["JAVA_HOME"] = str(local_jdk)
env.setdefault("MAVEN_USER_HOME", str(root / ".local-tools/wrapper-cache"))
command = [
    str(root / "backend/mvnw"), "-B", "-ntp",
    "-s", str(root / "backend/.mvn/settings.xml"),
    "-Dmaven.repo.local=" + str(root / ".local-tools/m2"),
    *sys.argv[1:],
]
raise SystemExit(subprocess.call(command, cwd=root / "backend", env=env))
