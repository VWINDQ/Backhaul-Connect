#!/usr/bin/env python3
"""Create ignored local credentials once; never print or replace existing secrets."""
import base64
import os
from pathlib import Path
import secrets

root = Path(__file__).resolve().parents[1]
target = root / ".env"
if target.exists():
    raise SystemExit("Local .env already exists; no changes made")
text = (
    "MYSQL_USER=backhaul_app\n"
    f"MYSQL_PASSWORD={secrets.token_urlsafe(36)}\n"
    f"MYSQL_ROOT_PASSWORD={secrets.token_urlsafe(36)}\n"
    "MYSQL_PORT=13306\n"
    f"BACKHAUL_QUOTE_SECRET={base64.b64encode(secrets.token_bytes(32)).decode()}\n"
    "BACKHAUL_COOKIE_SECURE=false\n"
)
with os.fdopen(os.open(target, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "w") as file:
    file.write(text)
print("Created ignored .env with independent random credentials and mode 0600")
