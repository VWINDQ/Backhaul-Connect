# Reproducibility and safety

Run `python3 experiments/run.py --help` for explicit subcommands. Freeze design/config before `algorithms`/`benchmark`/`load`. Build production classes with the existing checksum-verified Maven Wrapper and pinned dependencies; isolated javac harness consumes actual target/classes + runtime classpath. No experiment dependency enters backend/pom.xml or frontend/package.json. Python analysis pins are in experiments/requirements.txt; use a separate venv when absent, do not upgrade global libraries.

Every result directory is created exclusively, carries source commit, source-tree/config hashes, run identity, UTC start/end, environment/provenance and artifacts. A changed experiment implementation requires a new source commit/run. Preserve failed results and link a correction rather than replacing them. Derived large matrices and runtime files live under ignored experiments/.work; retained raw analysis evidence/manifest checksums under results. Do not archive secrets or HTTP session objects.

The DB command must create a new randomly named isolated container/schema and private environment file with explicit SYNTHETIC_ONLY marker. Loopback ports only; reject non-loopback/production-looking names, existing resources, existing marker. No DROP/TRUNCATE/overwrite and no automatic cleanup command. Credentials generated/private, never output or commit. Stop owned processes explicitly after evaluation; owner chooses later volume removal. Load runner only accepts its own marker and loopback URLs. Provider is controlled local HTTP, no external routing or map tiles. LIVE external capacity remains unverified.

Final commands include backend clean verify, Python demo/bootstrap suites,60 contracts, frontend npm ci/lint/typecheck/test/build/types/public4/real16, experiment self-tests/audit and figure regeneration. Raw measurements are not substitutes for full regression. Hardware/local synthetic/greedy allocation/JIT/proxy participant limitations must travel with exported figures and report.

## Explicit command sequence

Use recorded Java21/Maven/Node/Python versions. `python3 -m venv experiments/.work/venv` then `experiments/.work/venv/bin/pip install -r experiments/requirements.txt` if the recorded analysis libraries are absent; choose the same interpreter for all runner calls. Actual evaluation used existing pinned installed libraries, no global upgrade. Set JAVA_HOME when local JDK path is unavailable. Existing app regression also needs jsonschema and Docker as already documented inREADME.

```
python3 experiments/run.py env
python3 scripts/backend.py -DskipTests package dependency:build-classpath -Dmdep.outputFile=target/phase8-classpath.txt -DincludeScope=runtime
python3 experiments/run.py test
python3 experiments/run.py generate --output experiments/.work/my-reproduction-inputs # new exclusive output
python3 experiments/run.py validate --input experiments/.work/my-reproduction-inputs
# Commit source/design first; use NEW run IDs for every actual measurement.
python3 experiments/run.py algorithms --input experiments/.work/my-reproduction-inputs --run-id my-allocation-repeat
python3 experiments/run.py benchmark --run-id my-computation-repeat
python3 experiments/run.py db         # explicit new local container/schema; refuses existing marker, no cleanup/reset
python3 experiments/run.py load --run-id my-http-repeat
python3 experiments/run.py fixture --run-id my-fixture-repeat
python3 experiments/scripts/integrity_audit.py tests/reports/phase8
python3 experiments/run.py export
python3 experiments/run.py analyze
python3 experiments/run.py nfr
python3 experiments/run.py charts
python3 experiments/run.py usability  # no human input => NOT_VERIFIED
python3 experiments/run.py regression
python3 experiments/run.py nfr        # incorporate current regression evidence
python3 experiments/run.py charts
```

Archived measurements are allocation-v1/computation-v1/http-v1–v4/fixture-v1/http-search-load-v1/routing-probe-v1. The my-... command examples use new IDs; existing directories refuse overwrite. For an independent repeat use a clean checkout/worktree and new IDs; analysis currently selects archived primary allocation-v1/computation-v1 and complete HTTP histories, so adjust input paths explicitly/version the analyzer for a different study, never silently overwrite primary evidence. After full `clean verify`, regenerate only the runtime classpath before invoking Java harness again (clean removes target/phase8-classpath.txt).

Resource planning: primary raw allocation~5.8MB plus realized TSV/manifests, separate derived CSV/figures. HTTP provider raw log can have356400+rows for the declared plan and reach tens ofMB; failed runs retained additionally. Java heap512MiBinitial/2GiBmax, largest precomputed matrix500x1000objects; Docker Desktop memorylimit~7.75GiB on a16GiBhost. Actual disk/time/resource observations belong in finalreport, not promised runtime. DB data retained in dedicatedvolume. No automatic destructive command or publicnetworkrouting call exists in the runner.

Frozenv1configSHA is checked before measurement; Java study constants and JSONdesign must be versioned together. New output directories refuse overwrite. All30archivedinputdatasets were actually regenerated intoignoredreproduced-data and compared90/90filesbyteidentically;see tests/reports/phase8/dataset-reproduction.json. Repeating measurements requires newrunIDs and explicitanalyzerinputselection;never replace archivedobservations.
