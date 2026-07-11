# Zero LLM Wiki Index

| Page | Summary | Canonical Sources |
|---|---|---|
| [00-project-overview.md](00-project-overview.md) | Mission, current target, and what correctness means now | `docs/README.md`, `docs/plans/`, `docs/deployment/` |
| [01-domain-and-business-truth.md](01-domain-and-business-truth.md) | Betting-rule authority, payout truth, and MVP correctness envelope | `docs/rules/`, `docs/contracts/dividends/`, `docs/test-vectors/` |
| [02-architecture-and-bounded-contexts.md](02-architecture-and-bounded-contexts.md) | System shape, service boundaries, modularization direction | `docs/architecture/`, `docs/adr/`, modularization plan |
| [03-service-map.md](03-service-map.md) | Current and target service responsibilities | `docs/services/`, `docs/design/services/`, service modularization plan |
| [04-core-runtime-flows.md](04-core-runtime-flows.md) | Place bet, settlement, projections, and integration flow | `docs/usecases/`, `docs/deployment/`, `docs/contracts/events/` |
| [05-events-contracts-and-consistency.md](05-events-contracts-and-consistency.md) | Kafka, Outbox, Debezium, envelope, topic, and idempotency rules | `docs/contracts/events/`, ADR-001, ADR-010, ADR-018 |
| [06-data-model-and-persistence-truth.md](06-data-model-and-persistence-truth.md) | Ledgers, selection representation, persistence boundaries | `docs/architecture/DATA-MODELS.md`, `docs/rules/`, ADR-006 |
| [07-testing-certification-and-evidence.md](07-testing-certification-and-evidence.md) | What tests prove, what readiness gates mean, and evidence artifacts | `docs/tests/`, `docs/deployment/`, `docs/generated/` |
| [08-operations-observability-and-readiness.md](08-operations-observability-and-readiness.md) | Runtime operations, health, telemetry, and CI/ops guardrails | `docs/devops/`, `docs/deployment/`, ADR-012 |
| [09-current-plans-risks-and-open-decisions.md](09-current-plans-risks-and-open-decisions.md) | Active plans, major risks, and unresolved architecture questions | `docs/plans/`, `docs/reviews/` |
| [10-documentation-reorganization-recommendations.md](10-documentation-reorganization-recommendations.md) | Documentation cleanup path exposed by this wiki effort | `docs/GOVERNANCE.md`, `docs/README.md`, `docs/TOC.md` |
| [glossary.md](glossary.md) | Working terminology for domain, architecture, and proof | Cross-linked canonical docs |
| [domain/dividend-calculation.md](domain/dividend-calculation.md) | LOCAL_CALCULATED dividend rules and spreadsheet validation boundary | `docs/design/domain/rules/settlement-formulas.md`, `docs/contracts/dividends/ROUNDING-POLICY.md` |
| [domain/settlement.md](domain/settlement.md) | Local settlement totals, payout basis, and future spreadsheet boundary | `docs/design/domain/rules/settlement-formulas.md` |

## Navigation By Question

| Question | Start Here |
|---|---|
| What does the platform have to prove? | [00-project-overview.md](00-project-overview.md) |
| Which betting docs are authoritative? | [01-domain-and-business-truth.md](01-domain-and-business-truth.md) |
| How are local dividends calculated? | [domain/dividend-calculation.md](domain/dividend-calculation.md) |
| How are local settlement totals calculated? | [domain/settlement.md](domain/settlement.md) |
| What must stay separate architecturally? | [02-architecture-and-bounded-contexts.md](02-architecture-and-bounded-contexts.md) |
| Which service owns what? | [03-service-map.md](03-service-map.md) |
| How does place-bet or settlement work end to end? | [04-core-runtime-flows.md](04-core-runtime-flows.md) |
| What is the durable event rule? | [05-events-contracts-and-consistency.md](05-events-contracts-and-consistency.md) |
| Where does selection/persistence truth live? | [06-data-model-and-persistence-truth.md](06-data-model-and-persistence-truth.md) |
| Which checks prove correctness? | [07-testing-certification-and-evidence.md](07-testing-certification-and-evidence.md) |
| What is the runtime ops model? | [08-operations-observability-and-readiness.md](08-operations-observability-and-readiness.md) |
| What work is active or still unsettled? | [09-current-plans-risks-and-open-decisions.md](09-current-plans-risks-and-open-decisions.md) |
