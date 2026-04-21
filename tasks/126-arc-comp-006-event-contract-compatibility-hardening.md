# Task ARC-COMP-006: Event Contract Compatibility Hardening

## Status
Completed.

## Goal
Enforce stronger backward-compatibility checks for event/schema changes.

## Scope
- Harden compatibility checks for event payload evolution and required metadata fields.
- Ensure compatibility scripts are mandatory in PR gate path for affected areas.
- Document compatibility policy in contracts/runbooks.

## Changes Applied
- Added explicit compatibility policy documentation:
  - `docs/contracts/events/COMPATIBILITY-POLICY.md`
- Linked policy from event contracts README:
  - `docs/contracts/events/README.md`
- Verified compatibility checks stay in mandatory docs/spec path:
  - `scripts/verify-docs.sh`

## Acceptance Criteria
- Incompatible event contract changes fail deterministically in CI checks.
- Compatibility policy is documented and linked from relevant docs.
- No false-positive flood for unchanged modules.

## Verification
- `scripts/check_event_contract_compatibility.py --base-ref HEAD~1`
- `./scripts/verify-docs.sh HEAD~1`
