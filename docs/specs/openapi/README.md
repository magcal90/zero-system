# OpenAPI Specs

## Purpose
This folder stores OpenAPI contracts for HTTP APIs exposed by Zero System services.

## Current Files
- `zero-system.openapi.yaml` - consolidated v1 API surface generated from per-service specs.
- `wagering-service.openapi.yaml`
- `wallet-service.openapi.yaml`
- `pool-service.openapi.yaml`
- `event-service.openapi.yaml`
- `event-info-service.openapi.yaml`
- `dividend-service.openapi.yaml`
- `notification-service.openapi.yaml`
- `orchestrator-service.openapi.yaml`
- `settlement-service.openapi.yaml`
- `online-sale-service.openapi.yaml`

## Maintenance Rules
- Update specs in the same change as controller contract changes.
- Keep paths/versioning aligned with `/api/v1/...` conventions.
- Use stable component schemas for shared error and identifier objects.
- Prefer additive changes; introduce new fields as optional where possible.

## Verification
- Validate using any OpenAPI validator in CI or local tooling.
- Cross-check endpoints via:
  - `rg -n "@RequestMapping|@GetMapping|@PostMapping|@PatchMapping" -S --glob '*Controller.java' .`

## Notes
- Per-service specs are the primary editing surface.
- `zero-system.openapi.yaml` is generated; do not edit it manually.
- If two service specs define the same `path + method`, the generator keeps the first one in file sort order and emits a warning.

## Generate Consolidated Spec
- `make openapi`
- or `python3 scripts/generate_openapi.py`
