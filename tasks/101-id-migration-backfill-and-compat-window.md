# Task 101: ID Migration Backfill and Compatibility Window

## Status
Completed (2026-03-26).

## Implementation Notes
- Compatibility window documented in `docs/deployment/ID-COMPATIBILITY-WINDOW-101.md`.
- Added migration/window scanner: `scripts/check_id_compat_window.sh`.

## Goal
Define and enforce a safe migration window for mixed UUID/ULID identifiers, including data and contract compatibility policy.

## Scope
1. Document compatibility window and cutoff criteria.
2. Add migration checks for persisted references and replay paths.
3. Add explicit deprecation plan for UUID-only assumptions.

## Acceptance
1. Compatibility window and exit criteria are versioned and auditable.
2. Migration checks identify incompatible fields/flows before cutover.
3. No unresolved UUID-only blockers remain at window close.

## Regression Gate
- `./scripts/check_event_contract_compatibility.py`
- `./scripts/check_event_catalog_idempotency.sh`
- `mvn -pl tests/contract-tests -am test -DskipITs`
