#!/usr/bin/env python3
"""Validate actual Maven-generated synthetic contract examples; never generate success data."""
import json
from pathlib import Path
import sys
from jsonschema import Draft202012Validator, FormatChecker

root = Path(__file__).resolve().parents[1]
target = root / "backend/target"
results = []


def validate(name, schema, data):
    errors = list(Draft202012Validator(schema, format_checker=FormatChecker()).iter_errors(data))
    results.append({"name": name, "status": "FAIL" if errors else "PASS",
                    "errors": [{"path": ".".join(map(str, e.path)), "message": e.message} for e in errors]})


def read(path):
    return json.loads(path.read_text())


for artifact in [target / "route-schema-examples/fixture.json", target / "route-schema-examples/live-structural-example.json"]:
    validate(artifact.name, read(root / "docs/contracts/route-metrics-v1.schema.json"), read(artifact))
validate("persisted synthetic booking input", read(root / "docs/contracts/booking-input-v1.schema.json"),
         read(target / "booking-input-example.json"))
api = read(target / "api-contract/openapi.json")
for example in read(target / "api-contract/examples.json") + read(target / "api-contract/matching-examples.json") + read(target / "api-contract/impact-examples.json") + read(target / "api-contract/admin-examples.json"):
    for kind in ["request", "response"]:
        schema = example.get(kind + "Schema")
        if schema:
            validate(example["name"] + ":" + kind,
                     {"$ref": "#/components/schemas/" + schema, "components": api["components"]}, example[kind])

# Negative examples prove strict field/type/privacy contracts, not merely happy serialization.
negative_cases = [
    ("Version", 1), ("Version", "01"), ("Id", "0"),
    ("VersionCommand", {"rowVersion": 1}), ("VersionCommand", {"status": "DELIVERED"}),
    ("ProfilePatch", {"rowVersion": "0"}),
    ("GeneralizedLocation", {"precision": "APPROXIMATE", "label": "Approximate area",
                             "gridCell": {"south": "18.5", "west": "99.1", "north": "18.6", "east": "99.2"},
                             "latitude": "18.570000"}),
]
for schema, value in negative_cases:
    errors = list(Draft202012Validator({"$ref": "#/components/schemas/" + schema,
                                       "components": api["components"]}).iter_errors(value))
    results.append({"name": "reject invalid " + schema, "status": "PASS" if errors else "FAIL", "errors": []})
# Semantic privacy checks use actual HTTP artifacts for intermediate tracking states too.
for example in read(target / "api-contract/examples.json"):
    if example.get("responseSchema") != "BookingView":
        continue
    view = example["response"]
    active = view["status"] in {"ACCEPTED", "PICKED_UP", "IN_TRANSIT"}
    exact_history = view["status"] == "DELIVERED"
    conditions = [bool(view["contacts"]) == active,
                  view["visibility"]["contactsVisible"] == active]
    if active or exact_history:
        conditions += [view["visibility"]["locationPrecision"] == "EXACT",
                       view["shipment"]["pickup"]["precision"] == "EXACT",
                       view["estimatedRouteSummary"]["origin"]["precision"] == "EXACT"]
    if view["status"] == "PENDING":
        carrier = example["name"] == "pending-carrier"
        counterparty = view["shipment"]["pickup"] if carrier else view["estimatedRouteSummary"]["origin"]
        conditions += [view["allowedActions"] == (["ACCEPT", "REJECT"] if carrier else ["CANCEL"]),
                       counterparty["precision"] == "APPROXIMATE", "latitude" not in counterparty,
                       "longitude" not in counterparty, counterparty["label"] == "Approximate area",
                       view["estimatedRouteSummary"]["newGeometry"] is None]
    def keys(value):
        if isinstance(value, dict):
            for key, child in value.items():
                yield key
                yield from keys(child)
        elif isinstance(value, list):
            for child in value:
                yield from keys(child)
    forbidden = {"email", "passwordHash", "quoteToken", "route_metrics_json", "accepted_route_metrics_json", "booking_input_snapshot_json"}
    conditions.append(not (set(keys(view)) & forbidden))
    results.append({"name": example["name"] + ":privacy-semantics", "status": "PASS" if all(conditions) else "FAIL", "errors": []})

output = target / "contract-validation.json"
output.write_text(json.dumps({"source": "actual Maven test artifacts, synthetic data only; LIVE is structural example",
                              "checks": results}, indent=2) + "\n")
failed = sum(item["status"] != "PASS" for item in results)
print(f"Contract artifact validation: {len(results) - failed}/{len(results)} passed")
raise SystemExit(1 if failed else 0)
