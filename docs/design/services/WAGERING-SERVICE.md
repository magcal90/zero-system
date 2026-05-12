# WAGERING-SERVICE.md

> Zero Project · Clean/Hexagonal Architecture · DDD · Kafka · Saga · Outbox · CQRS

## 1) Purpose & Scope

The **Wagering Service** is the intake and orchestration layer for **bet placement**. It:
- Validates requests (race/pool availability, bet rules, stake limits).
- Expands selections (BOX/BANKER/SYSTEM/etc.) via the **Bet Calculator** to compute `numCombinations` and `totalStake`.
- Runs the **PlaceBet Saga** across **Wallet Service** (debit/refund) and **Bet Pool Service** (register bet into pool).
- Issues **Tickets** for accepted bets (account-based/online channel).
- Emits events for downstream projections (Event Info, Settlement, Reporting).

> Two variants exist per ADR-005: **OnlineWageringService** (with Wallet) and **RetailWageringService** (cash, no Wallet). This document focuses on **Online**; Retail notes included where behavior differs.

## 2) Architectural Style

- **Clean/Hexagonal Architecture**
    - Domain Core: entities (Bet, Ticket), value objects (Stake, SelectionMask), policies (ValidationRules), services (BetCalculator, WageringOrchestrator).
    - Application Layer: use cases (`PlaceBet`, `CancelPendingBet`), ports (WalletPort, BetPoolPort, EventPort, RepositoryPort).
    - Adapters: Kafka consumers/producers, REST/GraphQL read APIs (read-only), JPA/Flyway persistence, Idempotency store.
- **DDD** aggregates: `Bet`, `Ticket`, `BetBatch` (internal), `MultiLegBet` request passthrough to Orchestrator.
- **CQRS**: commands/events over Kafka; read models exposed via REST/GraphQL for UI.
- **Sagas** + **Outbox** + **Idempotency** for exactly-once effects.

## 3) Responsibilities

1. **Bet Validation**
    - Race/pool open sourced from the cached `PoolStateProjection`, a persisted view (`wagering_pool_state`) built from Pool/Event lifecycle Kafka topics.
    - Selection schema + size limits (e.g., WIN/PLACE optimized mask, exotics via mask list).
    - Stake min/max, channel/account checks, risk controls.
2. **Bet Calculation**
    - Expand BOX/BANKER/SYSTEM/DOUBLE_BANKER to count canonical combinations,
      compute `numCombinations`, `unitPrice`, and `totalStake`.
    - Preserve original masks for ticket audit/display, but pass enough
      selection detail for Pool and Settlement to derive canonical expanded
      selection keys.
    - Use **mask encoding** per design decisions (single `BIGINT` mask for WIN/PLACE; JSON hex array for exotics).
3. **PlaceBet Saga**
    - Debit wallet → register bet in pool → emit `TicketIssued` on accept.
    - Compensate with `WalletRefundRequested` on explicit rejection.
    - For stale `POOL_REQUESTED` timeouts after debit, treat replay/trace as the first recovery path until pool acceptance is ruled out.
4. **Ticketing**
    - Create `Ticket` with accepted bets only; rejected bets captured under `BetBatch` history.
5. **Observability & Audit**
    - Correlation IDs, outbox/audit log, metrics & tracing, Archival.

## 4) Key Dependencies

- **Wallet Service** (debit/refund funds).
- **Bet Pool Service** (accept/reject bet into tote pool).
- **Event Service** (race/pool lifecycle, horse scratches).
- **Event Info Service** (consumes Wagering events for read-side).

## 5) Topics & Contracts (Kafka)

> **Durable cross-service facts remain Kafka + Outbox + Debezium.** Immediate
> cross-service business decisions may move to gRPC where the modularization
> plan calls for a synchronous answer, while public HTTP stays boundary-facing.
> See `docs/plans/service-modularization-and-event-strategy-plan.md`.

### 5.1 Commands (consumed)
- `wagering.place-bet.request.v1`
- `wagering.cancel-pending-bet.request.v1` (best-effort before pool close)
- `wagering.place-multileg-bet.request.v1` (passthrough to Orchestrator for roll bets)

**Envelope (all commands)**
```json
{
  "messageId": "uuid",
  "correlationId": "uuid",
  "causationId": "uuid",
  "sentAt": "2025-10-31T09:12:33.456Z",
  "tenantId": "ZP",
  "actor": {"type":"ACCOUNT","id":"acc-123"},
  "payload": { /* command-specific */ }
}
```

**PlaceBetRequest v1 (payload)**
```json
{
  "channel": "ONLINE",
  "accountId": "acc-123",
  "bets": [{
    "poolId": "pool-789",
    "product": "WIN|PLACE|TRIO|QTT|...",
    "unitPrice": 2,
    "selections": {
      "type": "SINGLE|BOX|BANKER|DOUBLE_BANKER|SYSTEM",
      "masks": ["0x0000000000000004"]  // WIN/PLACE: one BIGINT hex mask; exotics: array
    }
  }],
  "clientRequestId": "client-abc-001"
}
```

### 5.2 Events (produced)
- `wagering.bet-validated.v1`
- `wagering.wallet-debit-requested.v1`
- `wagering.wallet-debit-completed.v1`
- `wagering.wallet-debit-failed.v1`
- `wagering.pool-register-requested.v1`
- `wagering.pool-register-accepted.v1`
- `wagering.pool-register-rejected.v1`
- `wagering.ticket-issued.v1`
- `wagering.bet-rejected.v1` (validation failure pre-saga)
- `wagering.wallet-refund-requested.v1` (compensation)
- `wagering.multileg-bet-forwarded.v1`

**TicketIssued v1 (payload)**
(Only accepted bets included; contains stable, immutable ticket contract.)
```json
{
  "ticketId": "tkt-20251031-000123",
  "accountId": "acc-123",
  "channel": "ONLINE",
  "issuedAt": "2025-10-31T09:12:40.002Z",
  "totalStake": 24,
  "currency": "SGD",
  "bets": [{
    "betId": "bet-abc",
    "poolId": "pool-789",
    "product": "WIN",
    "numCombinations": 12,
    "unitPrice": 2,
    "totalStake": 24,
    "selections": {"type":"BOX","masks":["0x000000000000001E"]}
  }]
}
```

> **Note:** Kafka contract shape is governed by the JSON/YAML event contracts under `docs/contracts/events/`. Protobuf in `common-proto` remains relevant only for the approved wagering gRPC surface and legacy compatibility paths.

## 6) PlaceBet Saga (Online)

1. **Validate & Calculate**
    - Load race/pool snapshot from Event projection cache; ensure OPEN.
    - Expand selections → `numCombinations` → `totalStake`.
    - Persist `BetBatch` (PENDING) + **Idempotency** keyed by `clientRequestId`.
2. **Wallet Debit**
    - Produce `wallet.debit.requested.v1` (or sync via WalletPort) with `amount = totalStake`.
    - Await `WalletDebited` / `WalletDebitFailed` (with timeouts & retry/backoff).
3. **Pool Register**
    - On debit success, produce `pool.register.requested.v1` with original masks
      plus the computed combination count; Pool expands to canonical
      per-selection investment keys.
    - Await `PoolRegisterAccepted` / `PoolRegisterRejected`.
4. **Outcome**
    - On accept → issue **Ticket**, emit `ticket-issued.v1`.
    - On explicit reject → emit `wallet-refund-requested.v1` and mark bets REJECTED; no ticket.
    - On stale timeout after debit with no final pool event visible yet → classify the saga for replay/trace versus refund review; do not auto-refund purely on timeout.
5. **Idempotency**
    - Every step stores **saga state**; duplicate `clientRequestId` returns prior outcome.

> Retail variant: **Skip Wallet**. After validation, go directly to Pool Register; emit `ticket-issued` on accept.

## 7) Bet Calculator Rules (extract)

- **WIN/PLACE**: a mask may contain multiple selected runners; each runner is
  one expanded combination.
- **FORECAST/PLACE_FORECAST**: expand to unordered 2-runner combinations.
- **TRIO/QUADRO**: expand to unordered sorted 3-runner/4-runner combinations.
- **TIERCE/QUARTET**: expand to ordered exact 3-runner/4-runner permutations
  when the selection method covers multiple orderings.
- **TRIPLE_TRIO**: expand as unordered trio combinations per leg.
- **ROLL_WIN**: preserve ordered leg sequence; winnings/refunds roll between
  legs.
- **SYSTEM**: derive all k-combinations per product rules; cap with configured upper bounds.
- **Roll/Multi-Leg**: do not settle here—forward to **Workflow Orchestrator** after initial validation and wallet handling if using “internal stake carry-forward” (Option B).

Canonical keys use sorted commas for unordered products (`FORECAST:1,2`,
`TRIO:1,2,3`) and dashes for ordered products (`TIERCE:1-2-3`,
`QUARTET:1-2-3-4`). `numCombinations` must equal the number of canonical
expanded combinations; `lineCount` must not be authoritative.

## 8) Persistence Model (write-side)

- `bet_batch` (id, accountId, channel, totalStake, status: PENDING|COMPENSATED|COMPLETED|REJECTED, createdAt)
- `bet` (id, batchId, poolId, product, unitPrice, numCombinations, totalStake, selectionType, masks_json, status)
- `ticket` (id, accountId, channel, issuedAt, totalStake, currency)
- `ticket_bet` (ticketId, betId)
- `idempotency_key` (clientRequestId, accountId, status, outcome_ref, updatedAt)
- `saga_state` (batchId, step, envelope_snapshot, lastEventAt)
- **Outbox** (id, topic, key, payload, headers, nextRetryAt, attempts)

> Flyway migrations under `wagering-service/wagering-persistence`.

## 9) Read Models (projections)

- `ticket_view` (by ticketId/accountId)
- `bet_view` (status timeline, reasons for rejection)
- `pool_availability_view` (backed by `wagering_pool_state`, exposed via `/api/v1/wagering/pools/availability` and `/api/v1/wagering/pools/{poolId}/availability`)
- **HTTP/GraphQL (read-only)**:
    - `GET /api/tickets/{ticketId}`
    - `GET /api/accounts/{accountId}/tickets?from&to&page&size`
    - `GET /api/bets/{betId}`

> Event Info Service remains the public read gateway; these endpoints are internal/operational.

## 10) Validation Matrix

- **Lifecycle**: Race OPEN, Pool OPEN; no **RaceClosed** or **RaceJumped** received.
- **Selections**: content, size, duplicates, banked positions, scratches (single-leg products refund; multi-leg products substitute or roll forward per product rules).
- **Stake**: `unitPrice >= minUnit`, total ≤ per-bet and per-account caps; currency consistent.
- **Risk/Compliance**: velocity per account/IP; AML flags; self-exclusion.
- **Idempotency**: enforce per `clientRequestId` + `accountId`.

## 11) Error Handling & Compensation

- **Pool Closed during saga** → reject + `wallet-refund-requested`.
- **Wallet timeout** → retry with backoff; final fail → reject.
- **Pool timeout** → queue DLQ with alert; classify stuck `POOL_REQUESTED` sagas for replay-first recovery before any compensation.
- **Poison messages** → send to DLQ with envelope & reason; SRE runbook link.
- **Partial acceptance** → only accepted bets make it to Ticket; others rejected + comment.

## 12) Configuration

```yaml
wagering:
  minUnitStake: 1
  maxTotalStake: 5000
  calculator:
    maxCombinations: 50000
    expandTimeoutMs: 100
  saga:
    wallet:
      requestTopic: wallet.debit.requested.v1
      timeoutMs: 3000
      retryBackoff: 200,800,2000
    pool:
      requestTopic: pool.register.requested.v1
      timeoutMs: 1500
      retryBackoff: 200,800,2000
  outbox:
    maxAttempts: 10
    retryBackoffMs: 500,2500,5000,15000
```

## 13) Security

- Channel auth via gateway; **accountId** from JWT claims (issuer/audience validated per SECURITY.md).
- Service-to-service mTLS; Kafka SASL/SCRAM or mTLS; topic-level ACLs.
- PII minimization in logs; encryption at rest for batches/tickets where required.

## 14) Observability

- **Metrics**: validation failures, saga durations, wallet/pool timeouts, DLQ counts, combinations per bet, TPS.
- **Tracing**: propagate `traceId`/`correlationId` through Wallet/Pool.
- **Logging**: structured JSON with redaction; outbox/audit trails immutable.

## 15) Testing Strategy

- **Unit**: BetCalculator cases (BOX, BANKER, SYSTEM), idempotency, selection masks.
- **Contract**: Kafka schema compatibility (producer/consumer), controller read endpoints.
- **Integration**: Saga happy-path & compensations with Testcontainers (Kafka, DB).
- **E2E**: with Event/Wallet/Pool sims; race closing edge conditions (burst at jump).
- **Non-Functional**: load test combination expansion and saga throughput.

## 16) Open Questions / TODO

- Complete the JSON Kafka contract set for any remaining wagering command/event gaps and keep gRPC protobuf limited to the approved wagering sync surface.
- Confirm favourite-ranking source and tie-breaker for multi-leg scratch substitutions across imported race feeds.
- Clarify **SYSTEM** product caps by jurisdiction.
- Retail variant: printer & offline-safe queueing; ticket serialization format.
- Commingling integration (future): adaptors & resulting differences.

---

### Appendix A — Data Examples

**WIN (BOX of 5 runners)** → mask `0x000000000000001E` → `numCombinations = 5`, `unitPrice=2` ⇒ `totalStake=10`.

**TRIO (1 banker + 4 others)** → choose 2 from 4 to join banker → `C(4,2)=6` combinations.

**PLACE settlement check**: `(mask & placeMask) != 0`.

---

### Appendix B — Sequence (PlaceBet Saga, condensed)

1) Client → `wagering.place-bet.request.v1`
2) Wagering: Validate+Calculate → `wallet.debit.requested.v1`
3) Wallet → `account.wallet.debited.v1`
4) Wagering → `pool.register.requested.v1`
5) Pool → `pool.register.accepted.v1`
6) Wagering → `wagering.ticket-issued.v1`

On reject at (5): Wagering → `wagering.wallet-refund-requested.v1` → Wallet refunds.

---

**References**
- Martin, Robert C. “The Clean Architecture” (2012)
- Internal slides: Clean/Hexagonal Architecture; DDD Intro
- GitHub reference project: agelenler/food-ordering-system (structure inspiration)
- Zero Project ADRs and design decisions (SYSTEM-DESIGN.md, SERVICE-DEPENDENCIES.md, CONSIDERATIONS.md)
