#!/usr/bin/env python3
"""Run an explicit, local-only synthetic seed in a fresh backhaul_demo_* schema. Never resets data."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess


def read_demo_environment(path):
    """Strict data parser; does not execute shell, expand variables or read normal .env."""
    if path.stat().st_mode & 0o077:
        raise ValueError("Demo environment must be private (chmod 600)")
    values = {}
    for raw in path.read_text().splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        key, separator, value = line.partition("=")
        if not separator or not key.startswith("BACKHAUL_DEMO_") or not key.replace("_", "").isalnum() or key in values:
            raise ValueError("Invalid demo environment syntax; values were not printed")
        if len(value) >= 2 and value[0] == value[-1] and value[0] in "\"'":
            value = value[1:-1]
        values[key] = value
    return values


def main():
    root = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--env-file", type=Path, default=root / ".env.demo")
    args = parser.parse_args()
    try:
        values = read_demo_environment(args.env_file)
    except (OSError, ValueError) as error:
        raise SystemExit("Demo environment unavailable/invalid; create a private .env.demo with init-demo-env.py") from None
    # Preserve the operator's explicit environment overrides; never load normal development .env.
    env = os.environ.copy()
    for key, value in values.items():
        env.setdefault(key, value)
    classpath_file = root / "backend/target/demo-classpath.txt"
    if not classpath_file.exists():
        raise SystemExit("Build first: python3 scripts/backend.py -DskipTests package dependency:build-classpath -Dmdep.outputFile=target/demo-classpath.txt -DincludeScope=runtime")
    local_jdk = root / ".local-tools/jdk/jdk-21.0.13.1+2/Contents/Home"
    java = str(Path(env["JAVA_HOME"]) / "bin/java") if env.get("JAVA_HOME") else str(local_jdk / "bin/java") if local_jdk.exists() else shutil.which("java")
    if not java:
        raise SystemExit("Java 21 required")
    classpath = os.pathsep.join([str(root / "backend/target/classes"), classpath_file.read_text().strip()])
    raise SystemExit(subprocess.call([java, "-cp", classpath, "com.backhaulconnect.demo.SyntheticDemoSeed"],
                                    cwd=root / "backend", env=env))


if __name__ == "__main__":
    main()
