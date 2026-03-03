
# Zero Project — Kafka Topics (Unified Registry & Schemas)

This document unifies **topic registry + ACL guidance** and **schema governance** into one source of truth.

> Non-canonical: this file is descriptive only. Canonical event governance is
> [`docs/contracts/events/EVENT-GOVERNANCE.md`](../../contracts/events/EVENT-GOVERNANCE.md)
> and catalog is [`docs/contracts/events/event-catalog.yaml`](../../contracts/events/event-catalog.yaml).

- **Naming convention:** `zero.<service>.<type>.<vN>` where `<type>` ∈ { `cmd`, `evt`, `pub` }.
- **Headers (standardized):**
  ```yaml
  - traceparent
  - x-correlation-id
  - x-idempotency-key
  - x-retry-count
  ```
- **Guarantees:** Exactly-once (logical) via Outbox + idempotent handlers; otherwise At-least-once; Best-effort for non-critical fanout.

## 1. Topic Registry

| Topic | Key | Value Schema | Producer | Consumers | Guarantee | Notes |
|------|-----|---------------|----------|-----------|-----------|------|
| `zero.wagering.cmd.v1` | `ticketId` | `zero.wagering.v1.PlaceBetRequested` (TBD) | API/Wagering | Wagering | At-least-once | API ingress |
| `zero.pool.cmd.v1` | `poolId` | `zero.wagering.v1.BetPlaced` (TBD) | Wagering | Pool | At-least-once | Bet validation |
| `zero.pool.evt.v1` | `betId` | `zero.pool.v1.BetAccepted` / `BetRejected` | Pool | Wagering | At-least-once | Rejection → refund |
| `zero.wallet.cmd.v1` | `walletId` | `zero.wallet.v1.WalletDebitRequested` / `WalletRefundRequested` | Wagering/Settlement | Wallet | Exactly-once (logical) | Outbox + idempotency |
| `zero.wallet.evt.v1` | `walletId` | `zero.wallet.v1.WalletDebited` / `WalletRefundCompleted` / `WalletTransactionFailed` | Wallet | Wagering, Notification, EventInfo | At-least-once | Ledger facts |
| `zero.settlement.evt.v1` | `raceId` | `zero.settlement.v1.RaceResultPublished` / `DividendDeclared` | Settlement | EventInfo, Wagering | At-least-once | Append-only + revisions |
| `zero.ticket.evt.v1` | `ticketId` | `zero.ticket.v1.TicketUpdated` | Wagering | EventInfo, Notification | At-least-once | Account view updates |
| `zero.orchestrator.evt.v1` | `multiLegBetId` | `zero.orchestrator.v1.RollBetContinued` | Orchestrator | Wagering | Exactly-once (logical) | Workflow state |
| `zero.notification.evt.v1` | `userId` | `zero.notification.v1.NotificationDispatched` / `NotificationFailed` | Notification | EventInfo/Audit | Best-effort | Channel receipts |
| `zero.eventinfo.pub.v1` | varies | Public DTOs | EventInfo | WebPublisher | Best-effort | SSE/WebPush fanout |

## 2. Ownership & ACL Hints

- **Wagering**: produce `pool.cmd`, `wallet.cmd`, `ticket.evt`; consume `pool.evt`, `wallet.evt`, `settlement.evt`
- **Wallet**: consume `wallet.cmd`; produce `wallet.evt`
- **Pool**: consume `pool.cmd`; produce `pool.evt`
- **EventInfo**: consume `event.*`, `pool.evt`, `settlement.evt`, `ticket.evt`, `wallet.evt`; produce `eventinfo.pub`
- **Notification**: consume `ticket.evt`, `wallet.evt`, `settlement.evt`; produce `notification.evt`

> Final ACLs must be encoded via IaC (Terraform) with service accounts.

## 3. Serialization & Envelope

All messages use Protobuf. Shared types live in `schemas/common/common.proto`:

```protobuf
message BaseEvent {
  string event_id = 1;
  string source_service = 2;
  int64 event_version = 3;
  string occurred_at = 4; // RFC3339
  string traceparent = 5;
  string x_correlation_id = 6;
  string x_idempotency_key = 7;
  int32 x_retry_count = 8;
}
```

## 4. Retention (defaults)

- Command topics: 7 days
- Event topics: 30–90 days (pool/race: 30d; results/settlement: 90d)
- Compacted: pool totals, projections as needed

## 5. Deprecation Map (legacy → canonical)

| Legacy Topic | New Topic |
|--------------|-----------|
| `bet.placed` | `zero.pool.cmd.v1` (value: `BetPlaced`) |
| `bet.registered` | `zero.pool.evt.v1` (value: `BetAccepted`) |
| `bet.cancelled` | `zero.pool.evt.v1` (value: `BetRejected`) |
| `bet.settled` | `zero.settlement.evt.v1` (value: `BetSettled` or `DividendDeclared` per model) |
| `wallet.credit.completed` | `zero.wallet.evt.v1` (`WalletCreditCompleted` or `WalletRefundCompleted`) |
| `leg.settled` | `zero.settlement.evt.v1` (`LegSettled`) |
| `rollbet.continued` | `zero.orchestrator.evt.v1` (`RollBetContinued`) |

## 6. Inline Schema Excerpts

**Wallet — `WalletRefundRequested`**
```protobuf
message WalletRefundRequested {
  BaseEvent base = 1;
  string wallet_id = 2;
  Money amount = 3;
  string reason = 4; // "BetRejected"
  string bet_id = 5;
  string ticket_id = 6;
}
```

**Ticket — `TicketUpdated`**
```protobuf
message TicketUpdated {
  BaseEvent base = 1;
  string ticket_id = 2;
  string account_id = 3;
  string bet_id = 4;
  string status = 5; // ACCEPTED/REJECTED/SETTLED/PAID
  int64 refund_minor = 6;
}
```

> Full definitions in `schemas/<service>/*.proto`.
