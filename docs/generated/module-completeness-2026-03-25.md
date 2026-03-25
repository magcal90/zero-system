# Module Completeness Checklist (2026-03-25)

## Purpose
Assess implementation completeness of repository modules for MVP and MVP 2.0 hardening readiness.

## Scoring Method
Each module is gauged against these criteria:
1. Build/module structure present.
2. Runtime wiring (compose and/or active deployment profile).
3. Contract surface (OpenAPI for REST and/or event contract alignment).
4. Data/event integration (DB, Kafka, CDC outbox where emitter behavior exists).
5. Test and proof coverage.
6. Documentation alignment.

Score bands:
- 90-100: near-production complete for current scope.
- 75-89: functionally complete for MVP; hardening gaps remain.
- 50-74: partial implementation; not primary runtime path.
- 0-49: scaffold/placeholder.

## Service Scorecard

| Module | Completeness | Status | Notes |
|---|---:|---|---|
| wagering-service | 93 | Strong | Core MVP path; active runtime + OpenAPI + CDC outbox + strong tests/proofs. |
| pool-service | 91 | Strong | Core MVP path; active runtime + CDC outbox + tested in INT001/runtime proofs. |
| wallet-service | 92 | Strong | Core MVP path; idempotency hardening done; active CDC outbox. |
| settlement-service | 90 | Strong | Core MVP path; settlement + payout flow proven; active CDC outbox. |
| event-service | 88 | Good | Core race lifecycle service; active runtime and CDC outbox. |
| dividend-service | 84 | Good | Core dividend compute/emitter path active; no REST controller/OpenAPI needed currently. |
| orchestrator-service | 82 | Good | Active in compose and roll-bet proofs; documentation/manifest alignment drift remains. |
| notification-service | 80 | Good | Active in compose with CDC outbox file present; needs stronger runtime proof depth. |
| event-info-service | 70 | Partial | Has code and OpenAPI; not in primary compose runtime path. |
| sale-terminal-service | 15 | Scaffold | Placeholder module only (minimal POM/config). |
| online-sale-service | 15 | Scaffold | Placeholder module only (minimal POM/config). |

## Shared/Platform Modules

| Module | Completeness | Status | Notes |
|---|---:|---|---|
| common | 90 | Strong | Large shared domain/app foundation with test coverage. |
| infrastructure | 86 | Good | Kafka/outbox support and operational scripts present; further guardrails ongoing. |
| common-proto | 78 | Good | Limited role after JSON event standardization; still used for selected contracts. |
| tests | 85 | Good | Unit/integration/contract modules available and actively used in slices. |
| docs | 82 | Good | Broad coverage; some runtime-vs-doc drift still appears in specific manifests. |

## Key Gaps
1. Placeholder services (`sale-terminal-service`, `online-sale-service`) are in reactor but not meaningfully implemented.
2. `infra/debezium/connectors/manifest.yaml` marks orchestrator/notification as not active in local/INT001 while compose includes them.
3. OpenAPI coverage is present for REST controllers by current test policy, but full lint and implementation parity checks are still planned (Tasks 050-051).

## Evidence References
- Root module inventory: `pom.xml` modules list.
- Runtime wiring: `docker-compose.yml` service definitions.
- CDC connector inventory: `infra/debezium/connectors/*.json` and `manifest.yaml`.
- OpenAPI contract presence: `docs/specs/openapi/*.openapi.yaml`.
- Contract coverage test: `tests/contract-tests/.../ServiceContractDocumentationCoverageTest.java`.

## Recommended Next Actions
1. Execute Task 050 (`openapi-lint-gate`) and Task 051 (`openapi-impl-parity-check`).
2. Align connector manifest active flags with actual runtime profiles for orchestrator/notification.
3. Decide whether `sale-terminal-service` and `online-sale-service` remain placeholders or are deferred/removed from active planning scope.

