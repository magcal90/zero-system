
# DIVIDEND-SERVICE.md

> Zero Project · **Resulting (Pool-Level Dividend Calculation)** · Clean/Hexagonal · DDD · Kafka · CQRS

## 1) Purpose & Scope
The **Dividend Service** (aka **Resulting Service**) computes official **dividends per pool** from finalized pool totals and official race results, then publishes dividend declarations for downstream **Settlement** and **Event Info**.  
This spec captures the **standalone** split from Settlement (per ADR §85 future state).

## 2) Architecture
- **Hexagonal**: domain (DividendCalculator, RuleSet, NetPool, CarryOver), application (DeclareDividends, CorrectDividends), adapters (Kafka, persistence).  
- **DDD Aggregates**: `Dividend` (pool-level), `DividendBasis` (pointers/hashes to inputs), `RuleSet` (versioned calculator).  
- **CQRS**: write via Kafka events; read via projections and internal REST.  
- **Determinism**: each declaration stores rule version + parameterization to guarantee reproducibility.

## 3) Responsibilities
- Validate inputs and compute **dividend per unit** for each product in a pool.  
- Handle **dead heats**, **non-runners**, **void pools**, **insufficient finishers**.  
- Manage **carry-over** and **commission** treatments by jurisdiction.  
- Publish `dividend.declared.*` and support **corrections** with supersession semantics.

## 4) Inputs
- `race.result.published.v1` (official results, status flags).  
- `pool.totals.finalized.v1` (immutable snapshot from Pool Service at close).  
- `pool.config.changed.v1` (commission/carry-over rules updates).

## 5) Outputs
- `dividend.declared.v1` (per pool, per product).  
- `dividend.corrected.v1` (supersedes previous declaration).  
- `dividend.failed.v1` (rare; operator action required).

### `dividend.declared.v1` (payload excerpt)
```json
{
  "poolId":"pool-789",
  "raceId":"race-456",
  "product":"WIN|PLACE|TRIO|...",
  "ruleVersion":"win-1.0.0",
  "inputs":{
    "netPool":232500,
    "carryOver":10000,
    "result":{"winningMasks":["0x10"]},
    "basisId":"basis-7f3a..."
  },
  "dividendPerUnit":1234,
  "currency":"SGD",
  "declaredAt":"2025-10-31T10:02:00Z"
}
```

## 6) Rule Engine
- **RuleSet** encapsulates calculator formulae per product & jurisdiction, versioned (`win-1.0.0`, `trio-2.1.0`).  
- Each run records: rule id, parameters (commission %, takeout rounding, min payout), and **input hashes**.  
- Rounding per ADR §72: **truncate to nearest dollar** for published dividends.

## 7) Persistence
- `dividend` (id, poolId, product, ruleVersion, dividendPerUnit, currency, declaredAt, basisId, supersedesId, status)  
- `dividend_basis` (id, poolId, netPool, carryOver, resultJson, poolTotalsHash, configHash, createdAt)  
- **Outbox** for published events

## 8) Read APIs (internal)
- `GET /api/dividends/{poolId}` → current and history  
- `GET /api/dividends/{poolId}/{product}` → latest for product  
- `GET /api/dividends/{dividendId}/basis` → reproducibility audit

## 9) Configuration
```yaml
dividend:
  rounding: TRUNCATE
  calculators:
    defaultRuleSet: v1
  outbox:
    maxAttempts: 10
```

## 10) Security
- mTLS, Kafka ACLs; operator role for corrections.  
- Immutable audit of prior declarations; corrections **supersede**, never delete.

## 11) Observability
- Metrics: time-to-dividend (result→declare), per-product compute time, correction rate.  
- Tracing: correlate with Pool close and Race result.  
- Logs: include ruleVersion, basisId, poolId.

## 12) Testing Strategy
- Unit: calculators per product, dead-heat scenarios, rounding.  
- Contract: schema for `dividend.declared.v1`.  
- Integration: result+pool inputs → declared event; correction flow.  
- Performance: mass pools on big race days (partition by `poolId`).

## 13) Failure & Compensation
- If inputs inconsistent (e.g., result void, pool abandoned) → publish `dividend.failed.v1` and await operator intervention.  
- Re-run safe due to idempotent basis hashing.

## 14) Open Questions
- Multi-currency meets; cross-pool reductions for abandoned races.  
- Real-time interim estimates (optional; separate topic).

**References**: ADR §72, §80, §85; POOL-SERVICE.md; SETTLEMENT-SERVICE.md.
