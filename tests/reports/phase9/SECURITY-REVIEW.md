# Phase 9 security review — 2026-12-06

สถานะ **PARTIAL / public release gate OPEN**. Local HTTPS/session/CSRF/proxy tests ผ่าน แต่ยังไม่มี public trusted HTTPS URL และยังมี2 High advisories ใน Caddy binary ที่ไม่ได้ waive. Scanner inventory ไม่ใช่ exploit reproduction หรือข้อสรุปว่า reachable/non-exploitable.

| Image | Before High / Critical | Hardened High / Critical | Other remaining findings |
|---|---|---|---|
| Backend | 0 /0 | 0 /0 | 79 Medium,15 Low |
| Proxy | 9 /0 | 2 /0 | 8 Medium,1 Unknown |
| MySQL | 42 /2 | 0 /0 | 7 Medium |

Actual Trivy0.77.0 scans use official Aqua vulnerability/Java DB, same local DB cache for before/after, no ignore list or automatic retries. Details: `container-vulnerabilities-before-*.json` and current `container-vulnerabilities-*.json`. Original results are retained, not silently replaced. No claim that all reported vulnerabilities have been fixed.

Deployment-only corrections: pinned official Alpine busybox1.37.0-r32 and OpenSSL3.5.10-r0 maintenance packages; kept Caddy2.11.9 binary. MySQL official image included unused mysql-shell8.4.10 with bundled Python packages and root-only gosu. Removed both; classic mysql/mysqldump/server remain8.4.13.1. SQLite is needed by libdnf/GnuPG, so removal attempts were rejected by dependency solver (two failed builds retained privately); final image keeps that chain with pinned sqlite-libs3.34.1-12.el9_9 maintenance fix. No `--nodeps`, forced dependency removal, schema/engine/app version change or runtime root override. Fresh initialization, empty-target restore, existing data-volume startup and authenticated reads/writes verified on the hardened image. Component removal eliminates shipped affected code; it does not patch those upstream projects' underlying CVEs.

Remaining proxy High findings:

- CVE-2026-116587, go-jose/v3 v3.0.5; scanner lists no fixed version in that line. Advisory concerns crafted RSA JWK parameters. [Upstream correction](https://github.com/go-jose/go-jose/commit/a0111f82742fa92bceec9ede40845e73319e6230).
- CVE-2026-78661, golang.org/x/net v0.60.0; reported fixed0.62.0, crafted HTML parsing issue. [Go upstream correction](https://go.dev/cl/849365).

They are compiled into Caddy, not the approved Java/React application. No independent reachability proof or exploit test established here. Do not infer safety from a private network or mark them FIXED. Before unrestricted public release, review a verified vendor-patched Caddy artifact or separately reviewed rebuild/upgrade, rerun scanner/TLS/API/browser checks, and obtain owner approval for material changes or a specifically justified residual-risk decision. Current task does not automatically accept the findings. Public deployment remains blocked independently by provider provisioning429/no account.

Npm audit exit1 reports one Low dev-only minimatch11.0.9 under typescript-eslint; lockfile marks `dev:true`. [GHSA-3924-r96c-gp9w](https://github.com/advisories/GHSA-3924-r96c-gp9w) identifies patched11.0.10. Runtime proxy contains static dist, not node_modules/Node build tools. Approved frontend lockfile remains byte-identical; no silent audit fix. This is a developer-tooling follow-up, not an owner waiver or a claim that exploitability was demonstrated.

Controls actually exercised locally: Secure/HttpOnly/Lax cookie, session ID and CSRF rotation, missing/stale-token403, sequential authenticated token initialization then concurrent201 writes, role403/ownership404, self-suspension409, no-store private API, sensitive-path404, explicit fixed-hop trust and two-client auth throttling with spoofed forwarding headers. Existing172 tests retain booking/admin concurrency and business write guard. Default-page uncaught JS/CSP/mixed-content diagnostics are additionally required by final production browser harness; see actual final browser report rather than assuming this sentence proves PASS.

Initial operator probe accidentally printed an anonymous CSRF value in tool output. No session identifier/password was printed or committed; that anonymous context was discarded. Subsequent helpers report only categorical events/status/trace IDs and never token/body values. This handling error is recorded without reproducing the value. No browser HAR, storage state, session or signed quote is exported.

Limitations: host-level Linux SSH/firewall/patching, offsite backup/key custody, permanent account/region capacity, public TLS/HSTS/renewal and external LIVE routing are not verified. In-memory sessions and single-instance restrictions remain approved. No actual Safari/Edge/VoiceOver/human-usability execution in this round. NFR-20 remains WAIVED/humans0. Security scanning is advisory evidence, not a penetration-test certification.
