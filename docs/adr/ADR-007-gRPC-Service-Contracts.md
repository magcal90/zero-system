# ADR-007: gRPC Service Contracts for Internal Calls

## Status
Accepted

## Context
- Sales channels (retail terminals, online apps, operator consoles) require REST APIs for browser/mobile compatibility.
- Some core domain interactions are latency-sensitive and require synchronous validation (for example a hard authorization decision before proceeding).
- Existing protobuf schemas are maintained under `common-proto/src/main/proto` for approved gRPC APIs and transitional compatibility artifacts. They are not the Kafka contract source of truth.
- The team also relies on Kafka to publish immutable domain events; we must avoid duplicating business rules between synchronous and asynchronous paths.

## Decision
- **Expose REST APIs only at the system boundary** for human/betting device interactions.
- **Do not use gRPC as the default replacement for cross-service state propagation.** Cross-service business state propagation remains event-driven.
- **Use gRPC only for true synchronous decision boundaries** where the caller must know immediately whether the operation is allowed or completed.
- **Versioned protobuf contracts** in `common-proto` define the canonical gRPC interfaces. All approved gRPC surfaces consume generated stubs instead of ad-hoc DTOs.
- The current approved synchronous surface is the bounded wagering gRPC server for immediate bet-decision and ticket lookup operations. Treat any additional gRPC client or server surface as exceptional and justify it against the rule above before implementation.
- **Synchronous interactions**:
  - Must satisfy all of these conditions:
    - the caller must decide immediately
    - failure must be known immediately
    - the user or workflow is blocked
    - stale data is dangerous
    - financial or regulatory impact exists
  - Example candidates:
    - hard wallet authorization before allowing a bet to proceed
    - privileged operator actions that must succeed or fail immediately
    - low-latency internal command-style operations where the caller cannot continue without the answer
- **Event-driven collaboration** remains on Kafka for lifecycle notifications using the governed typed topic convention (`zero.<service>.<type>.v<schemaVersion>`), for example `zero.event.evt.v1`, `zero.pool.evt.v1`, `zero.settlement.evt.v1`, `zero.wagering.cmd.v1`. Active contracts are those listed in `docs/contracts/events/event-catalog.yaml`.
- Every gRPC request/response carries the standard metadata envelope (correlation id, channel, ticket id where applicable) so downstream logging and audits have consistent identifiers.

## Consequences
- Clear separation between **customer-facing REST**, **event-driven state propagation**, and **narrow synchronous decision boundaries** reduces unnecessary runtime coupling.
- Teams can evolve protobuf contracts in a controlled, versioned manner; code generation guarantees type safety across JVM services.
- Latency-critical validations happen synchronously only where justified, while Kafka continues to handle asynchronous fan-out, state propagation, and saga orchestration.
- Operational tooling (observability, tracing) can standardise on metadata propagated through gRPC interceptors.

## References
- `docs/architecture/ARCHITECTURE.md` — Communication patterns section.
- `common-proto/src/main/proto` — Canonical protobuf definitions for approved gRPC APIs.
- `docs/design/diagrams/events/roll-bet-reinvestment.puml` — Example mixed sync/async flow.
