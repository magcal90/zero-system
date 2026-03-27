# Module Completeness Checklist (2026-03-27)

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
| orchestrator-service | 86 | Good | Active in compose and roll-bet runtime/recovery/chaos proofs; identity policy lock documented. |
| notification-service | 84 | Good | Active in compose with CDC outbox and runtime proof script coverage. |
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
| docs | 86 | Good | Broad coverage with refreshed task-status reconciliation and readiness docs; continue event-info completeness updates. |

## Key Gaps
1. Placeholder services (`sale-terminal-service`, `online-sale-service`) remain in reactor but are still scaffold-level.
2. Event-info projection completeness/query richness remains open (Task 096).
3. ID-compatibility guard and OpenAPI drift checks should remain enforced in strict readiness gates.

## Evidence References
- Root module inventory: `pom.xml` modules list.
- Runtime wiring: `docker-compose.yml` service definitions.
- CDC connector inventory: `infra/debezium/connectors/*.json` and `manifest.yaml`.
- OpenAPI contract presence: `docs/specs/openapi/*.openapi.yaml`.
- Contract coverage test: `tests/contract-tests/.../ServiceContractDocumentationCoverageTest.java`.

## Recommended Next Actions
1. Close Task 096 with projection coverage evidence and replay/idempotency validation.
2. Keep service design briefs under `docs/design/services/` synchronized with OpenAPI/event contract updates.
3. Decide whether `sale-terminal-service` and `online-sale-service` remain placeholders or are deferred/removed from active planning scope.
