# Release and rollback

Release inventory must bind source SHA, tested backend/proxy/MySQL image IDs/digests, external config hashes, migration versions, architecture, UTC time, target and smoke result. Mutable tags are build handles only. Inspect `release-manifest.json` for actual deployed references; do not infer that later documentation commits rebuilt existing images.

Manual gate: clean reviewed source + exact-head CI → private env/preflight → quiesced encrypted backup → record previous known-good IDs → update operator image references → `up -d --wait` → read-only health + bounded authenticated smoke → owner acceptance. Registry/host deployment credentials are not granted to PR workflows; no automatic merge/deploy. Keep private logs, remove credentials from public evidence.

For compatible app/config changes, point to recorded previous IDs and recreate only backend/proxy. In-memory sessions are lost on backend restart; acquire fresh login/CSRF and quotes. Database volume is retained. Controlled rehearsal uses two immutable deployment image variants with identical approved application logic and current schema, then switches back and verifies persistent records. This tests the rollback mechanism, not unknown future schema compatibility or a historical production release.

Do not assume image rollback reverses Flyway. If migrations are incompatible, stop release and assess forward fix or separately approved restore to a new instance. Explain writes lost since backup before any destructive recovery; never automatically overwrite active DB, downgrade migrations, run Flyway clean or delete volumes. A second image tag pointing at the same ID alone does not prove an actual rollback; record both tested IDs and transitions.
