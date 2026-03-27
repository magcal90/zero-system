# Task 091: Hardening Orchestrator ID Decoupling

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Remove unnecessary UUID-only coupling in orchestrator message intake while preserving workflow uniqueness and safety.

## Scope
1. Decouple external payload ID parsing from internal workflow identity handling.
2. Enforce stable canonical workflow key derivation for mixed ID formats.
3. Keep timeout reconciliation and duplicate suppression behavior unchanged.

## Acceptance
1. Orchestrator continues processing current UUID payloads.
2. Mixed-format upstream IDs do not trigger parser-drop behavior.
3. Duplicate workflow completion events are still prevented.

## Regression Gate
- `mvn -pl orchestrator-service -am test`
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/run_rollbet_recovery_proof.sh`
