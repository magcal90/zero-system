# ADR-000: Adopt Microservices with Event-Driven Architecture

## Status
Accepted

## Context
The Zero Project betting system must support:
- High throughput (10k+ bets/sec).
- Independent scalability of services (Wallet, Wagering, Pool, Settlement).
- Event-driven workflows (bet placement, settlement, payouts).
- Regulatory compliance (auditable state changes).

Monolith or tightly coupled architectures would create bottlenecks and limit scalability.

## Decision
We will adopt a **microservices architecture** with:
- Spring Boot services per bounded context.
- Apache Kafka as the event backbone.
- CQRS separation for write vs read models.
- Outbox pattern for reliable event publishing.

## Consequences
- ✅ Each service can scale independently.
- ✅ Clear bounded contexts aligned with betting domains.
- ✅ Event sourcing supports replay and audit.
- ❌ Added operational complexity (Kubernetes, Kafka clusters).
- ❌ Requires strong observability for debugging distributed flows.

## Alternatives Considered
- **Monolith (Spring Boot single app):**
    - + Simpler ops.
    - - Scalability bottleneck, harder to evolve.
- **SOA with REST-only services:**
    - + Easier than event-driven.
    - - Coupling and poor async handling.
- **Microservices with message queue (RabbitMQ/ActiveMQ):**
    - + Simpler queueing.
    - - Less suited for high throughput & replay than Kafka.
