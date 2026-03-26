# Task 102: Orchestrator Identity ADR and Contract Lock

## Status
Completed (2026-03-26).

## Implementation Notes
- Added ADR: `docs/adr/ADR-022-orchestrator-identity-policy-lock.md`.
- Governance updated in `docs/contracts/events/EVENT-GOVERNANCE.md`.
- Added policy drift guard script: `scripts/check_orchestrator_identity_policy.sh`.

## Goal
Lock architectural identity handling rules for orchestrator workflow/bet IDs via ADR and contract updates.

## Scope
1. Publish ADR for strict internal identity and tolerant ingress policy.
2. Update event contract docs with canonical identity semantics.
3. Add governance checks to prevent reintroduction of ad-hoc ID parsing.

## Acceptance
1. ADR is approved and linked from relevant docs.
2. Contract docs and code behavior are aligned.
3. CI fails on identity-policy drift.

## Regression Gate
- `python3 scripts/check_event_contract_compatibility.py`
- `mvn -pl tests/contract-tests -am test -DskipITs`
