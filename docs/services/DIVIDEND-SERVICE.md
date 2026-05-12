# DIVIDEND-SERVICE.md

> Zero Project · **Resulting (Pool-Level Dividend Calculation)** · Clean/Hexagonal · DDD · Kafka · CQRS

## 1) Purpose & Scope
The **Dividend Service** (aka **Resulting Service**) computes official
**dividends per pool** from finalized pool totals and official race results,
then publishes dividend declarations for downstream **Settlement** and
**Event Info**.

This document describes the standalone service that exists in the current
repository topology. The active modularization plan recommends moving this
responsibility into `settlement-service` as `resulting-module`; use
`docs/plans/service-modularization-and-event-strategy-plan.md` for the target
architecture direction.

## 2) Architecture
- **Hexagonal**: domain (DividendCalculator, RuleSet, NetPool, CarryOver), application (DeclareDividends, CorrectDividends), adapters (Kafka, persistence).
- **DDD Aggregates**: `Dividend` (pool-level), `DividendBasis` (pointers/hashes to inputs), `RuleSet` (versioned calculator).
- **CQRS**: write via Kafka events; read via projections and internal REST.
- **Determinism**: each declaration stores rule version + parameterization to guarantee reproducibility.

## 3) Responsibilities
- Validate inputs and compute **dividend per unit** for each product in a pool.
- Handle **dead heats**, **non-runners**, **void pools**, **insufficient finishers**.
- Manage **carry-over**, **commission**, and **breakage** treatments by jurisdiction.
- Publish `DividendDeclared` and support corrections with supersession semantics.

## 4) Inputs
- Active upstream contracts are defined in `docs/contracts/events/event-catalog.yaml`.
- This service currently depends on pool/race lifecycle data and publishes canonical dividend events.

## 5) Outputs
- Active catalog output:
  - `dividend-declared` (`com.zero.events.dividend.v1.DividendDeclared`) on `zero.dividend.evt.v1`
- Additional outputs (for example corrections/failures) are design intents and must be added to `event-catalog.yaml` before becoming active contracts.

### RECT-002 correction mode
- `RECT-002 mode: COMPENSATING_DELTA_OPTION_B (bounded foundation)`
- `race-result-corrected` contract is active in event catalog.
- Runtime behavior in this slice is limited to corrected-event recognition and explicit gated/no-op handling for downstream compensation actions not yet implemented.

### `DividendDeclared` (payload excerpt)
```json
{
  "poolId":"pool-789",
  "raceId":"race-456",
  "declaredAt":"2025-10-31T10:02:00Z",
  "dividends": {
    "16": { "currencyCode":"SGD", "units":123, "nanos":0 }
  },
  "ruleVersion":"win-1.0.0",
  "roundingMode":"WHOLE_DOLLAR_DOWN"
}
```

## 6) Rule Engine
- **RuleSet** encapsulates calculator formulae per product & jurisdiction, versioned (`win-1.0.0`, `trio-2.1.0`).
- Each run records: rule id, parameters (commission %, takeout rounding, min payout), and **input hashes**.
- Rounding policy is defined in `docs/contracts/dividends/ROUNDING-POLICY.md`: dividend-per-unit is rounded down to the nearest whole dollar.
- `Breakage` is tracked as the pool-level remainder between the net pool and the declared payout total after dividend rounding. It is distinct from commission/deductions.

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
  rounding: WHOLE_DOLLAR_DOWN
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
- Contract: JSON Kafka contract `dividend-declared` in `docs/contracts/events/event-catalog.yaml`.
- Integration: result+pool inputs → declared event; correction flow.
- Performance: mass pools on big race days (partition by `poolId`).

## 13) Failure & Compensation
- If inputs inconsistent (e.g., result void, pool abandoned) → fail processing and escalate via operator runbook; publish only cataloged contracts.
- Re-run safe due to idempotent basis hashing.

## 14) Open Questions
- Multi-currency meets; cross-pool reductions for abandoned races.
- Real-time interim estimates (optional; separate topic).

**References**: ADR §72, §80, §85; POOL-SERVICE.md; SETTLEMENT-SERVICE.md.
