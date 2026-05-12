# Operations, Observability, And Readiness

## Observability Boundary

The current direction is:

- lightweight Actuator for health, readiness, and liveness
- OpenTelemetry plus LGTM for telemetry data plane

That distinction is tracked in:

- `docs/plans/ENGINEERING-DEBT-COMPLEXITY-6W-PLAN.md`
- `docs/adr/ADR-012-observability-logging-and-distributed-tracing.md`
- `docs/deployment/LGTM-STACK.md`

## Runtime Readiness

Readiness scripts and proofing docs are operationally important because the
project has already seen false confidence from passing checks that did not
exercise enough real flow.

Use:

- `docs/deployment/MVP2-READINESS-099.md`
- `docs/devops/CI-CHECKS-RUNBOOK.md`
- `docs/devops/GITHUB-ACTIONS-BLUEPRINT.md`
- `docs/generated/README.md`

## Operational Concerns To Watch

- stale projections
- stuck settlement or wallet coordination
- evidence files that pass schema checks but do not reflect real flow
- observability dashboards that exist without useful underlying telemetry
