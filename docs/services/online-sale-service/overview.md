# online-sale-service Overview

## Responsibilities
- Own online-sale-service business capabilities within Zero System.
- Maintain compatibility with canonical contracts and schemas.
- This module remains in active verification scope as the next customer web channel implementation target.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- Dedicated service contract is defined in [online-sale-service.openapi.yaml](../../specs/openapi/online-sale-service.openapi.yaml).
- Primary endpoints:
  - `POST /api/v1/online-sales/bets`
  - `GET /api/v1/online-sales/bets/{saleId}`
  - `GET /api/v1/online-sales/traces/{correlationId}`
- Idempotency key may be supplied as body `requestId` or header `X-Request-Id`; duplicate request IDs return the existing sale receipt without emitting duplicate wagering command events.
- Trace path:
  - submit/get online sale by `requestId`
  - query wagering ticket by `requestId` or `correlationId`
  - query settlement by `correlationId` via `GET /api/v1/settlements/correlations/{correlationId}`
  - operational runbook: [ONLINE-SALE-TRACE-RUNBOOK.md](../../deployment/ONLINE-SALE-TRACE-RUNBOOK.md)

## Events Produced
- Produces `online-sale.bet-placement-requested.v1` to `zero.wagering.cmd.v1`.
- Contract is defined in [online-sale-bet-placement-requested.yaml](../../contracts/events/online-sale-bet-placement-requested.yaml).

## Events Consumed
- No online-sale-specific consumer contract is currently published.

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
