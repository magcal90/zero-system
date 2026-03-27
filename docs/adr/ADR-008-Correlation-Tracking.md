# ADR-008: Correlation & Tracking Identifiers

## Status
Accepted

## Context
- Bettors submit a single request that can produce multiple bets; individual bets may be accepted or rejected before the final ticket is issued.
- Multi-leg constructs (roll bets, accumulators) generate cascaded internal bets after settlement events.
- Operators require unified tracing through logs, Kafka events, and synchronous gRPC calls to audit each bet, ticket, and reinvestment.
- Earlier schemas had optional or missing identifiers, causing ambiguity when reconciling ticket, bet, and downstream settlement records.

## Decision
- **Every bet request must supply a client-visible `requestId`** that doubles as the correlation id.
- The platform issues a **ticketId** per request; each bet generated under the ticket also receives its own **betId**.
- **Correlation id propagation is mandatory** across all gRPC contracts, Kafka envelopes, and persistence schemas to stitch activities together.
- Metadata structure:
  - `ticketId` — generated once per accepted betting request.
  - `betId` — per bet entry (including derived roll-bet legs).
  - `correlationId` — end-to-end identifier; defaults to `requestId` from the channel, or generated server-side if absent.
  - `channel` — enum indicating sales channel (terminal, online, call centre, etc.) recorded on both ticket and bet.
- Specifications are updated across:
  - Kafka JSON event contracts under `docs/contracts/events/`.
  - Approved gRPC protobuf schemas under `common-proto/src/main/proto`.
  - Related API and persistence definitions.

## Consequences
- Operational monitoring gains a single identifier to filter logs and events, simplifying incident response and customer support.
- Roll bet reinvestment flows inherit the original correlation id, preserving audit traceability without inventing new ad-hoc keys.
- Data models in storage (ticket tables, bet tables, outbox/event store) align with messaging schemas, reducing integration bugs.
- Client channels must generate or pass through stable request ids; SDKs and REST adapters must enforce this.

## References
- `docs/schemas/bets/bet.yaml`, `docs/schemas/bets/betTicket.yaml` — Updated schema fields.
- `docs/contracts/events/event-envelope.yaml` — Canonical JSON envelope and correlation metadata.
- `common-proto/src/main/proto/*.proto` — gRPC request/response metadata (not Kafka contract source).
- `docs/design/USECASES/UC-001-PlaceBet.md` — Narrative on ticket creation and bet lifecycle.
