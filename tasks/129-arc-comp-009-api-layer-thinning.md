# Task ARC-COMP-009: API Layer Thinning

## Status
Completed.

## Goal
Keep `*-api` modules thin by moving orchestration logic into `*-usecase` where needed.

## Scope
- Review high-risk API modules for orchestration leakage (`event-api`, `orchestrator-api`, `notification-api` first).
- Move only orchestration logic required to restore intended layering.
- Retain external behavior and contracts.

## Changes Applied
- Revalidated target controllers (`event-api`, `orchestrator-api`, `notification-api`) remain thin delivery adapters delegating to usecase services.
- No orchestration leakage requiring code move was identified in this slice.

## Acceptance Criteria
- API modules remain delivery/config focused for targeted areas.
- Usecase modules own orchestration logic.
- Architecture gates pass without exceptions expansion.

## Verification
- `./scripts/run_architecture_enforcement_gate.sh`
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl event-service/event-api,orchestrator-service/orchestrator-api,notification-service/notification-api -am test-compile -DskipITs -DskipIntegrationTests`
