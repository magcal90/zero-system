# settlement-service Overview

## Responsibilities
- Own post-result financial processing: dividend application, settlement,
  refunds where applicable, and wallet credit request emission.
- Target architecture also places resulting/dividend calculation inside this
  service as `resulting-module`.
- Maintain compatibility with canonical contracts and schemas.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [SETTLEMENT-SERVICE.md](../SETTLEMENT-SERVICE.md)
- Official dividend read endpoint: `GET /api/v1/dividends/races/{raceId}`.

## Data Ownership
- Owns settlement batches, payout application state, and settlement evidence.
- Does not mutate Pool aggregation truth directly.

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).
- Settlement facts and wallet credit requests are part of the finance-truth path.

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
- Read [service modularization and event strategy plan](../../plans/service-modularization-and-event-strategy-plan.md) before changing the resulting/settlement split.
- Settlement now contains the first compatibility-safe resulting foundation:
  `ResultingDeclarationService` can publish `DividendDeclared` through
  Settlement when `zero.settlement.resulting.publisher-enabled=true`; the
  Compose runtime default is now true after isolated cutover proof completed.
  Standalone Dividend remains available only through the explicit
  `legacy-dividend` Compose profile for passive regression proof.
- Settlement now also stores resulting inputs (`PoolSnapshot` and
  `RaceResultPublished`) under its own persistence boundary and coordinates
  declaration once both inputs are present. Publishing is still gated by
  `zero.settlement.resulting.publisher-enabled`.
- The official-dividend read endpoint now exists under Settlement with the
  previous response contract so Race Portal can move off standalone Dividend.
- Settlement persists declared dividends in its own
  `settlement_declared_dividend` table so official-dividend reads survive
  service restart.
- Settlement owns the resulting/dividend calculation package under
  `com.zero.settlement.domain.core.resulting`; it no longer depends on
  `dividend-domain-core` for resulting.
