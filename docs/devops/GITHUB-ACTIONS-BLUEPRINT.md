# GitHub Actions Blueprint

## Purpose
This blueprint defines a right-sized CI/CD workflow split for Zero System so PR checks remain fast and reliable while heavy Docker/runtime proofs run outside the default PR path.

## Workflow Set

### 0) Runtime Readiness JLink (`.github/workflows/runtime-readiness-jlink.yml`)
Manual heavy runtime proof using prebuilt `jlink` images for all service modules.

Trigger:
- `workflow_dispatch`

Execution:
- Build `jlink` images via `scripts/build-boot-image.sh --runtime jlink`
- Build compose-ready service tags directly (for example `zero-system-wallet-service:latest`)
- Run readiness gate with `SKIP_COMPOSE_BUILD=true` so compose uses prebuilt images and does not rebuild standard runtime images.
- Upload readiness + diagnostics artifacts on every run.

### 1) PR Guardrails (`.github/workflows/pr-guardrails.yml`)
Required on every PR to `main`.

Trigger:
- `pull_request` on `main`

Jobs:
- `changes`: path classification (`docs`, `contracts`, `services`, `infra`, `code`)
- `build-fast`: fast Maven compile / test-compile (`-DskipTests -DskipITs`)
- `unit-and-arch`: unit tests + architecture gate (`scripts/run_architecture_enforcement_gate.sh`)
- `contracts-and-specs`: docs/spec/contract checks + contract tests
- `summary`: concise run summary in `GITHUB_STEP_SUMMARY`

Notes:
- Uses PR concurrency cancellation.
- Heavy Docker/runtime proofs are intentionally excluded.

### 2) Module Verification (`.github/workflows/module-verification.yml`)
Selective deeper verification based on touched paths.

Trigger:
- `pull_request` on `main`

Path groups:
- `wagering-service/**`
- `wallet-service/**`
- `pool-service/**`
- `settlement-service/**`
- `event-service/**`
- `event-info-service/**`
- `orchestrator-service/**`
- `notification-service/**`
- `common/**`
- `common-proto/**`
- `contracts/**`
- `infrastructure/**`
- `docs/**`
- `scripts/**`
- `docker-compose*.yml`
- `.github/workflows/**`

Service-scoped jobs:
- `verify-wagering`
- `verify-wallet`
- `verify-pool`
- `verify-settlement`
- `verify-event`
- `verify-event-info`
- `verify-orchestrator`
- `verify-infra`

Notes:
- Jobs run with targeted `mvn -pl ... -am ...` commands.
- Heavy runtime proofs are intentionally excluded.
- Service jobs run only for their touched service paths; `common/infra` changes are handled by `verify-infra` to avoid broad fan-out.
- A routing summary artifact is uploaded each run to explain trigger decisions.

### 3) Main Runtime Proof (`.github/workflows/main-runtime-proof.yml`)
Heavy runtime smoke on `main` pushes.

Trigger:
- `push` on `main`

Phases (step boundaries in one job):
- Prepare (checkout, Java)
- Start stack (`docker compose up -d --build ...`)
- Readiness (`scripts/wait-for-stack.sh`)
- Register connectors (Debezium connector registration from manifest)
- Runtime smoke (`scripts/run_runtime_smoke.sh`)
- Diagnostics (`scripts/collect_ci_diagnostics.sh` + artifact upload)

### 4) Nightly System Proof (`.github/workflows/nightly-system-proof.yml`)
Scheduled heavier confidence run.

Trigger:
- nightly schedule (`cron`)
- `workflow_dispatch`

Execution:
- `scripts/run_nightly_system_proof.sh` (defaults strict)
- always upload diagnostics artifacts

### 5) Release Readiness (`.github/workflows/release-readiness.yml`)
Manual/tag pre-release proof.

Trigger:
- `workflow_dispatch`
- `push` tags `v*`

Execution:
- docs/contracts verification
- architecture gate
- runtime readiness gate
- diagnostics collection and upload

## Supporting Scripts

- `scripts/verify-docs.sh`
  - wraps docs/spec/contract checks used by PR guardrails and release readiness
  - enforces generated annotation-doc drift guard (`python3 scripts/generate_annotations_docs.py --check`)
- `scripts/wait-for-stack.sh`
  - bounded health/readiness wait loop for runtime workflows
- `scripts/run_runtime_smoke.sh`
  - focused runtime smoke scenarios for `main` runtime proof
- `scripts/run_nightly_system_proof.sh`
  - nightly wrapper around strict/warn readiness gate
- `scripts/run_release_readiness.sh`
  - release wrapper (docs + architecture + runtime readiness)
- `scripts/collect_ci_diagnostics.sh`
  - standardized diagnostics bundle for failed heavy workflows
- `scripts/run_with_retry.sh`
  - bounded retry wrapper for transient CI/runtime steps
- `scripts/register_active_connectors.sh`
  - manifest-driven connector registration with bounded retry/status checks

## Required vs Optional Checks

Required PR checks:
- `PR Guardrails`
- `Module Verification`

Recommended post-merge checks:
- `Main Runtime Proof` (on push to `main`)
- `Nightly System Proof`

Release/demo gates:
- `Release Readiness`

## Diagnostics Collection
Heavy workflows collect diagnostics on `always()` and upload artifacts, including:
- `docker compose ps`
- compose/service logs
- health endpoint responses
- Kafka Connect connector list/status
- readiness/smoke temporary reports under `/tmp`
- `meta/manifest.json` and `meta/index.txt` for deterministic artifact inventory

## CI Governance
- CI ownership is declared in `.github/CODEOWNERS`.
- Module path-to-job mapping is documented in:
  - `docs/devops/CI-MODULE-VERIFICATION-MAP.md`

## CI Self-Validation
- Manual lightweight check workflow:
  - `.github/workflows/ci-self-check.yml`

## Legacy Workflow Compatibility
Legacy workflows were retained but moved off the default PR path where superseded by the new PR guardrails/module-verification split. They remain available for push/manual compatibility.

## Manual Run Guide
From GitHub UI:
1. Actions -> choose workflow.
2. Click **Run workflow**.
3. For Nightly/Release workflows, choose strict or warn-only mode.
4. Download uploaded diagnostics artifact if run fails.

## Operations Runbook
- Required-check setup and branch-protection guidance:
  - `docs/devops/CI-CHECKS-RUNBOOK.md`
