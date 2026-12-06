# Lightweight operational monitoring

Budget0THB: manual read-only checks and bounded local reporting; no paid dashboard/alert service or fabricated uptime SLA. `deployment/scripts/monitor.py` collects sanitized container health/restarts, CPU/memory, image IDs, DB connectivity/connections, disk and backup age without secrets. Endpoint `/api/v1/health` only says app UP; it is not a DB transaction/provider-capacity probe. Verify DB separately through private operator socket. No actuator/admin port exposed.

Proposed operator cadence while demo active: check before presentation, after release and daily; disk/backup age and restart changes need owner investigation. Warnings: unhealthy container, repeated restarts, storage<20%free, missing/stale>26hbackup, memory approaching limit or unexpected DB connection growth. Thresholds are operational suggestions, not new business/NFR requirements or proof of full monitoring coverage.

Docker log rotation10MB×3/service; status audit remains approved committed audit. Logs must not include credentials/session IDs/CSRF/signed quotes. Do not enable verbose request-body/auth-header logging. Public incident evidence uses status/error code/trace ID/exception category only; private operator logs require redaction before sharing.

Record actual startup/REST/CPU/RSS smoke from rehearsal separately from Phase8's controlled routing benchmark. No extrapolation to cloud or external LIVE capacity; no uptime percentage from a short observation. Temporary tunnel exits, Mac sleep/network loss and regenerated URL are expected availability limitations. Daily backup/offsite/alerts are not claimed active merely because documented. Host patching/security updates require owner maintenance window and fresh tested immutable images.
