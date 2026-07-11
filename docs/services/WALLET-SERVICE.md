# Wallet Service — Service-Level Design

**Context:** Account-based betting requires an immutable ledger with strong consistency at the wallet level and resilient event-driven integration with Wagering, Settlement, and Notification. This document defines contracts, topics, schemas, delivery guarantees, retries, and operational SLOs.

## Responsibilities
- Maintain wallet balances via an **immutable transaction ledger**.
- Process debits, credits, and refunds with **idempotency**.
- Expose **sync APIs** for balance/read and support the current **async wallet-command**
  path via Kafka for money movements.
- Planned direction: allow gRPC for immediate internal debit decisions where the
  place-bet flow requires a synchronous answer, while preserving durable wallet
  facts through Outbox + Debezium + Kafka.
- Publish **facts** (completed debits/credits) and **outcomes** (refund completed) for downstream consumers.

## Domain Model (Core)
- `Wallet`: `{ walletId, currency, status }`
- `Transaction`: immutable `{ transactionId, walletId, type: DEBIT|CREDIT|REFUND|ADJUST, amount, balanceAfter, referenceId, createdAt }`
- `IdempotencyKey`: unique key from caller `{source}:{referenceId}`

## Topics & Messages

### Commands (consumed by Wallet)
- **`WalletDebitRequested`** — request to debit funds for a bet (`zero.wallet.cmd.v1`)
- **`WalletCreditRequested`** — request to credit payout/dividend (`zero.wallet.cmd.v1`)
- **`WalletRefundRequested`** — refund from rejected bet / compensation (`zero.wallet.cmd.v1`)

### Events (produced by Wallet)
- **`WalletDebited`**
- **`WalletDebitFailed`** (non-retryable or max retries exceeded)
- Active integration contracts are governed by `docs/contracts/events/event-catalog.yaml`.

**Partitioning:**
- Key = `walletId` to ensure ordering per wallet.
- Replication: 3; Min ISR: 2.

**Kafka Contract Source** — see `docs/contracts/events/event-catalog.yaml` and the governed JSON envelope rules in `docs/contracts/events/EVENT-GOVERNANCE.md`.

## Delivery Guarantees
- **At-least-once** consumption with **idempotent command handling** (exactly-once semantics per wallet via `IdempotencyKey`).
- **Outbox Pattern** for publishing events: DB transaction inserts outbox row with the new Transaction; an outbox relay publishes to Kafka with the **same idempotency key**.
- **Idempotency rule:** `(walletId, idempotencyKey)` is unique. Duplicate commands are no-ops.

## API Surface
- **REST/GET** `/api/v1/wallets/{walletId}` → balance, currency, status
- **REST/GET** `/api/v1/wallets/{walletId}/transactions?page=&size=` → paged history (default page=0,size=20,max size=100)
- **Admin**: `/internal/health`, `/internal/metrics`

> Note: REST remains read-only for this document's public API surface. Durable
> mutation facts stay event-driven; immediate internal mutation decisions may be
> exposed through gRPC as described in
> `docs/plans/service-modularization-and-event-strategy-plan.md`.

## Failure & Retry
- Command consumer retry with **exponential backoff** (up to 6 attempts: 1s, 2s, 4s, 8s, 16s, 32s).
- On permanent failure → publish `WalletDebitFailed` and route the command to **DLQ topic** `<source-topic>.dlq` (for example `zero.wallet.cmd.v1.dlq`) with headers:
  - `x-retries`, `x-error`, `x-idempotency-key`.
- Outbox relay retries indefinitely (no data loss), with alert after 5 minutes of lag.

## Observability
- Metrics: `wallet_debit_latency_ms`, `wallet_outbox_lag_ms`, `wallet_balance_mismatch_count` (should be 0).
- Tracing: Propagate `traceparent` from incoming messages; annotate transactionId.
- Logs: Structured JSON with `walletId`, `transactionId`, `idempotencyKey`.

## SLOs
- P50 command-to-event < 150 ms, P99 < 1.5 s under nominal load.
- Zero double-debit/credit per wallet (enforced by idempotency uniqueness).
