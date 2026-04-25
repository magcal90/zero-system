# LGTM Stack (Spring Boot 4 / OpenTelemetry)

This repo supports local LGTM observability through the main Docker Compose
stack. `docker-compose.lgtm.yml` remains as a compatibility overlay for older
workflows, but Grafana/LGTM is now visible in `docker-compose.yml`.

## Start

```bash
./scripts/run_lgtm_stack.sh up
```

This starts:
- application stack from `docker-compose.yml`
- LGTM backend (`grafana/otel-lgtm`)
- Grafana datasource and dashboard provisioning from
  `ops/observability/grafana/provisioning/`

The strict MVP2 readiness gate uses the same compose-defined Grafana/LGTM
service:

```bash
./scripts/run_mvp2_readiness_gate.sh --strict
```

Set `MVP2_READINESS_LGTM_OVERLAY=true` only when you intentionally want to also
apply `docker-compose.lgtm.yml`.

## Endpoints

- Grafana: `http://localhost:3000` (`admin` / `admin`)
- OTLP gRPC: `localhost:4317`
- OTLP HTTP: `localhost:4318`

## Spring Boot OTel export defaults

Provided by `zero-observability-starter`:

- `management.opentelemetry.tracing.export.otlp.endpoint=${ZERO_OTEL_EXPORTER_OTLP_ENDPOINT}/v1/traces`
- `management.opentelemetry.logging.export.otlp.endpoint=${ZERO_OTEL_EXPORTER_OTLP_ENDPOINT}/v1/logs`
- `management.otlp.metrics.export.url=${ZERO_OTEL_EXPORTER_OTLP_ENDPOINT}/v1/metrics`

When the LGTM overlay is active, services use:

- `ZERO_OTEL_EXPORTER_OTLP_ENDPOINT=http://lgtm:4318`

## Custom metrics/traces with `@Observed`

Examples added:
- `OnlineSaleApplicationService.placeOnlineBet`
- `OnlineSaleApplicationService.getOnlineBet`
- `OnlineSaleApplicationService.getOnlineBetByCorrelationId`
- `RacePortalService.snapshot`
- `RacePortalService.compareMeeting`

These methods emit observation-driven metrics and traces automatically.

## Stop

```bash
./scripts/run_lgtm_stack.sh down
```

## Strict OTLP Correlation Proof

To assert log-trace correlation for the latest online-sale smoke request:

```bash
./scripts/check_otlp_correlation_proof.sh --strict
cat /tmp/otlp-correlation-proof.json
```
