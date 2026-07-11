# POOL-SERVICE.md

> Zero Project · Tote Engine · Clean/Hexagonal · DDD · Kafka · CQRS

## 1) Purpose & Scope
The **Pool Service** is the tote engine that **registers bets** into pools, maintains **pool totals**, applies **commissions & carry-overs**, computes **estimated dividends**, and publishes `pool-snapshot` events (active catalog contract). Additional projection events such as `PoolTotalsUpdated` are planned/non-canonical until cataloged. It is **not** responsible for per-bet settlement—that is the Settlement Service.

## 2) Architecture
- **Hexagonal**: domain core (Pool, PoolTotals, PoolRules), application (RegisterBet, ClosePool), adapters (Kafka consumers, outbox persistence, read/write persistence).
- **DDD Aggregates**: `Pool`, `PoolTotals`, [`Meeting`/`Race` projections read-only].
- **CQRS**: current registration flow is event-driven, with read projections
  served by Event Info and internal ops endpoints.
- Planned direction: add gRPC for immediate pool accept/register decisions in
  the place-bet path where a synchronous answer is required, while retaining
  durable pool facts through Outbox + Debezium + Kafka.
- **Partitioning**: Kafka keyed by `poolId` to serialize pool updates.

## 3) Responsibilities
- Accept or reject bet registration requests from Wagering (race/pool lifecycle, limit checks).
- Aggregate **stakes by product/selection** (fast Settlement lookup).
- Publish active catalog events (`bet-registered`, `pool-snapshot`); additional projection events (for example `PoolTotalsUpdated`, `FavoriteUpdated`) are planned/non-canonical until cataloged.
- Handle **pool lifecycle** (OPEN → CLOSED → ABANDONED).
- Persist immutable **bet entries** (lightweight) or summary-only per design (choose via config).

## 4) Topics & Contracts

### Consumed (active catalog contracts)
- `race-opened` (`com.zero.events.race.v1.RaceOpened`) via `zero.event.evt.v1`
- `bet-placed` (`com.zero.events.bet.v1.BetPlaced`) via `zero.wagering.evt.v1`
- `wallet-debited` (`com.zero.events.wallet.v1.WalletDebited`) via `zero.wallet.evt.v1`
- Any additional consumed topics are non-canonical until added to `docs/contracts/events/event-catalog.yaml`.

**Planned command example (`PoolRegisterRequested v1`, non-canonical until cataloged)**
```json
{
  "poolId":"pool-789",
  "raceId":"race-456",
  "product":"WIN|PLACE|TRIO|QTT|...",
  "accountId":"acc-123",
  "betId":"bet-abc",
  "unitPrice":2,
  "numCombinations":12,
  "totalStake":24,
  "selectionType":"BOX",
  "masks":["0x000000000000001E"],
  "receivedAt":"2025-10-31T09:12:38Z"
}
```

### Produced (active catalog contracts)
- `bet-registered` (`com.zero.events.bet.v1.BetRegistered`) via `zero.pool.evt.v1`
- `pool-snapshot` (`com.zero.events.pool.v1.PoolSnapshot`) via `zero.pool.evt.v1`
- Additional lifecycle/projection events are design intents and non-canonical until added to `docs/contracts/events/event-catalog.yaml`.

## 5) Acceptance Rules
- Pool **OPEN** and race **OPEN** (read from Event projection).
- **Cutoff guard**: reject if `now >= operatorCloseTime` or if closure/jump status is observed from authoritative lifecycle state.
- **Max combinations/total stake** per product and jurisdiction.
- **Scratched runners**: configurable policy (reject or auto-adjust).
- **Idempotency** on `betId` within `poolId`.

## 6) Aggregation Model
Two recommended concurrency models (design note §89):
1) **ConcurrentHashMap + LongAdder** (default) — fast in-memory counters per `PoolKey`.
2) **Queue + Worker** (partition by `poolId`) — serialized updates for very high TPS.

**Aggregation Keys**
- Pool must expand each accepted bet into canonical simple selection keys before
  updating investment totals.
- WIN/PLACE: one key per selected runner, e.g. `WIN:1`, `PLACE:7`.
- FORECAST and PLACE_FORECAST: unordered 2-runner keys, e.g. `FORECAST:1,2`.
- TRIO and QUADRO: unordered sorted set keys, e.g. `TRIO:1,2,3`.
- TIERCE and QUARTET: ordered exact sequence keys, e.g. `TIERCE:1-2-3` and
  `QUARTET:1-2-3-4`.
- TRIPLE_TRIO: per-leg unordered trio keys joined by leg, e.g.
  `TRIPLE_TRIO:1,2,3/4,5,6/7,8,9`.
- ROLL_WIN: ordered leg sequence keys, e.g. `ROLL_WIN:L1:1/L2:3`.
- Do not use a hash of the aggregate masks as the authoritative pool total key.
- Store totals in **minor units** (Money long).
- Add `totalStake / numCombinations` to each expanded selection key. Add the
  original total stake to the gross pool once.

## 7) Persistence
- `pool` (poolId, raceId, product, status, commissionRate, carryOver, createdAt, updatedAt)
- `pool_totals` (poolId, selectionKey, totalStake, lastUpdatedAt)
- `pool_snapshot` (poolId, json, version, createdAt) for audit/time-travel
- `pool_odds_projection` (poolId, raceId, gross/net, currency, dividends_json, expiresAt) feeds reconciliation/read APIs
- Optional `pool_bet_entry` (poolId, betId, accountId, totalStake, receivedAt) if detailed audit needed
- **Outbox** table written in the same transaction as pool state changes; Debezium CDC routes rows to Kafka topics.

Flyway migrations under `pool-service/pool-persistence`.

## 8) Commissions & Carry-Over
- Commission: apply **Percent** to **Gross Pool** → **Net Pool**.
- Carry-over: add previous rollover before estimating dividends.
- Configuration per jurisdiction/product with effective dates (versioned rules).

## 9) Estimated Dividends
- WIN/PLACE: derived from expanded per-runner investment totals.
- Forecast-family, Trio/Quadro, Tierce/Quartet, Triple Trio, and Roll products:
  derived from canonical expanded selection-key investment totals. Unordered
  products use sorted comma keys; ordered products preserve position order with
  dash keys.

`pool-snapshot` payload excerpt:
```json
{
  "poolId":"pool-789",
  "grossPool": 250000,
  "netPool": 232500,
  "updatedAt":"2025-10-31T09:12:58Z",
  "topSelections":[{"key":"WIN:5","stake":56000}, {"key":"TRIO:4,5,6","stake":12000}]
}
```

## 10) Lifecycle & Cutover
- On race/pool closure command (planned contract): stop accepting new bets, publish final snapshot.
- On official result publication event (when active/cataloged): freeze totals for Settlement; any late messages routed to DLQ and investigated.
- **Abandonment** handling and corresponding emitted event are planned and non-canonical until cataloged.

## 11) Read APIs (internal)
- `GET /api/v1/pools/{poolId}` → status, rules, current totals
- `GET /api/v1/pools/reconciliation/races/{raceId}` → persisted gross/net totals + estimated dividends for downstream reconciliation (stale flag when cache expired)
- Race-based list/query endpoints are planned/non-canonical until added to `docs/specs/openapi/pool-service.openapi.yaml`.
- SSE/GraphQL for ops console (optional; Event Info is public gateway)

## 12) Configuration
```yaml
pool:
  aggregationModel: CHM           # CHM or QUEUE
  commission:
    default: 0.07                 # 7% default
  carryOver:
    enabled: true
  cutoffSkewMs: 300               # pre-close guard
  reconciliation:
    ttl: PT1H                     # cache validity for odds snapshots exposed via reconciliation API
  outbox:
    maxAttempts: 10
```

## 13) Security
- mTLS, Kafka ACLs, JWT scopes for admin lifecycle commands.
- Redact PII; pool does not retain account identifiers in totals.

## 14) Observability
- Metrics: accept/reject counts, TPS, time to close, DLQ, net/gross pool, top selection shifts.
- Tracing: correlation with Wagering message flow.
- Logs: structured JSON with poolId keying.

## 15) Testing Strategy
- Unit: acceptance rules, commission math, carry-over, mask hashing.
- Contract: JSON Kafka contracts listed in `docs/contracts/events/event-catalog.yaml`.
- Integration: high-TPS aggregation, cutover at close, DLQ on late messages.
- Performance: run the JMH harness in `tests/performance/pool-load` to benchmark CHM vs QUEUE (e.g., `java -jar tests/performance/pool-load/target/pool-load-*-benchmarks.jar`).

## 16) Open Questions
- Exact estimated dividend models for exotics (performance vs accuracy tradeoffs).
- Persistence of per-bet entries vs summaries only—operator compliance requirements vary.
- Commingling adapters (future): inbound/outbound bridges.

**References**: ADRs §81–§90, Settlement rules doc, SYSTEM-DESIGN.md.
