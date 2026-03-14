# Zero Project – Kafka Topics Schema Reference

## 1. Purpose
Defines canonical structure, ownership, and consumption for all Kafka topics across Zero Project. Enables schema registry alignment and consistent serialization.

This document is descriptive. Canonical Kafka contracts live under [`docs/contracts/events/`](../../contracts/events/).

---

## 2. Serialization
Kafka events use a JSON envelope and JSON payload defined in the event contract catalog.

See:
- [`docs/contracts/events/event-envelope.yaml`](../../contracts/events/event-envelope.yaml)
- [`docs/contracts/events/event-catalog.yaml`](../../contracts/events/event-catalog.yaml)

---

## 3. Topic Registry

| Topic | Owner | Producers | Consumers | Schema | Key | Partition | Retention |
|--------|--------|------------|-------------|----------|------|-------------|------------|
| `race.opened` | Event | Event | Wagering, Pool, Info | `RaceOpenedEvent` | raceId | raceId | 30d |
| `race.closed` | Event | Event | Wagering, Pool | `RaceClosedEvent` | raceId | raceId | 30d |
| `race.result` | Event | Event | Settlement, Info | `RaceResultPublishedEvent` | raceId | raceId | 90d |
| `pool.activated` | Event | Event | Pool | `PoolActivatedEvent` | poolId | poolId | 30d |
| `pool.cancelled` | Event | Event | Pool, Settlement | `PoolCancelledEvent` | poolId | poolId | 30d |
| `pool.totals` | Pool | Pool | Info | `PoolTotalsUpdatedEvent` | poolId | poolId | compacted |
| `bet.placed` | Wagering | Wagering | Pool | `BetPlacedEvent` | betId | betId | 7d |
| `bet.registered` | Pool | Pool | Settlement, Wagering | `BetRegisteredEvent` | betId | betId | 14d |
| `bet.cancelled` | Pool | Pool | Settlement | `BetCancelledEvent` | betId | betId | 14d |
| `bet.settled` | Settlement | Settlement | Wallet, Info | `BetSettledEvent` | betId | betId | 90d |
| `wallet.debit.requested` | Wagering | Wagering | Wallet | `WalletDebitRequestedEvent` | walletId | walletId | 7d |
| `wallet.debit.completed` | Wallet | Wallet | Wagering | `WalletDebitCompletedEvent` | walletId | walletId | 7d |
| `wallet.credit.requested` | Settlement | Settlement | Wallet | `WalletCreditRequestedEvent` | walletId | walletId | 14d |
| `wallet.credit.completed` | Wallet | Wallet | Info | `WalletCreditCompletedEvent` | walletId | walletId | 90d |
| `transaction.created` | Wallet | Wallet | BI/Accounting | `TransactionCreatedEvent` | transactionId | walletId | compacted |
| `reconcile.report` | Settlement | Settlement | Ops | `ReconcileReportEvent` | raceId | raceId | 30d |
| `leg.settled` | Settlement | Settlement | Orchestrator | `LegSettledEvent` | betId | raceId | 30d |
| `rollbet.continued` | Orchestrator | Orchestrator | Wagering | `RollBetContinuedEvent` | rollBetId | rollBetId | 14d |
| `workflow.completed` | Orchestrator | Orchestrator | Notification/BI | `WorkflowCompletedEvent` | workflowId | workflowId | 30d |

---

## 4. Common Headers
| Header | Description |
|---------|--------------|
| `correlationId` | Links all events in a saga (e.g., PlaceBet → Settle → Credit). |
| `causationId` | Parent event causing this emission. |
| `schemaVersion` | Event schema descriptor version. |
| `tenantId` | Multitenant operator segregation. |

---

## 5. Schema Evolution
1. Only additive field changes permitted.
2. Never remove or rename existing fields.
3. Each version increments `schemaVersion` header.
4. Validate compatibility via CI using `./tools/verify-docs.sh` and the contract tests.

---

## 6. Governance & Ownership
| Service | Produces | Consumes |
|----------|-----------|-----------|
| Event | `race.*`, `pool.*` | — |
| Wagering | `bet.placed`, `wallet.debit.requested` | `wallet.debit.completed`, `rollbet.continued` |
| Bet Pool | `bet.registered`, `bet.cancelled`, `pool.totals` | `bet.placed`, `race.*` |
| Settlement | `bet.settled`, `reconcile.report` | `bet.registered`, `bet.cancelled`, `race.result` |
| Wallet | `wallet.*`, `transaction.created` | `wallet.*`, `bet.settled` |
| Event Info | — | `race.*`, `pool.*`, `bet.settled`, `wallet.credit.completed` |
| Orchestrator | `rollbet.continued`, `workflow.completed` | `leg.settled` |

---

## 7. Security & PII
- Avoid personal data fields in payloads.
- Use `bettorId` or pseudonymized identifiers only.
- Encrypt sensitive content if regulated.

---

## 8. Observability Fields
All events embed telemetry data for distributed tracing.
- `traceId`, `spanId`
- `producerHost`, `producerVersion`
- `processingDurationMs`

---

## 9. Example Contracts
- [`docs/contracts/events/bet-registered.yaml`](../../contracts/events/bet-registered.yaml)
- [`docs/contracts/events/settlement-completed.yaml`](../../contracts/events/settlement-completed.yaml)

---

## 10. Future Extensions
- Add compacted audit topic `system.audit`.
- Integrate schema registry into CI/CD pipelines.
- Define derived schema artifacts for non-Java consumers if needed.

**End of File – kafka-topics-schema.md**
