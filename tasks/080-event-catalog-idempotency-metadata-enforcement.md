# Task 080: Event Catalog Idempotency Metadata Enforcement

## Status
Completed.

## Goal
Add explicit idempotency metadata to active event catalog entries and enforce it in CI.

## Scope
1. Extend `docs/contracts/events/event-catalog.yaml` with idempotency metadata for active contracts.
2. Add a CI checker that fails when required idempotency fields are missing.
3. Document expected metadata semantics and examples.

## Acceptance
1. All active catalog entries include valid idempotency metadata.
2. CI fails on missing/invalid idempotency metadata.
3. Documentation clearly defines the metadata contract.

## Regression Gate
- `./scripts/audit_idempotency_propagation.sh`
