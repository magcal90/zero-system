# Wagering Service – Event Flow


## 1. Overview
Handles bet intake from customers and coordinates the PlaceBet Saga across Wallet and Bet Pool services.


## 2. High-Level Event Chain
| Stage | Event | Source | Consumer | Purpose |
|--------|--------|----------|-----------|----------|
| 1 | `BetPlaced` | Wagering | Pool | Initiate bet registration |
| 2 | `WalletDebitRequested` | Wagering | Wallet | Request fund lock |
| 3 | `WalletDebitCompleted` | Wallet | Wagering | Confirm funds deducted |
| 4 | `BetAccepted` | Pool | Wagering | Confirm bet success |
| 5 | `WalletRefundRequested` | Wagering | Wallet | Compensation on failure |


## 3. Kafka Topics
- `bet.placed`
- `wallet.debit.requested`
- `wallet.debit.completed`
- `wallet.refund.requested`


## 4. Error Handling
- Compensating Saga for explicit pool rejection after debit.
- Stale `POOL_REQUESTED` cases are reconciled by replay/trace before any refund action.
- Duplicate betId prevention via outbox idempotency.
