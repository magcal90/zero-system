# Event Service – Event Flow


## 1. Overview
Defines lifecycle events for meetings, races, and pools. These are the temporal anchors for all downstream processes.


## 2. High-Level Event Chain
| Stage | Event | Purpose | Consumers |
|--------|--------|----------|------------|
| 1 | `RaceOpened` | Marks start of betting window | Wagering, Pool |
| 2 | `RaceClosed` | Prevents further bets | Wagering, Pool |
| 3 | `RaceAbandoned` | Cancels race/pools | Pool, Settlement |
| 4 | `RaceResultPublished` | Publishes official results | Settlement, Event Info |
| 5 | `PoolActivated` / `PoolCancelled` | Manages pool lifecycle | Wagering, Event Info |


## 3. Kafka Topics
- `race.opened`
- `race.closed`
- `race.abandoned`
- `race.result`
- `pool.activated`
- `pool.cancelled`


## 4. Observability
- Ensure timely publication relative to scheduled race times.