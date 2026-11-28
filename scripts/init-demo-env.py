#!/usr/bin/env python3
"""Create an ignored synthetic-demo environment once; never replace or print credentials."""
import argparse
import base64
import os
from pathlib import Path
import secrets


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=Path(__file__).resolve().parents[1] / ".env.demo")
    parser.add_argument("--port", type=int, default=13307)
    args = parser.parse_args()
    if not 1024 <= args.port <= 65535:
        parser.error("Use a local unprivileged port (1024–65535)")
    instance = secrets.token_hex(4)
    values = {
        "BACKHAUL_DEMO_INSTANCE": instance,
        "BACKHAUL_DEMO_DB_NAME": "backhaul_demo_" + instance,
        "BACKHAUL_DEMO_DB_PORT": str(args.port),
        "BACKHAUL_DEMO_DB_URL": f"jdbc:mysql://127.0.0.1:{args.port}/backhaul_demo_{instance}",
        "BACKHAUL_DEMO_DB_USER": "backhaul_demo",
        "BACKHAUL_DEMO_DB_PASSWORD": secrets.token_urlsafe(36),
        "BACKHAUL_DEMO_ROOT_PASSWORD": secrets.token_urlsafe(36),
        "BACKHAUL_DEMO_QUOTE_SECRET": base64.b64encode(secrets.token_bytes(32)).decode(),
        "BACKHAUL_DEMO_SEED": "SYNTHETIC_ONLY",
    }
    for role in ["CARRIER", "SHIPPER", "ADMIN"]:
        values[f"BACKHAUL_DEMO_{role}_EMAIL"] = f"demo-{role.lower()}-{instance}@example.invalid"
        values[f"BACKHAUL_DEMO_{role}_PASSWORD"] = secrets.token_urlsafe(24)
        values[f"BACKHAUL_DEMO_{role}_PHONE"] = "+66812345678"  # Synthetic test contact only; never send messages.
    content = "# SYNTHETIC DEMO ONLY. Private generated login/DB credentials. Never commit.\n"
    content += "\n".join(f"{key}={value}" for key, value in values.items()) + "\n"
    try:
        descriptor = os.open(args.output, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    except FileExistsError:
        raise SystemExit("Demo environment already exists; no changes made") from None
    with os.fdopen(descriptor, "w") as stream:
        stream.write(content)
    print("Created a new synthetic-demo environment with independent random credentials and mode 0600; values were not printed")


if __name__ == "__main__":
    main()
