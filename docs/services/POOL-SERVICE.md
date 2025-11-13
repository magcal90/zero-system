
# POOL-SERVICE.md

> Zero Project · Tote Engine · Clean/Hexagonal · DDD · Kafka · CQRS

## 1) Purpose & Scope
The **Pool Service** is the tote engine that **registers bets** into pools, maintains **pool totals**, applies **commissions & carry-overs**, computes **estimated dividends**, and publishes **PoolTotalsUpdated** snapshots. It is **not** responsible for per-bet settlement—that is the Settlement Service.

## 2) Architecture
- **Hexagonal**: domain core (Pool, PoolTotals, PoolRules), application (RegisterBet, ClosePool), adapters (Kafka consumers/producers, persistence).  
- **DDD Aggregates**: `Pool`, `PoolTotals`, [`Meeting`/`Race` projections read-only].  
- **CQRS**: write via Kafka commands; read projections served by Event Info and internal ops endpoints.  
- **Partitioning**: Kafka keyed by `poolId` to serialize pool updates.

## 3) Responsibilities
- Accept or reject bet registration requests from Wagering (race/pool lifecycle, limit checks).  
- Aggregate **stakes by product/selection** (fast Settlement lookup).  
- Publish real-time **PoolTotalsUpdated** and **FavoriteUpdated**.  
- Handle **pool lifecycle** (OPEN → CLOSED → ABANDONED).  
- Persist immutable **bet entries** (lightweight) or summary-only per design (choose via config).

## 4) Topics & Contracts

### Consumed Commands
- `pool.register.requested.v1`  
- `pool.open.requested.v1`, `pool.close.requested.v1`, `pool.abandon.requested.v1` (usually from Event Service/operator)

**PoolRegisterRequested v1 (payload excerpt)**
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

### Produced Events
- `pool.register.accepted.v1` / `pool.register.rejected.v1` (with reason)  
- `pool.totals.updated.v1` (stake totals, est. dividends)  
- `pool.lifecycle.changed.v1` (OPEN/CLOSED/ABANDONED)  
- `pool.favorite.updated.v1` (optional; top selection)

## 5) Acceptance Rules
- Pool **OPEN** and race **OPEN** (read from Event projection).  
- **Cutoff guard**: reject if `now >= operatorCloseTime` or if `RaceClosed/RaceJumped` observed.  
- **Max combinations/total stake** per product and jurisdiction.  
- **Scratched runners**: configurable policy (reject or auto-adjust).  
- **Idempotency** on `betId` within `poolId`.

## 6) Aggregation Model
Two recommended concurrency models (design note §89):
1) **ConcurrentHashMap + LongAdder** (default) — fast in-memory counters per `PoolKey`.  
2) **Queue + Worker** (partition by `poolId`) — serialized updates for very high TPS.

**Aggregation Keys**
- WIN/PLACE: **single BIGINT mask** → direct bucket index.  
- Exotics: hash of normalized masks array per combination class.  
- Store totals in **minor units** (Money long).

## 7) Persistence
- `pool` (poolId, raceId, product, status, commissionRate, carryOver, createdAt, updatedAt)  
- `pool_totals` (poolId, selectionKey, totalStake, lastUpdatedAt)  
- `pool_snapshot` (poolId, json, version, createdAt) for audit/time-travel  
- `pool_odds_projection` (poolId, raceId, gross/net, currency, dividends_json, expiresAt) feeds reconciliation/read APIs
- Optional `pool_bet_entry` (poolId, betId, accountId, totalStake, receivedAt) if detailed audit needed  
- **Outbox** table

Flyway migrations under `pool-service/pool-persistence`.

## 8) Commissions & Carry-Over
- Commission: apply **Percent** to **Gross Pool** → **Net Pool**.  
- Carry-over: add previous rollover before estimating dividends.  
- Configuration per jurisdiction/product with effective dates (versioned rules).

## 9) Estimated Dividends
- WIN/PLACE: derived from stake proportions per runner (and place rules).  
- Exotics: approximated based on stake distribution; may be expensive—use periodic batch compute or sampling.

`pool.totals.updated.v1` payload excerpt:
```json
{
  "poolId":"pool-789",
  "grossPool": 250000,
  "netPool": 232500,
  "updatedAt":"2025-10-31T09:12:58Z",
  "topSelections":[{"key":"0x0000000000000010","stake":56000}, {"key":"0x8|0x10|0x20","stake":12000}]
}
```

## 10) Lifecycle & Cutover
- On `pool.close.requested.v1`: stop accepting new bets, publish final snapshot.  
- On `RaceResultPublished`: freeze totals for Settlement; any late messages routed to DLQ and investigated.  
- **Abandonment**: publish `pool.lifecycle.changed.v1` with reason; Settlement to refund bets.

## 11) Read APIs (internal)
- `GET /api/pools/{poolId}` → status, rules, current totals  
- `GET /api/races/{raceId}/pools` → list + status  
- `GET /api/pools/reconciliation/races/{raceId}` → persisted gross/net totals + estimated dividends for downstream reconciliation (stale flag when cache expired)  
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
- Contract: `pool.register.*` and `pool.totals.updated.*` schema compatibility.  
- Integration: high-TPS aggregation, cutover at close, DLQ on late messages.  
- Performance: run the JMH harness in `pool-service/pool-load` to benchmark CHM vs QUEUE (e.g., `java -jar pool-load/target/pool-load-*-benchmarks.jar`).

## 16) Open Questions
- Exact estimated dividend models for exotics (performance vs accuracy tradeoffs).  
- Persistence of per-bet entries vs summaries only—operator compliance requirements vary.
- Commingling adapters (future): inbound/outbound bridges.

**References**: ADRs §81–§90, Settlement rules doc, SYSTEM-DESIGN.md.
