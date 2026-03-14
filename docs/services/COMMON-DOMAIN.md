
# COMMON-DOMAIN.md

> Zero Project · Shared Domain & Contracts · Clean/Hexagonal · DDD · Kafka · Outbox · CQRS

## 1) Purpose & Scope
`common-domain` centralizes **shared models**, **value objects**, **enumerations**, and **errors** used by Wagering, Pool, Settlement, Wallet, Event, and Event Info services. Kafka contract governance now lives under `docs/contracts/events/`; protobuf remains only for approved gRPC surfaces and legacy migration compatibility.

This module provides:
- **Domain primitives**: Money, Currency, Stake, Percent, Mask, RunnerId, PoolId, RaceId, TicketId, AccountId.
- **Enums**: Channel, ProductType, SelectionType, BetStatus, PoolStatus, RaceStatus, Currency.
- **Events/Commands**: canonical Kafka contracts are defined in `docs/contracts/events/` and activated via `docs/contracts/events/event-catalog.yaml`.
- **Errors**: standardized error codes (e.g., `ERR_POOL_CLOSED`, `ERR_WALLET_INSUFFICIENT_FUNDS`).

## 2) Architecture & Packaging
- Pure domain + contracts (no frameworks).  
- Language targets: Java/Kotlin shared domain types plus contract documentation under `docs/contracts/events/`.
- Published as a versioned artifact; used as dependency by services.

```
common-domain/
  src/main/java/com/zero/common/domain/...
  src/main/proto/*.proto
  src/main/resources/schemas/*.json
```

## 3) Core Value Objects
- **Money**: amount (long, minor units) + currency (ISO 4217). Rationale: precision and deterministic arithmetic.
- **Stake**: unitPrice (Money), betUnit (fraction), numCombinations (int), totalStake (Money) with guard invariants: `total = unitPrice * betUnit * numCombinations`.
- **Mask**: 64-bit **BIGINT** for WIN/PLACE (fast bitwise ops); JSON hex arrays for exotics.  
- **Ids**: ULID/KSUID-style sortable strings for tickets/bets; UUID for events (messageId/correlationId).

## 4) Enumerations
- **Channel**: ONLINE, RETAIL, AGENT.  
- **ProductType**: WIN, PLACE, QPL, QTT, TRIO, TCE, DBL, TRB, TT, etc.  
- **SelectionType**: SINGLE, BOX, BANKER, DOUBLE_BANKER, SYSTEM, MULTILEG.  
- **BetStatus**: PENDING, ACCEPTED, REJECTED, SETTLED, VOID, REFUNDED.  
- **PoolStatus**: SCHEDULED, OPEN, CLOSED, ABANDONED.  
- **RaceStatus**: SCHEDULED, OPEN, JUMPED, RESULTED, FINAL.  
- **Currency**: SGD, HKD, JPY, USD, etc.

## 5) Common Headers & Envelope
All Kafka commands/events share a common **envelope** and headers:
```json
{
  "messageId":"uuid",
  "correlationId":"uuid",
  "causationId":"uuid",
  "sentAt":"2025-10-31T04:05:06.789Z",
  "tenantId":"ZP",
  "actor":{"type":"SERVICE|ACCOUNT|TERMINAL","id":"..."},
  "payload":{}
}
```
Kafka headers: `traceId`, `schemaVersion`, `messageType`, `messageName`, `messageGroup` (e.g., `wagering`, `pool`, `settlement`).

## 6) Kafka Contract Definitions
Authoritative source of truth for Kafka contracts is `docs/contracts/events/`. Integration contracts are active only when listed in `docs/contracts/events/event-catalog.yaml`.

Key messages (abbrev):
- `PlaceBetRequest`, `BetCalculated`  
- `WalletDebitRequested`, `WalletDebitCompleted`, `WalletDebitFailed`  
- `PoolRegisterRequested`, `PoolRegisterAccepted`, `PoolRegisterRejected` (planned unless cataloged)  
- `TicketIssued`, `BetRejected`, `WalletRefundRequested`  
- Active examples include `RaceOpened`; additional race lifecycle/result events are planned unless cataloged in `docs/contracts/events/event-catalog.yaml`.  
- `DividendDeclared`, `PoolSnapshot` (active); `PoolTotalsUpdated` (planned unless cataloged)

## 7) Error Model
Standard error payload:
```json
{"code":"ERR_POOL_CLOSED","message":"Pool closed","details":{"poolId":"...","at":"2025-10-31T..."}} 
```
Mapped to HTTP 4xx/5xx for read APIs; Kafka DLQ embeds error with envelope snapshot.

## 8) Time & Clocks
- All events use **UTC** timestamps with explicit timezone.  
- `Race` stores **localStartTime** and **operatorStartTime** (design decision §62).

## 9) Rounding
- Canonical rounding policy is `docs/contracts/dividends/ROUNDING-POLICY.md`.
- Dividend per unit: rounded down to the nearest whole dollar.
- Payout amounts: rounded down to the nearest whole dollar.

## 10) Idempotency & Exactly-Once
- `clientRequestId` (+ account/channel) for idempotent PlaceBet.  
- Outbox & consumer idempotency tables recommended.  
- Message keys: partition by **poolId** (pool topics) and **walletId/accountId** (wallet topics).

## 11) Security
- JWT claims contract (issuer, audience, subject=accountId), mTLS between services, Kafka ACL groups.  
- PII minimization: tickets anonymized for analytics topics.

## 12) Testing Contracts
- Schema compatibility for Kafka is enforced through contract docs, catalog governance, and runtime/consumer tests. Protobuf compatibility remains relevant only for approved gRPC APIs.
- Golden samples under `src/test/resources/contracts` for each message type.

## 13) Example IDs & Masks
- Runner bit mask example (runners 1..63):  
  - Horse #1 → `0x1`, #2 → `0x2`, #5 → `0x10` (WIN/PLACE).  
  - PLACE check: `(mask & placeMask) != 0`.

## 14) Versioning Strategy
- `x.y.z` semantic versioning. Backwards-compatible field additions allowed; breaking changes require new message name `*.v2`.

## 15) References
- Clean Architecture (2012), internal slides, ADRs (esp. §81–§90).
