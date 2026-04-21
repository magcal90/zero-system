# Event Contract Compatibility Policy

## Scope
This policy defines backward-compatibility expectations for event contract changes across `docs/contracts/events/` and `docs/schemas/events/`.

## Rules
1. Existing event types and required envelope metadata must remain compatible for current consumers.
2. Additive payload changes are preferred over breaking rename/remove changes.
3. Breaking changes require a versioned event type and migration notes in the same change.
4. Contract-only changes must ship with implementation/test updates, or be rejected by drift guards.

## CI Enforcement
- `python3 scripts/check_event_contract_compatibility.py --base-ref <ref>`
- `./scripts/check_contract_drift_guard.sh <ref>`
- `./scripts/verify-docs.sh <ref>`

## PR Expectations
For contract-impacting changes include:
- event compatibility rationale
- affected producers/consumers
- rollout/rollback notes
