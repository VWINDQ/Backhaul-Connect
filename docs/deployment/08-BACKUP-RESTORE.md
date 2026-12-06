# Backup and restore runbook

Only dedicated `SYNTHETIC_PHASE9` environments are accepted by this operator tooling. It does not provide an automatic restore over real production. Credentials and key files must be0600. Quiesce writes (stop proxy/backend, retain MySQL) and explicitly confirm:

```sh
python3 deployment/scripts/backup.py create --confirm-quiesced --env-file deployment/.work/deployment.env --key deployment/.work/deployment.backup-key --artifact deployment/.work/backups/RELEASE_TIMESTAMP.sql.gz.enc
```

Dump: InnoDB single-transaction/quick/no-tablespaces/GTID-off, no DROP TABLE/CREATE DATABASE/USE, compressed then encrypted AES-256-CBC OpenSSL PBKDF2-SHA256 with independent encrypt-then-HMAC-SHA256. Metadata authenticates ciphertext hash/size, source/schema identity, Flyway history hash/counts and time; key derivation salt is public, key remains private. Counts before/after reject detectable concurrent writes; operator quiescence is required, not inferred from matching counts alone. SHA-256 alone is not authenticity. Backups stay outside web root/Git; restricted files/keys, no SQL/logging secrets. Current tool buffers a small synthetic dump in operator memory; large production datasets need reviewed streaming tooling.

Create another environment with `init-environment.py --output deployment/.work/restore.env`. Start only its MySQL with `production.yaml` + `restore.yaml`; never pass restore overlay to active project. No published DB port. The restore script checks HMAC/checksum **before SQL**, rejects nonempty target and destructive/switching SQL, then compares table counts/Flyway snapshot:

```sh
python3 deployment/scripts/backup.py restore --env-file deployment/.work/restore.env --key deployment/.work/deployment.backup-key --artifact deployment/.work/backups/RELEASE_TIMESTAMP.sql.gz.enc
```

Then verify foreign keys, booking active uniqueness/state/capacity, active admin, actual startup and representative authenticated reads/writes against restored backend. A dump's existence or count comparison alone does not establish full restore readiness. See actual restore report for measured duration/bytes and checks; no offsite backup exists unless separately verified.

Proposed operator policy, not a configured paid service: backup before releases/migrations and daily during active hosted use; retain7daily+4weekly if measured disk/budget permits. Monitor age/free disk and manually review retention; no automatic deletion enabled. Keep encrypted copy offsite and independent key through owner-controlled custody before claiming host-loss recovery. Rotate credentials through owner procedure; retain appropriate historical key for old backups, never put it beside publicly accessible artifacts. Restore over newer writes can lose data and requires explicit owner approval; never delete Docker volumes as rollback.
