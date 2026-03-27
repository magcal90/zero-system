# Wallet Service Design Brief

## Purpose
Own wallet ledger state and wallet command handling (debit, credit, refund) with idempotent processing and outbox-backed event publication.

## Bounded Context
- Domain: wallet balances, transactions, and posting rules.
- Authority: wallet persistence and wallet command outcomes.
- Dependencies: consumes wallet command events and publishes wallet result events.

## Interfaces
- OpenAPI: `docs/specs/openapi/wallet-service.openapi.yaml`
- Domain/service details: `docs/services/WALLET-SERVICE.md`

## Event Contracts
- Canonical contracts: `docs/contracts/events/`
- Governance: `docs/contracts/events/EVENT-GOVERNANCE.md`

## Architecture Notes
- Uses transactional outbox + Debezium CDC for reliable event emission.
- Enforces idempotent command processing to avoid duplicate balance mutations.
- Participates in settlement and wagering workflows through event choreography.

## Related ADRs
- `docs/adr/ADR-001-events-and-outbox.md`
- `docs/adr/ADR-010-kafka-topics-and-event-versioning.md`
- `docs/adr/ADR-013-security-architecture.md`
