# Pool Service – Event Flow


## 1. Overview
Acts as the tote ledger, managing all accepted bets and publishing aggregation and status events.


## 2. High-Level Event Chain
| Stage | Event | Purpose | Consumers |
|--------|--------|----------|------------|
| 1 | `BetRegistered` | Confirms accepted bet | Settlement |
| 2 | `BetCancelled` | Reflects withdrawn/invalid bet | Settlement, Wagering |
| 3 | `PoolTotalsUpdated` | Provides running totals | Event Info |


## 3. Kafka Topics
- `bet.registered`
- `bet.cancelled`
- `pool.totals`


## 4. Reconciliation
- Provides `/reconcile/race/:id` API for Settlement comparison.