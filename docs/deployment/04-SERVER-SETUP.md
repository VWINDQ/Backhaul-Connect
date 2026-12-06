# Server setup and prerequisites

Permanent cloud host **BLOCKED: no owner account/server**. These are operator instructions, not proof that a server/firewall/DNS has been provisioned. Initial combined VM planning2vCPU/4GiB; confirm actual headroom/disk before purchase or free-tier allocation. Pinned base manifests support AMD64/ARM64; actual runtime evidence currently ARM64 Docker Desktop.

For a future authorized Linux VM: verify current supported OS/security updates and provider quotas, create non-root SSH operator, key authentication, disable password/root SSH only after testing another session, restrict SSH to owner IP, permit public80/443 only, deny3306/8080 and Docker API, enable provider and host firewall, persistent disk, time synchronization and bounded log rotation. Docker group/socket grants root-equivalent host control. Never expose Docker socket to application containers. Do not execute firewall/SSH changes on an unidentified machine.

Check network subnet overlap before allocating172.30.90.0/24 and172.30.91.0/24; restore uses92/93. Check ports8089/9443 and seed13409 locally. `docker compose ... config --quiet`, disk free, image digests, independent credentials, correct synthetic project and public hostname are preflight gates. Do not dump resolved secrets during inspection.

Local rehearsal publishes only127.0.0.1:8089/9443; backend/MySQL have no published host ports. MySQL/Java/proxy run non-root with cap-drop ALL, read-only root filesystems and bounded tmpfs/memory/CPU/logs. Persistence is dedicated named volumes. `down` preserves volumes; never use `down -v`, prune or delete old data as setup/recovery. Existing development/demo instances stay untouched.

For temporary demonstration install only the checksum-verified official cloudflared version recorded in `tests/reports/phase9/tunnel-tool.json`. Point it solely at the dedicated HTTPS proxy, trust its local CA explicitly, and keep hostname validation enabled. Do not tunnel8080/3306, admin interfaces, unrelated services, or the development Vite server. No system trust store modification is required.
