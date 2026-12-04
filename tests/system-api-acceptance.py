#!/usr/bin/env python3
"""Exercise all approved operations against an explicitly isolated synthetic local server."""
import argparse
import copy
from datetime import datetime, timedelta, timezone
import http.cookiejar
import importlib.util
import json
from pathlib import Path
import re
import traceback
import urllib.error
import urllib.parse
import urllib.request
import uuid
from jsonschema import Draft202012Validator, FormatChecker

ROOT = Path(__file__).resolve().parents[1]
SPEC = importlib.util.spec_from_file_location("demo", ROOT / "scripts/seed-synthetic-demo.py")
DEMO = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(DEMO)


class Session:
    def __init__(self, base, schema, records):
        self.base, self.schema, self.records = base, schema, records
        self.http = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.csrf = None

    def call(self, method, path, body=None, expected=200, template=None):
        if body is not None and self.csrf is None:
            self.csrf = self.call("GET", "/auth/csrf")
        headers = {"Content-Type": "application/json"} if body is not None else {}
        if body is not None:
            headers[self.csrf["headerName"]] = self.csrf["token"]
        request = urllib.request.Request(self.base + "/api/v1" + path, method=method, headers=headers,
                                        data=None if body is None else json.dumps(body).encode())
        try:
            response = self.http.open(request, timeout=20)
        except urllib.error.HTTPError as failure:
            response = failure
        with response:
            raw = response.read()
            data = json.loads(raw) if raw else None
            code = response.status
            assert code == expected, f"{method} {template or path.split('?')[0]}: HTTP {code}, expected {expected}"
            operation_path = "/api/v1" + (template or path.split("?")[0])
            definition = self.schema["paths"][operation_path][method.lower()]
            result = definition["responses"][str(code)]
            if "$ref" in result:
                result = self.schema["components"]["responses"][result["$ref"].split("/")[-1]]
            shape = result.get("content", {}).get("application/json", {}).get("schema")
            if shape:
                validator = Draft202012Validator({**shape, "components": self.schema["components"]}, format_checker=FormatChecker())
                failures = list(validator.iter_errors(data))
                assert not failures, f"{definition['operationId']}: response schema mismatch (details withheld)"
            if body is not None and expected < 400 and "requestBody" in definition:
                shape = definition["requestBody"]["content"]["application/json"]["schema"]
                validator = Draft202012Validator({**shape, "components": self.schema["components"]}, format_checker=FormatChecker())
                assert validator.is_valid(body), f"{definition['operationId']}: request schema mismatch"
            if code >= 400:
                assert set(data) == {"code", "message", "fieldErrors", "traceId"}
                assert response.headers.get("X-Trace-Id") == data["traceId"]
            if operation_path != "/api/v1/health":
                assert response.headers.get("Cache-Control") == "no-store"
            self.records.append({"method": method, "path": operation_path,
                                 "operationId": definition["operationId"], "httpStatus": code,
                                 "requestResponseSchema": "PASS"})
            if path == "/auth/login" and code == 200:
                self.csrf = None  # Await one post-login initialization before writes.
            return data

    def login(self, email, password):
        return self.call("POST", "/auth/login", {"email": email, "password": password})

    def resource(self, method, collection, identifier, body=None, expected=200):
        return self.call(method, f"/{collection}/{identifier}", body, expected, f"/{collection}/{{id}}")

    def command(self, collection, identifier, action, expected=200):
        return self.call("POST", f"/{collection}/{identifier}/{action}", {}, expected,
                         f"/{collection}/{{id}}/{action}")


def normalized(value):
    if isinstance(value, dict):
        result = {}
        for key, child in value.items():
            if key == "required" and child == []:
                continue
            result[key] = sorted(child, key=lambda item: json.dumps(item, sort_keys=True)) if key in ("required", "enum", "type") and isinstance(child, list) else normalized(child)
        return result
    if isinstance(value, list):
        return [normalized(child) for child in value]
    return value


def run(base, values):
    original = json.loads((ROOT / "backend/src/main/resources/openapi/phase5.json").read_text())
    records = []
    admin = Session(base, original, records)
    # Authenticate the random seeded Administrator before creating anything; wrong target fails closed.
    admin.login(values["BACKHAUL_DEMO_ADMIN_EMAIL"], values["BACKHAUL_DEMO_ADMIN_PASSWORD"])
    with admin.http.open(base + "/v3/api-docs", timeout=20) as response:
        live = json.load(response)
    inventory = {(method.upper(), path) for path, operations in live["paths"].items()
                 for method in operations if method in {"get", "post", "patch", "put", "delete"}}
    approved = {(method.upper(), path) for path, operations in original["paths"].items()
                for method in operations if method in {"get", "post", "patch", "put", "delete"}}
    assert inventory == approved and len(approved) == 42
    assert normalized(live["components"]["schemas"]) == normalized(original["components"]["schemas"]), "Semantic schema differences after unordered required/enum/type normalization"
    seed_carrier, seed_shipper = Session(base, original, records), Session(base, original, records)
    seed_carrier.login(values["BACKHAUL_DEMO_CARRIER_EMAIL"], values["BACKHAUL_DEMO_CARRIER_PASSWORD"])
    seed_shipper.login(values["BACKHAUL_DEMO_SHIPPER_EMAIL"], values["BACKHAUL_DEMO_SHIPPER_PASSWORD"])
    trip_seed = next(t for t in seed_carrier.call("GET", "/trips?size=100")["items"] if t["origin"]["label"].endswith(" A"))
    request_seed = next(r for r in seed_shipper.call("GET", "/requests?size=100")["items"] if r["cargo"]["name"] == "SYNTHETIC DEMO OPEN MATCHING")
    actor_password = str(uuid.uuid4())
    carrier, shipper = Session(base, original, records), Session(base, original, records)
    users = []
    for session, role in ((carrier, "CARRIER"), (shipper, "SHIPPER")):
        email = f"phase7-contract-{uuid.uuid4()}@example.invalid"
        session.call("POST", "/auth/register", {"name": "SYNTHETIC PHASE7 CONTRACT", "email": email,
                     "password": actor_password, "phone": "+66812345678", "role": role}, 201)
        user = session.login(email, actor_password)
        users.append(user)
        profile = session.call("GET", "/me")
        session.call("PATCH", "/me", {"rowVersion": profile["rowVersion"], "name": "SYNTHETIC PHASE7 UPDATED"})
    vehicle_body = {"licensePlate": "PH7-" + uuid.uuid4().hex[:12], "vehicleType": "TRUCK",
                    "maximumCapacity": {"weightKg": "1000.000", "volumeM3": "5.000"},
                    "supportedCargo": ["GENERAL", "AGRICULTURAL"]}
    vehicle = carrier.call("POST", "/vehicles", vehicle_body, 201)
    carrier.call("GET", "/vehicles?page=0&size=2")
    vehicle = carrier.resource("GET", "vehicles", vehicle["id"])
    carrier.resource("PATCH", "vehicles", vehicle["id"], {"rowVersion": vehicle["rowVersion"], "supportedCargo": ["GENERAL", "AGRICULTURAL"]})
    spare_vehicle = carrier.call("POST", "/vehicles", {**vehicle_body, "licensePlate": "PH7-" + uuid.uuid4().hex[:12]}, 201)
    spare_trip_vehicle = carrier.call("POST", "/vehicles", {**vehicle_body, "licensePlate": "PH7-" + uuid.uuid4().hex[:12]}, 201)
    carrier.command("vehicles", spare_vehicle["id"], "deactivate")
    trip_body = {key: copy.deepcopy(trip_seed[key]) for key in ("origin", "destination", "departureAt", "latestArrivalAt", "advertisedCapacity", "maxDetourKm", "basePriceThb", "detourRateThbPerKm")}
    bangkok = timezone(timedelta(hours=7))
    for key in ("departureAt", "latestArrivalAt"):
        trip_body[key] = datetime.fromisoformat(trip_body[key]).astimezone(bangkok).isoformat(timespec="microseconds")
    trip = carrier.call("POST", "/trips", {**trip_body, "vehicleId": vehicle["id"]}, 201)
    assert trip["departureAt"] == trip_seed["departureAt"], "Bangkok offset input must round-trip as canonical UTC"
    carrier.call("GET", "/trips?status=OPEN&page=0&size=2")
    trip = carrier.resource("GET", "trips", trip["id"])
    carrier.resource("PATCH", "trips", trip["id"], {"rowVersion": trip["rowVersion"], "basePriceThb": trip["basePriceThb"]})
    spare_trip = carrier.call("POST", "/trips", {**trip_body, "vehicleId": spare_trip_vehicle["id"]}, 201)
    carrier.command("trips", spare_trip["id"], "cancel")
    blocked = admin.command("admin/users", users[0]["id"], "suspend", 409)
    assert blocked["code"] == "ACCOUNT_HAS_OPEN_WORK"
    self_denied = admin.command("admin/users", admin.call("GET", "/me")["id"], "suspend", 409)
    assert self_denied["code"] == "INVALID_STATE"
    request_body = {key: copy.deepcopy(request_seed[key]) for key in ("cargo", "pickup", "dropoff", "earliestPickupAt", "latestPickupAt", "deliveryDeadlineAt", "budgetThb", "maxDetourKm")}
    request_body["cargo"]["name"] = "SYNTHETIC PHASE7 CONTRACT CARGO"
    for key in ("earliestPickupAt", "latestPickupAt", "deliveryDeadlineAt"):
        request_body[key] = datetime.fromisoformat(request_body[key]).astimezone(bangkok).isoformat(timespec="microseconds")
    request = shipper.call("POST", "/requests", request_body, 201)
    assert request["earliestPickupAt"] == request_seed["earliestPickupAt"]
    shipper.call("GET", "/requests?status=OPEN&page=0&size=2")
    request = shipper.resource("GET", "requests", request["id"])
    shipper.resource("PATCH", "requests", request["id"], {"rowVersion": request["rowVersion"], "budgetThb": request["budgetThb"]})
    spare_request = shipper.call("POST", "/requests", request_body, 201)
    shipper.command("requests", spare_request["id"], "cancel")
    matches = shipper.call("GET", f"/requests/{request['id']}/matches?strategy=BALANCED", template="/requests/{id}/matches")
    assert any(item["tripId"] == trip["id"] for item in matches["items"])
    route = shipper.call("GET", f"/requests/{request['id']}/matches/{trip['id']}/route?strategy=BALANCED", template="/requests/{id}/matches/{tripId}/route")
    assert route["originalGeometry"] is None and route["newGeometry"] is None and route["source"]["kind"] == "FIXTURE"
    for ending in ("reject", "cancel", "deliver"):
        # Quotes stay valid/current only while resource revisions do not change; rematch per journey.
        route = shipper.call("GET", f"/requests/{request['id']}/matches/{trip['id']}/route?strategy=BALANCED", template="/requests/{id}/matches/{tripId}/route")
        booking = shipper.call("POST", "/bookings", {"requestId": request["id"], "tripId": trip["id"], "quoteToken": route["quoteToken"]}, 201)
        if ending == "reject":
            carrier.command("bookings", booking["id"], "reject")
        elif ending == "cancel":
            shipper.command("bookings", booking["id"], "cancel")
        else:
            carrier.command("bookings", booking["id"], "accept")
            for action in ("pickup", "start-delivery", "deliver"):
                carrier.command("bookings", booking["id"], action)
        view = shipper.resource("GET", "bookings", booking["id"])
        assert view["contacts"] is None
        events = shipper.call("GET", f"/bookings/{booking['id']}/history", template="/bookings/{id}/history")
        assert events["total"] >= 2
    shipper.call("GET", "/bookings?page=0&size=2")
    now = datetime.now(timezone.utc)
    query = urllib.parse.urlencode({"from": (now - timedelta(days=1)).isoformat(timespec="microseconds"), "to": now.isoformat(timespec="microseconds")})
    for session in (carrier, shipper):
        impact = session.call("GET", "/impact/me?" + query)
        assert re.fullmatch(r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d\.\d{6}Z", impact["asOf"])
    for collection in ("users", "trips", "requests", "bookings"):
        page = admin.call("GET", "/admin/" + collection + "?page=0&size=2")
        assert {"items", "page", "size", "total"} == set(page)
    admin.call("GET", "/admin/impact?" + query)
    invalid_vehicle = copy.deepcopy(vehicle_body)
    invalid_vehicle["licensePlate"] = "PH7-INVALID-" + uuid.uuid4().hex[:8]
    invalid_vehicle["maximumCapacity"]["weightKg"] = 1000
    assert carrier.call("POST", "/vehicles", invalid_vehicle, 400)["code"] == "VALIDATION_ERROR"
    profile_before = shipper.call("GET", "/me")
    assert shipper.call("PATCH", "/me", {"rowVersion": int(profile_before["rowVersion"]), "name": "SHOULD NOT WRITE"}, 400)["code"] == "VALIDATION_ERROR"
    assert shipper.call("GET", "/me") == profile_before
    assert carrier.resource("GET", "vehicles", "01", expected=400)["code"] == "VALIDATION_ERROR"
    assert carrier.call("GET", "/vehicles?page=-1", expected=400)["code"] == "VALIDATION_ERROR"
    assert carrier.call("GET", "/vehicles?size=101", expected=400)["code"] == "VALIDATION_ERROR"
    invalid_cargo = copy.deepcopy(request_body)
    invalid_cargo["cargo"]["category"] = "UNKNOWN_CARGO"
    assert shipper.call("POST", "/requests", invalid_cargo, 400)["code"] == "VALIDATION_ERROR"
    admin.command("admin/users", users[0]["id"], "suspend")
    admin.command("admin/users", users[0]["id"], "reactivate")
    shipper.call("POST", "/auth/logout", {}, 204)
    admin.call("GET", "/health")
    covered = {(record["method"], record["path"]) for record in records}
    assert covered == approved, "Operation inventory incomplete"
    return {"status": "PASS", "baseline": "2be4b1e1dc93da38253ec524d2185d8ecf740b9a", "scope": "actual HTTP/Spring Security/MySQL/FIXTURE; no response tokens/credentials recorded",
            "approvedOperations": 42, "coveredOperations": len(covered), "requests": records,
            "liveSchemasMatchApproved": True, "bangkokOffsetInputCanonicalUtcOutput": "PASS", "numericDecimalVersionInvalidIdEnumPaginationRejected": "PASS", "workBlockerCode": "ACCOUNT_HAS_OPEN_WORK", "administratorSafetyCode": "INVALID_STATE"}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:8081")
    parser.add_argument("--env-file", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    parsed = urllib.parse.urlsplit(args.base_url)
    if parsed.scheme != "http" or parsed.hostname not in ("127.0.0.1", "localhost") or parsed.username or parsed.password or parsed.path or parsed.query:
        raise SystemExit("Only an explicitly local synthetic backend origin is allowed")
    values = DEMO.read_demo_environment(args.env_file)
    if values.get("BACKHAUL_DEMO_SEED") != "SYNTHETIC_ONLY":
        raise SystemExit("Explicit SYNTHETIC_ONLY environment required")
    try:
        result = run(args.base_url, values)
    except Exception as failure:
        location = traceback.extract_tb(failure.__traceback__)[-1]
        result = {"status": "FAIL", "exceptionType": type(failure).__name__, "testLocation": f"{Path(location.filename).name}:{location.lineno}", "message": str(failure) if isinstance(failure, AssertionError) else "Sanitized test failure; inspect local controlled environment"}
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(json.dumps(result, indent=2) + "\n")
        raise SystemExit(json.dumps(result)) from None
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + "\n")
    print("System API contract verification: 42/42 operations PASS")


if __name__ == "__main__":
    main()
