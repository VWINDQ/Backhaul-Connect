#!/usr/bin/env python3
"""Run the exact administrator safety IT in independent Maven/MySQL runs; never retry failures."""
import argparse
import json
from pathlib import Path
import subprocess
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
METHOD = "concurrentSuspensionsOfTwoOtherAdministratorsPreserveTheRemainingActor"
CLASS = "com.backhaulconnect.AdminSafetyHttpIT"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--iterations", type=int, default=20)
    args = parser.parse_args()
    if args.iterations < 1:
        parser.error("iterations must be positive")
    output = ROOT / "backend/target/admin-safety-repetition"
    output.mkdir(parents=True, exist_ok=True)
    report = ROOT / f"backend/target/failsafe-reports/TEST-{CLASS}.xml"
    outcome = ROOT / "backend/target/admin-safety-concurrent-outcomes.json"
    command = [sys.executable, "scripts/backend.py", f"-Dit.test=AdminSafetyHttpIT#{METHOD}",
               "-Dfailsafe.rerunFailingTestsCount=0", "-Dsurefire.rerunFailingTestsCount=0", "verify"]
    results = []
    for iteration in range(1, args.iterations + 1):
        report.unlink(missing_ok=True)
        outcome.unlink(missing_ok=True)
        # Raw Maven logs stay ignored under target; publish only the allowlisted outcome/summary.
        with (output / f"iteration-{iteration:02}.log").open("w") as log:
            process = subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, check=False)
        result = {"iteration": iteration, "exitCode": process.returncode}
        if report.exists():
            suite = ET.parse(report).getroot()
            result["failsafe"] = {key: int(suite.get(key, "0")) for key in ("tests", "failures", "errors", "skipped")}
            cases = suite.findall("testcase")
            result["exactMethodExecuted"] = len(cases) == 1 and cases[0].get("name") == METHOD
            result["exceptionTypes"] = [failure.get("type") for case in cases
                                        for failure in list(case) if failure.tag in ("failure", "error")]
        if outcome.exists():
            result["sanitizedResponses"] = json.loads(outcome.read_text())
        result["passed"] = (process.returncode == 0 and result.get("exactMethodExecuted", False)
                            and result.get("failsafe") == {"tests": 1, "failures": 0, "errors": 0, "skipped": 0}
                            and [item["httpStatus"] for item in result.get("sanitizedResponses", [])] == [200, 200])
        results.append(result)
        summary = {"test": f"{CLASS}#{METHOD}", "independentMavenAndMySqlRuns": True,
                   "automaticRetries": 0, "requestedIterations": args.iterations,
                   "passed": sum(item["passed"] for item in results),
                   "failed": sum(not item["passed"] for item in results), "iterations": results}
        (output / "summary.json").write_text(json.dumps(summary, indent=2) + "\n")
        print(f"Iteration {iteration}/{args.iterations}: {'PASS' if result['passed'] else 'FAIL'}", flush=True)
    return 0 if all(item["passed"] for item in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
