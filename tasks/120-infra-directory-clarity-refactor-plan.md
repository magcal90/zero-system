# Task 120: Infra Directory Clarity Refactor Plan

## Status
Completed on 2026-03-28.

## Goal
Reduce naming ambiguity between `infra/` (runtime ops assets) and `infrastructure/` (Java shared modules) by introducing a clearer runtime-ops directory name and migrating references safely.

## Scope
1. Decide target name for runtime ops directory (`ops/` or `runtime-infra/`).
2. Move Debezium connector manifests/scripts from `ops/debezium/` to the chosen target path.
3. Update all scripts, docs, and runbooks that reference `./infra/...`.
4. Keep Maven module path `infrastructure/` unchanged.
5. Validate all impacted runtime scripts and docs links.

## Out Of Scope
- No behavioral change to Debezium connector config contents.
- No changes to Maven reactor module names/artifactIds.
- No broader infrastructure refactor beyond path clarity.

## Source Of Truth
1. `ops/debezium/connectors/manifest.yaml`
2. `scripts/*.sh` runtime scripts that register/status connectors
3. `docs/RUNBOOK-DEBEZIUM.md`
4. `infrastructure/pom.xml`

## Deliverables
- New runtime-ops directory path in repository.
- Updated script references (`./infra/...` -> new path).
- Updated docs references with no broken links.
- Migration note in task closure section.

## Verification
- `rg -n "\./infra/|ops/debezium" scripts docs -S` returns no stale paths (except historical notes if intentionally retained).
- `./scripts/run_int001_happy_path.sh` passes.
- `./scripts/check_event_pipeline.sh --int001` passes.

## Execution Outcome
1. Chose `ops/` as the runtime-ops directory name.
2. Moved Debezium runtime assets from `infra/debezium/` to `ops/debezium/`.
3. Updated all active script/runbook references from `infra/debezium` to `ops/debezium`.
4. Kept Maven `infrastructure/` modules unchanged.

## Stop Conditions
- Any rename proposal that breaks Maven module resolution for `infrastructure/`.
- Any runtime script regression in connector registration/status checks.
