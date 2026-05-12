# dividend-service Overview

## Responsibilities
- Describe the currently deployed dividend-service capability within Zero System.
- Maintain compatibility with canonical contracts and schemas.
- Target architecture note: the modularization plan moves resulting/dividend
  responsibility into `settlement-service` as `resulting-module`; this overview
  remains useful while the standalone service still exists in the current
  repository topology.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [DIVIDEND-SERVICE.md](../DIVIDEND-SERVICE.md)
- Read endpoint: `GET /api/v1/dividends/races/{raceId}`

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Data Ownership
- Current topology owns dividend declaration data while the standalone service
  remains deployed.
- Target architecture moves this responsibility into Settlement's
  `resulting-module`.

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
