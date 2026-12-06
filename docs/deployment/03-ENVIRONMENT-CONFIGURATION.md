# Environment configuration

ใช้ deployment-specific environment เท่านั้น ไม่แก้ `.env`/`.env.demo` หรือ Vite/backend defaults. `deployment/config/environment.example` เป็นรายการ placeholder ไม่ใช่ credentials ที่ใช้งานได้.

```sh
python3 deployment/scripts/init-environment.py
docker compose --env-file deployment/.work/deployment.env -f deployment/compose/production.yaml -f deployment/compose/local.yaml config --quiet
```

Generator ใช้ exclusive create0600, random independent root/app/migration passwords, base64 HMAC secret48bytes และ backup key แยกจาก DB/quotes. หากมีไฟล์แล้วจะไม่ overwrite. หลัง build ให้ operator เปลี่ยน image values เป็น recorded immutable image IDs ก่อน release. ไม่แสดง expanded `compose config`, `docker inspect Config.Env`, shell tracing หรือ process environment ใน public report.

| Variables | Purpose / handling |
|---|---|
| `BACKHAUL_DEPLOY_MARKER`, `BACKHAUL_DEPLOY_PROJECT` | Dedicated synthetic identity; scripts reject another target |
| `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` | Private database and runtime DML-only principal |
| `MYSQL_ROOT_PASSWORD` | Operator/socket only; never passed to backend |
| `BACKHAUL_MIGRATION_USER/PASSWORD` | Separate schema migration principal; scope only dedicated database |
| `BACKHAUL_QUOTE_SECRET` | Signed quote key; never frontend/build argument; rotation invalidates outstanding quotes |
| `BACKHAUL_COOKIE_SECURE` | Mandatory true; no HTTP login workaround |
| `BACKHAUL_ROUTING_MODE/BASE_URL` | Explicit FIXTURE selected; LIVE requires separate provider approval, no silent fallback |
| `BACKHAUL_BACKEND_IMAGE/PROXY_IMAGE/MYSQL_IMAGE` | Immutable reviewed release references, not latest |
| `BACKHAUL_PUBLIC_HOST`, bind/ports | Approved host; local default loopback8089/9443; permanent80/443 only after ownership/firewall gates |
| `BACKHAUL_ADMIN_EMAIL/PASSWORD/PHONE` | Optional operator-only bootstrap overlay; normal deployment supplies blanks |

Backup key is a separate private file, never encrypted artifact metadata. Keep an owner-controlled copy outside the host before claiming recoverability after host loss. Local-only copies do not establish offsite backup. Spring config is external `application-deployment.yaml`; `ddl-auto=validate`, Flyway enabled/clean disabled, UTC, READ_COMMITTED, bounded pools/JVM. Required missing/weak secrets fail startup; do not weaken validation to get a green deployment.

Demo role credentials are generated separately under ignored `.work/demo-accounts.env`; deliver privately through owner-controlled channel only. No public Administrator credentials. Secrets are runtime environment variables visible to trusted host/Docker operators, not a managed secret vault; Docker socket access is privileged. Do not commit plaintext env/dumps/keys, screenshots of credentials, browser storage states or traces.
