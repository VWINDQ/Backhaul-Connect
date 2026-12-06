# Deployment runbook

See `tests/reports/phase9` for actual executed results; an instruction here is not evidence of remote deployment. Work from reviewed commit/clean checkout; full regression must pass independently of packaging (`-DskipTests` in Docker build does not execute tests). No application/dependency/schema downgrades.

```sh
git rev-parse HEAD
docker build --build-arg RELEASE_SHA="$(git rev-parse HEAD)" -f deployment/docker/backend.Dockerfile -t backhaul/backend:REVIEWED_SHA .
docker build --build-arg RELEASE_SHA="$(git rev-parse HEAD)" -f deployment/docker/proxy.Dockerfile -t backhaul/proxy:REVIEWED_SHA .
docker build -f deployment/docker/mysql.Dockerfile -t backhaul/mysql:REVIEWED_SHA .
```

Record inspected immutable image IDs, base digests, source commit/config hashes, architecture, migrations, build/runtime versions and timestamps. Build tools use approved checksum-pinned Maven distribution and actual `.local-tools/m2`; dependencies remain pinned. OS package indexes/build timestamps can change image bytes across rebuilds; retain tested image IDs rather than claiming byte-identical rebuilds. No secret build args or `.env` in context.

Fresh demo: generate private seed environment at an unused loopback port with approved `scripts/init-demo-env.py`; start fresh `compose.demo.yaml` MySQL, build runtime classpath and run approved `seed-synthetic-demo.py`. Only then start new deployment MySQL and explicitly import with `deployment/scripts/import-synthetic.py --source-env ... --confirm-fresh-synthetic`. Import rejects a nonempty target and does not create/drop/switch databases. Target DB/quote credentials remain independent. Never run seed against production/nonempty/remote data.

After configuring immutable image references:

```sh
docker compose --env-file deployment/.work/deployment.env -f deployment/compose/production.yaml -f deployment/compose/local.yaml up -d --wait
python3 deployment/scripts/security-smoke.py
python3 deployment/scripts/proxy-trust-test.py
python3 deployment/scripts/browser-smoke.py
```

Local overlay uses internal CA and loopback ports; public TLS gate is separate. Production Caddyfile supports owner-controlled hostname/ACME only after DNS, firewall and ownership approval. Temporary Quick Tunnel procedure is limited to selected synthetic stack; record exact random public URL, public TLS test and lifetime. Mac/network/process must stay running. No permanent cloud availability claim from a tunnel.

Administrator bootstrap is opt-in overlay only on trusted operator channel. Supply all three validated fields privately, never public default credentials. Existing admin must never be reset/reactivated by bootstrap. Remove fields/overlay after first provisioning; public registration supports Carrier/Shipper only. Recovery from lost admin access requires owner-reviewed operator procedure, not a public reset route or bypass of self/last-active safety.
