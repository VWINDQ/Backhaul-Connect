#!/usr/bin/env python3
"""Test-only loopback pass-through: one LIVE journey, max six public-coordinate OSRM calls."""
import http.server
import json
from pathlib import Path
import time
import urllib.request
import urllib.error

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "tests/reports/phase7/7.3/live-provider-requests.json"
PUBLIC = "https://routing.openstreetmap.de/routed-car"
ORIGIN = "13.388860,52.517037"
PICKUP = "13.397634,52.529407"
DROPOFF = "13.428555,52.523219"
DESTINATION = "13.419776,52.500310"
ALLOWED = {f"/route/v1/driving/{ORIGIN};{DESTINATION}", f"/route/v1/driving/{ORIGIN};{PICKUP};{DROPOFF};{DESTINATION}"}
events = []
previous = None


class Proxy(http.server.BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def do_GET(self):
        global previous
        if self.path.split("?")[0] not in ALLOWED or len(events) >= 6:
            self.send_error(403, "Outside the reviewed six-call public-coordinate smoke budget")
            return
        now = time.monotonic()
        gap = None if previous is None else now - previous
        if gap is not None and gap < 1:
            self.send_error(429, "Public provider pacing would exceed one request per second")
            return
        previous = now
        record = {"sequence": len(events) + 1, "gapSeconds": gap, "provider": PUBLIC,
                  "publicBerlinCoordinatesOnly": True, "status": "IN_PROGRESS"}
        events.append(record)
        try:
            request = urllib.request.Request(PUBLIC + self.path, headers={"Accept": "application/json",
                         "User-Agent": "Backhaul-Connect/0.1 (+https://github.com/VWINDQ/Backhaul-Connect)"})
            with urllib.request.urlopen(request, timeout=10) as response:
                body = response.read(2_000_001)
                if len(body) > 2_000_000:
                    raise ValueError("Provider response exceeds approved bound")
                record.update(status="PASS", httpStatus=response.status)
                self.send_response(response.status)
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)  # Actual provider bytes, no fabricated metrics/geometry or fallback.
        except (OSError, urllib.error.URLError, ValueError) as failure:
            record.update(status="FAILED", exceptionType=type(failure).__name__)
            self.send_error(503, "Reviewed LIVE provider unavailable; no retry/fallback")
        finally:
            OUT.parent.mkdir(parents=True, exist_ok=True)
            OUT.write_text(json.dumps({"scope": "single bounded LIVE smoke, not load/capacity/performance testing",
                    "maximumProviderCalls": 6, "credentialsCookiesForwarded": False,
                    "events": events}, indent=2) + "\n")


if __name__ == "__main__":
    with http.server.HTTPServer(("127.0.0.1", 8093), Proxy) as server:
        print("Reviewed LIVE relay ready on loopback8093, max6 sequential calls, strict public-coordinate allowlist", flush=True)
        server.serve_forever()
