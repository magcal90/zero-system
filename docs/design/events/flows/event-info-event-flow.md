# Event Info Service – Event Flow


## 1. Overview
Aggregates and exposes read-only data for user interfaces, blending race, pool, and settlement info.


## 2. High-Level Event Chain
| Stage | Event | Source | Purpose |
|--------|--------|----------|----------|
| 1 | `RaceOpened` | Event | Display open races |
| 2 | `PoolTotalsUpdated` | Pool | Update real-time odds |
| 3 | `BetSettled` | Settlement | Display results and payouts |
| 4 | `WalletCreditCompleted` | Wallet | Reflect account balance changes |


## 3. Kafka Topics Consumed
- `race.*`
- `pool.totals`
- `bet.settled`
- `wallet.credit.completed`


## 4. Output
- REST/GraphQL endpoints for web/mobile.
- WebSocket or Server-Sent Events for live updates.