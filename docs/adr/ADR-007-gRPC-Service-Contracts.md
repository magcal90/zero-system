# ADR-007: gRPC Service Contracts for Internal Calls

## Status
Accepted

## Context
- Sales channels (retail terminals, online apps, operator consoles) require REST APIs for browser/mobile compatibility.
- Core domain services (Wagering, Wallet, Pool, Settlement, Dividend) cooperate within a latency-sensitive workflow where synchronous validation is required (e.g., wallet debit before bet acceptance).
- Existing protobuf schemas under `docs/schemas/grpc` enumerate strongly typed service interfaces that must remain the single source of truth for generated clients and servers.
- The team also relies on Kafka to publish immutable domain events; we must avoid duplicating business rules between synchronous and asynchronous paths.

## Decision
- **Expose REST APIs only at the system boundary** for human/betting device interactions. All inter-service request/response flows are implemented with gRPC.
- **Versioned protobuf contracts** in `common-proto` define the canonical interfaces. All services consume generated stubs instead of ad-hoc DTOs.
- **Synchronous interactions**:
  - Wagering ↔ Wallet (debbit/credit authorisation)
  - Wagering ↔ Pool (pool validation, internal bet placement)
  - Settlement ↔ Wallet/Pool (payout confirmation)
  - Dividend ↔ Pool (approximate dividend queries)
- **Event-driven collaboration** remains on Kafka for lifecycle notifications (`race.events`, `bet.events`, `pool.events`, `dividend.events`, `settlement.events`, `wallet.events`, roll bet orchestration, etc.).
- Every gRPC request/response carries the standard metadata envelope (correlation id, channel, ticket id where applicable) so downstream logging and audits have consistent identifiers.

## Consequences
- Clear separation between **customer-facing REST** and **service-facing gRPC** reduces duplication and enforces contract-first development.
- Teams can evolve protobuf contracts in a controlled, versioned manner; code generation guarantees type safety across JVM services.
- Latency-critical validations happen synchronously, while Kafka continues to handle asynchronous fan-out and saga orchestration.
- Operational tooling (observability, tracing) can standardise on metadata propagated through gRPC interceptors.

## References
- `docs/architecture/ARCHITECTURE.md` — Communication patterns section.
- `docs/schemas/grpc/*.proto` — Canonical contract definitions.
- `docs/design/diagrams/events/roll-bet-reinvestment.puml` — Example mixed sync/async flow.
