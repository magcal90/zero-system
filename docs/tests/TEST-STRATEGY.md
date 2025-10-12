# Test Strategy (Spec-First)

Schema Validation:
- Validate JSON/YAML schemas in CI (ajv/spectral)

Contract Tests:
- Producer fixtures per event schema
- Consumer-driven contracts for wallet, settlement, wagering
- Wallet debit flow integration test validates occurredAt + balance published

Property Tests:
- Bitmask correctness for BOX/BANKER/SYSTEM vs winners

Idempotency:
- Duplicate deliveries on WalletDebited/RefundRequested must not double-apply
- Wallet ledger unit tests enforce referenceId-based idempotency for debits

Artifacts:
- tests/fixtures/events/*.json
