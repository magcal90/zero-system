# Task 001: INT-001 Happy Path

## Goal
Validate and improve the local happy-path workflow for the documented INT-001 bootstrap flow.

## Scope
- Documentation and scripts that support the local INT-001 developer path
- No contract or architecture changes
- No unrelated refactors

## Source Of Truth
1. `docs/deployment/INT-001-bootstrap.md`
2. `docs/RUNBOOK-DEBEZIUM.md`
3. `docs/contracts/events/event-catalog.yaml`
4. `docs/adr/ADR-001-Events-And-Outbox.md`

## Deliverables
- Bounded updates required to keep the INT-001 path runnable
- Kafka Connect included and verified as mandatory for a complete INT-001 run
- Tests or verifier updates if the slice changes executable behavior
- Slice summary with risks and next step

## Verification
- `tools/verify-docs.sh`
- `scripts/run_contract_tests.sh`

## Stop Conditions
- Missing local runtime prerequisites
- Contract conflict
- Approval-required action
- Unrepairable verification failure
