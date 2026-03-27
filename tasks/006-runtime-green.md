# Task 006: Runtime Green

## Status
Completed on 2026-03-14 (status reconciled on 2026-03-27).

## Goal
Restore the bounded local MVP runtime to a fully green state with no manual intervention.

## Scope
- Local Docker-backed runtime execution for the bounded MVP stack
- Runtime diagnostics and fixes required to complete the verifier successfully
- No expansion to new product surfaces or later-phase features

## Source Of Truth
1. `docs/deployment/INT-001-bootstrap.md`
2. `docs/deployment/HORSE-RACING-MVP-DEMO.md`
3. `docs/architecture/MVP-BOUNDARY.md`
4. `docs/RUNBOOK-DEBEZIUM.md`
5. `scripts/verify_runtime_mvp.sh`

## Deliverables
- A clean `./scripts/verify_runtime_mvp.sh` run
- No service health timeout in the bounded stack
- No connector registration/health failure in the bounded stack
- No hidden manual DB fixes or one-off command intervention

## Verification
- `./scripts/verify_runtime_mvp.sh`
- `./scripts/check_event_pipeline.sh --int001`
- `./scripts/db_debugger.sh --int001`

## Stop Conditions
- Missing local runtime prerequisites
- Approval-required action
- Unrepairable infrastructure/runtime failure in the bounded stack
- Conflicting source-of-truth documents

## Residual Risks
- A green runtime pass for the current bounded stack does not by itself prove all seven showcase products yet.
- Docker/Kafka/Postgres capacity or host-environment instability may still affect repeatability until exercised multiple times.
