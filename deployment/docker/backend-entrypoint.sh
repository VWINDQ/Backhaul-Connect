#!/bin/sh
set -eu
fail() { printf '%s\n' 'Deployment configuration refused; verify private operator environment (values suppressed).' >&2; exit 1; }
[ "${BACKHAUL_COOKIE_SECURE:-}" = true ] || fail
[ "${#MYSQL_PASSWORD}" -ge 32 ] || fail
[ "${#BACKHAUL_QUOTE_SECRET}" -ge 44 ] || fail
[ "${#BACKHAUL_MIGRATION_PASSWORD}" -ge 32 ] || fail
case "${MYSQL_PASSWORD}" in *CHANGEME*|*placeholder*|*example*) fail ;; esac
case "${BACKHAUL_ROUTING_MODE:-}" in FIXTURE|LIVE|DISABLED) ;; *) fail ;; esac
exec java -Xms128m -Xmx384m -XX:MaxMetaspaceSize=192m -XX:ReservedCodeCacheSize=96m -XX:MaxDirectMemorySize=64m -Xss512k -XX:ActiveProcessorCount=2 -XX:+ExitOnOutOfMemoryError -jar /app/backend.jar
