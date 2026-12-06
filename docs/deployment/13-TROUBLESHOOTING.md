# Troubleshooting

| Symptom | Safe diagnosis / response |
|---|---|
| MySQL init stops | Inspect restricted logs and image-owned init permissions; partially initialized volume is retained. Never reset/drop to hide failure. Use a fresh explicit project for rehearsal. |
| Java/proxy permission denied | Check directory traversal0555 versus file0444, UID/GID and bounded writable tmpfs/volumes. Do not run everything root. |
| Health UP but DB unavailable | App health is read-only liveness; inspect private DB connectivity/Flyway separately. Do not expose DB port. |
| Several clients share429 | Verify unique application-network alias and fixed trusted hop; do not trust arbitrary forwarding headers. Temporary tunnel can legitimately aggregate IPs. |
| API/env URL shows SPA HTML | Verify API/sensitive handles precede catch-all. Check built image/config hash, not merely source file. |
| CSRF403 afterlogin/tabchange | One awaited authenticated token initialization;reload currentidentity. No automaticretry/CSRFdisable. Never paste token/session in issue. |
| Login fails after restart | In-memory sessions lost;login again. Bootstrap never resets existing accounts. Do not add public recovery endpoint. |
| Backup restore refuses | Check key/HMAC/checksum/empty dedicated target and environment marker. Never useDROP/overwrite to defeat guard. Preserve failure evidence. |
| Quote409/expiry | Re-fetchcurrentstateandquote;serverremainsauthoritative. Donotresubmitblindly. |
| FIXTURE unavailable | Check exact approved tuple/schedule;unknownroutefailsclosed. No fabricatedroute/LIVEfallback. |
| Local certificate warning | InternalCAisnotpublictrust;testonlyexplicitCA/pin. DonotdisableTLSvalidationglobally. Publicoriginrequiresactualtrustedchain. |
| Tunnel stops | Mac/network/processmuststayalive;newrandomURLpossible. Notindependentpermanenthosting. RecheckpublicTLSandsmokeafterrestarting. |
| Maven Central429 | Preserve incident;approvedcacheuses.local-tools/m2. Nountrustedmirror/downgrade/testretry. |

Public incident template: source/release SHA, time/timezone, sanitized path/method/status/error code/trace ID, exception category, completed checks, affected scope and remaining unknowns. Exclude passwords, accounts/session identifiers, CSRF, signed quotes, SQL dumps, keys, absolute personal filesystem paths and browser traces. Never claim a cause/fix without reproduced evidence.
