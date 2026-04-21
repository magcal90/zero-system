# Alert and SLO Ownership Map

## Purpose
Map runtime alerts/SLO checks to owning modules and first-response runbooks.

| Signal | Primary Owner Module | Verification Script | First Runbook |
|---|---|---|---|
| Event-info projection freshness | `event-info-service/event-info-api` | `./scripts/check_event_info_projection_slo.sh --strict` | `docs/design/qa/event-observability-and-monitoring.md` |
| Outbox backlog health | `common/common-persistence-adapter` + service adapters | `./scripts/check_outbox_backlog.sh --strict --scope all` | `docs/devops/CI-CHECKS-RUNBOOK.md` |
| Consumer lag SLO | service messaging adapters | `./scripts/check_consumer_lag_slo.sh --strict --scope all` | `docs/devops/CI-CHECKS-RUNBOOK.md` |
| OpenAPI consumer smoke | `*-api` modules | `./scripts/run_openapi_consumer_smoke_pack.sh --strict` | `docs/specs/openapi/README.md` |
| Race portal runtime smoke | `orchestrator-service/orchestrator-api` | `./scripts/check_race_portal_runtime_smoke.sh --strict` | `docs/devops/STATUS-PORTAL-CONTRACT.md` |
| Runtime readiness gate aggregate | cross-service (`*-boot`, adapters) | `./scripts/run_mvp2_readiness_gate.sh --strict` | `docs/devops/CI-CHECKS-RUNBOOK.md` |

## Escalation Rule
If a signal fails in strict mode, raise incident ownership to the module owner and attach the relevant `/tmp/*` artifact paths from readiness output.
