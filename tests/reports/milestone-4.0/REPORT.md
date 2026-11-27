# Milestone 4.0 actual verification report

2026-11-27 Asia/Bangkok. Status: contract gate complete; Phase 4 application implementation may proceed sequentially. This report is not a Phase 4 completion statement.

## Completed work

Approval records updated in AGENTS/PLAN/PROGRESS/README/CODEX-START and docs/01–11; original requirement/acceptance/use-case rows and identifier lists preserved. Authorized TC-01–12 define reusable validation ownership, canonical arithmetic, versioned route evidence, complete BookingView/privacy matrix, precise time/version/phone/reason/error contracts, typed committed transaction outcomes, completed-trip scheduling and meaningful role capability polymorphism. New normative files: docs/12-PHASE4-CONTRACTS.md and docs/contracts/route-metrics-v1.schema.json. Initial 44-target AC RTM: docs/13-PHASE4-TRACEABILITY.md. No material User hierarchy redesign; approved role inheritance retained.

## Actual checks

| Check | Actual result | Evidence / limits |
|---|---|---|
| Original identifiers and FR/NFR/BR/US/UC/AC rows | PASS; unchanged | baseline-preservation.json; comparison to pre-edit snapshot |
| PlantUML individual syntax | PASS 18/18 | uml-validation.json; initial 18-erd alias syntax failed, quoted display aliases fixed |
| SVG rendering/XML inspection | PASS 18/18 | docs/uml/rendered/*.svg; per-source/output hashes and dimensions recorded |
| Visual review | all 18 inspected on PNG contact sheets; revised 12 inspected individually | class 04/05 layout adjusted; long diagrams remain zoomable SVG; not a business runtime test |
| Route JSON Schema | PASS schema definition and 9 positive/negative structural examples | schema-validation.json; explicit strict datetime checker; not routed/domain/DB evidence |
| JDK | native ARM64 Temurin 21.0.13.1+2, version command passed | project .local-tools; SHA256 verified; existing Java installation untouched |
| Maven | 3.10.2, SHA512 verified; dependency resolution BUILD SUCCESS | dependency-probe-central.log; temporary tooling POM, not an application build |
| Graphviz/PlantUML | Graphviz 16.1.2 ARM64 static build; PlantUML 1.2026.10 | project-local only; source/JAR hashes verified |
| Docker | daemon available, linux/aarch64 29.7.2; Compose 5.4.0 | installed Docker Desktop started with permission |
| MySQL image | ARM64 manifest, pinned digest pull and native --version passed | image tag 8.4.13.1; binary banner 8.4.13; database operations not yet run |
| Backend/unit/MySQL/concurrency/coverage | NOT YET RUN | milestones 4.1–4.8; no application source at 4.0 completion |

## Commands actually executed

From repository root with project-local Java: `java -Djava.awt.headless=true -jar .local-tools/downloads/plantuml.jar -graphvizdot <project>/.local-tools/graphviz/bin/dot -checkonly 'docs/uml/*.puml'`; SVG render with `-tsvg -o rendered`; PNG previews with `-tpng -o /tmp/backhaul-connect-m40-visual`. All final individual syntax exit codes are zero. Previews were read for visual review.

Graphviz 16.1.2 was configured, built with `make -j4` and installed inside .local-tools with static core/layout plugins and optional UI/render bindings disabled; no Homebrew/system upgrade. Java needs `-Djava.awt.headless=true` for this environment; the first non-headless version attempt aborted and was replaced with headless execution.

Maven 3.10.2 command: `mvn -B -ntp -s .local-tools/maven-settings.xml -Dmaven.repo.local=<project>/.local-tools/m2 -f .local-tools/compatibility-probe/pom.xml org.apache.maven.plugins:maven-dependency-plugin:3.10.0:resolve`. Final exit 0 / BUILD SUCCESS. Initial go-offline probe encountered transitive authenticated repositories and was stopped; no credentials used. Central-only mirror resolves approved OSS dependencies. Raw first log is retained locally. Default Thai locale made Maven print Buddhist year 2569; project JVM settings will force English/UTC build diagnostics while application/UI timezone contracts stay unchanged.

Docker commands: `docker desktop start`, `docker info --format ...`, `docker buildx imagetools inspect mysql:8.4.13.1`, pinned `docker pull --platform linux/arm64`, then `docker run --rm --platform linux/arm64 <pinned-image> --version`. First pull client timed out after 180 seconds; a logged retry completed. Pin: mysql:8.4.13.1@sha256:8c233bad33d520a7aae1c1e619c3a9775f4a1ba2d463d692fada04ec7f40be00. ARM64 manifest sha256:ca75bd73d5bdbd296b5a2136f5b9cc24ef59e79231dfd7cd86b05a075bb0f2b5.

## Scope and next gate

Trace: BR-01–48; AC-01–23/44–64; supporting AC-41/42/54; DT-02–18; NFR-08/11/13–17/22–26. These are contract mappings, not passed application AC. Phase 4.1 must establish pinned Wrapper/distribution, real build and project configuration; 4.2 must verify migrations/constraints against real MySQL. No new approval is needed for already-authorized milestones unless a material change is required. Phase 5 remains prohibited.
