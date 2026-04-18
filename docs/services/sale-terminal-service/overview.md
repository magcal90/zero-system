# sale-terminal-service Overview

## Responsibilities
- Reserved for future terminal-channel capabilities in Zero System.
- Currently deferred from active runtime and architecture-enforcement scope until implementation starts.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- Current sale-terminal entry points are provided indirectly through the wagering HTTP contract in [wagering-service.openapi.yaml](../../specs/openapi/wagering-service.openapi.yaml).
- There is no dedicated `sale-terminal-service` OpenAPI file under `docs/specs/openapi/` and no service-specific messaging contract under `docs/contracts/events/`.
- The module currently exists as a placeholder shell in the build and is intentionally deferred.
- Until activation, terminal-facing behavior is delegated to the canonical wagering contract.

## Events Produced
- No sale-terminal-specific producer contract is published. See [event-catalog.yaml](../../contracts/events/event-catalog.yaml) for the active canonical event set.

## Events Consumed
- No sale-terminal-specific consumer contract is published. See [event-catalog.yaml](../../contracts/events/event-catalog.yaml) for the active canonical event set.

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).
- Activation trigger: add layered implementation (API plus at least one adapter concern), then onboard to active architecture/verification scope.
