#!/usr/bin/env python3
"""Actual local session/RBAC/ownership/CSRF/quote checks; never print credentials/cookies/tokens."""
import argparse
import copy
import importlib.util
import json
from pathlib import Path
import urllib.error
import urllib.parse
import urllib.request
import uuid

ROOT = Path(__file__).resolve().parents[1]
SPEC = importlib.util.spec_from_file_location("contracts", ROOT / "tests/system-api-acceptance.py")
API = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(API)


def raw(session, method, path, body=None, headers=None):
    request = urllib.request.Request(session.base + "/api/v1" + path, method=method,
                                    headers={"Content-Type": "application/json", **(headers or {})},
                                    data=json.dumps(body).encode() if body is not None else None)
    try:
        response = session.http.open(request, timeout=15)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        data = json.loads(response.read())
        if response.status >= 400:
            assert set(data) == {"code", "message", "fieldErrors", "traceId"}
            assert response.headers.get("X-Trace-Id") == data["traceId"]
            assert response.headers.get("Cache-Control") == "no-store"
        return response.status, data


def cookie(session):
    jar = next(h.cookiejar for h in session.http.handlers if isinstance(h, urllib.request.HTTPCookieProcessor))
    return next((c.value for c in jar if c.name == "JSESSIONID"), None)


def run(base, values):
    schema = json.loads((ROOT / "backend/src/main/resources/openapi/phase5.json").read_text())
    records, checks = [], []

    def checked(name):
        checks.append({"scenario": name, "status": "PASS", "scope": "real HTTP/Spring Security/MySQL/FIXTURE"})

    admin, seed_carrier, seed_shipper = [API.Session(base, schema, records) for _ in range(3)]
    admin.login(values["BACKHAUL_DEMO_ADMIN_EMAIL"], values["BACKHAUL_DEMO_ADMIN_PASSWORD"])
    seed_carrier.login(values["BACKHAUL_DEMO_CARRIER_EMAIL"], values["BACKHAUL_DEMO_CARRIER_PASSWORD"])
    seed_shipper.login(values["BACKHAUL_DEMO_SHIPPER_EMAIL"], values["BACKHAUL_DEMO_SHIPPER_PASSWORD"])
    guest = API.Session(base, schema, records)
    guest.call("GET", "/me", expected=401)
    guest.call("GET", "/admin/users", expected=401)
    checked("guest protected resources denied without sensitive disclosure")
    total_before = admin.call("GET", "/admin/users")["total"]
    denied_registration = guest.call("POST", "/auth/register", {"name": "SYNTHETIC FORBIDDEN ADMIN", "email": f"forbidden-{uuid.uuid4()}@example.invalid",
               "password": str(uuid.uuid4()), "phone": "+66812345678", "role": "ADMINISTRATOR"}, 400)
    assert denied_registration["code"] == "VALIDATION_ERROR"
    assert admin.call("GET", "/admin/users")["total"] == total_before
    checked("public Administrator registration prohibited")
    bad_login = guest.call("POST", "/auth/login", {"email": values["BACKHAUL_DEMO_SHIPPER_EMAIL"], "password": str(uuid.uuid4())}, 401)
    checked("invalid credentials generic safe401")
    seed_shipper.call("GET", "/vehicles", expected=403)
    seed_shipper.call("POST", "/trips", {}, 403)
    seed_carrier.call("GET", "/requests", expected=403)
    admin.call("GET", "/bookings", expected=403)
    admin.call("GET", "/vehicles", expected=403)
    checked("Shipper Carrier Administrator role matrix enforced server-side")
    password = str(uuid.uuid4())
    carrier, shipper, stranger = [API.Session(base, schema, records) for _ in range(3)]
    identities = []
    for session, role in ((carrier, "CARRIER"), (shipper, "SHIPPER"), (stranger, "SHIPPER")):
        email = f"phase7-security-{uuid.uuid4()}@example.invalid"
        session.call("POST", "/auth/register", {"name": "SYNTHETIC SECURITY QA", "email": email,
                     "password": password, "phone": "+66812345678", "role": role}, 201)
        before = cookie(session)
        user = session.login(email, password)
        assert before and cookie(session) and before != cookie(session)
        identities.append((email, user))
    checked("real JSESSIONID rotates on successful login; values never recorded")
    owned_vehicle = seed_carrier.call("GET", "/vehicles?size=100")["items"][0]
    carrier.resource("GET", "vehicles", owned_vehicle["id"], expected=404)
    carrier.resource("PATCH", "vehicles", owned_vehicle["id"], {"rowVersion": owned_vehicle["rowVersion"], "maximumCapacity": {"weightKg": "1", "volumeM3": "1"}}, 404)
    assert seed_carrier.resource("GET", "vehicles", owned_vehicle["id"]) == owned_vehicle
    owned_request = next(r for r in seed_shipper.call("GET", "/requests?status=OPEN&size=100")["items"] if r["cargo"]["name"] == "SYNTHETIC DEMO OPEN MATCHING")
    shipper.resource("GET", "requests", owned_request["id"], expected=404)
    shipper.call("GET", f"/requests/{owned_request['id']}/matches", expected=404, template="/requests/{id}/matches")
    checked("foreign vehicle/request/matching object access404 and no mutation")
    profile_before = shipper.call("GET", "/me")
    status, missing = raw(shipper, "PATCH", "/me", {"rowVersion": profile_before["rowVersion"], "name": "SHOULD NOT WRITE"})
    assert status == 403 and missing["code"] == "FORBIDDEN"
    status, invalid = raw(shipper, "PATCH", "/me", {"rowVersion": profile_before["rowVersion"], "name": "SHOULD NOT WRITE"}, {"X-CSRF-TOKEN": "synthetic-invalid-value"})
    assert status == 403 and invalid["code"] == "FORBIDDEN"
    assert shipper.call("GET", "/me") == profile_before
    checked("missing and invalid CSRF403; profile/version unchanged; real filters")
    request_body = {k: copy.deepcopy(owned_request[k]) for k in ("cargo", "pickup", "dropoff", "earliestPickupAt", "latestPickupAt", "deliveryDeadlineAt", "budgetThb", "maxDetourKm")}
    request_body["cargo"]["name"] = "SYNTHETIC SECURITY QUOTE"
    request = shipper.call("POST", "/requests", request_body, 201)
    trip = next(t for t in seed_carrier.call("GET", "/trips?status=OPEN&size=100")["items"] if t["origin"]["label"].endswith(" A"))
    route = shipper.call("GET", f"/requests/{request['id']}/matches/{trip['id']}/route", template="/requests/{id}/matches/{tripId}/route")
    assert route["originalGeometry"] is None and route["newGeometry"] is None
    checked("preacceptance geometry redacted with explicit FIXTURE provenance")
    payload, signature = route["quoteToken"].split(".")
    tampered = payload + "." + ("A" if signature[0] != "A" else "B") + signature[1:]
    denied = shipper.call("POST", "/bookings", {"requestId": request["id"], "tripId": trip["id"], "quoteToken": tampered}, 409)
    assert denied["code"] == "STALE_QUOTE"
    assert shipper.resource("GET", "requests", request["id"])["status"] == "OPEN"
    assert shipper.call("GET", "/bookings")["total"] == 0
    checked("tampered quote rejected409 without booking/request mutation")
    stranger.call("POST", "/bookings", {"requestId": request["id"], "tripId": trip["id"], "quoteToken": route["quoteToken"]}, 404)
    checked("quote from another actor/request cannot authorize a booking")
    admin.command("admin/users", identities[1][1]["id"], "suspend")
    shipper.call("GET", "/me", expected=401)
    shipper.call("GET", "/me", expected=401)  # Stale cookie cannot recover the invalidated server session.
    suspended = API.Session(base, schema, records)
    failure = suspended.call("POST", "/auth/login", {"email": identities[1][0], "password": password}, 401)
    assert failure["message"] == bad_login["message"]
    checked("suspension invalidates active session on next protected request and blocks login generically")
    admin.command("admin/users", identities[1][1]["id"], "reactivate")
    fresh = API.Session(base, schema, records)
    fresh.login(identities[1][0], password)
    checked("reactivation permits a fresh authenticated session")
    fresh.call("POST", "/auth/logout", {}, 204)
    fresh.call("GET", "/me", expected=401)
    checked("logout invalidates protected session")
    return {"status": "PASS", "checks": checks, "caseCount": len(checks),
            "noPasswordsTokensCookieSessionValuesStored": True,
            "actualAuthorizationAndCsrfFilters": True, "productionHttps": "NOT_VERIFIED_LOCAL_HTTP_ONLY"}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:8081")
    parser.add_argument("--env-file", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    url = urllib.parse.urlsplit(args.base_url)
    if url.scheme != "http" or url.hostname not in ("127.0.0.1", "localhost") or url.username or url.password or url.path or url.query:
        raise SystemExit("Only an explicitly local synthetic origin is allowed")
    values = API.DEMO.read_demo_environment(args.env_file)
    if values.get("BACKHAUL_DEMO_SEED") != "SYNTHETIC_ONLY":
        raise SystemExit("Explicit synthetic environment required")
    try:
        result = run(args.base_url, values)
    except Exception as failure:
        location = API.traceback.extract_tb(failure.__traceback__)[-1]
        result = {"status": "FAIL", "exceptionType": type(failure).__name__, "testLocation": f"{Path(location.filename).name}:{location.lineno}",
                  "message": str(failure) if isinstance(failure, AssertionError) else "Sanitized security test failure"}
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + "\n")
    print(json.dumps(result))
    return 0 if result["status"] == "PASS" else 1


if __name__ == "__main__":
    raise SystemExit(main())
