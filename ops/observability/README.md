# Observability Query Pack

This folder stores dashboard/query assets for local MVP operations.

## LGTM Quick Start (Boot 4 + OTel)

1. Start stack with LGTM overlay:
   - `./scripts/run_lgtm_stack.sh up`
2. Open Grafana:
   - `http://localhost:3000` (`admin` / `admin`)
3. Generate traffic (example):
   - `./scripts/run_online_sale_trace_smoke.sh`
4. Explore in Grafana:
   - `Traces` via Tempo datasource
   - `Metrics` via Prometheus/Mimir datasource
   - `Logs` via Loki datasource

Services export OTLP telemetry to `http://lgtm:4318` when `docker-compose.lgtm.yml` is used.
The starter config exports:
- traces: `management.opentelemetry.tracing.export.otlp.endpoint`
- metrics: `management.otlp.metrics.export.url`
- logs: `management.opentelemetry.logging.export.otlp.endpoint`

### Log-to-Trace Pivot

Structured logs include `traceId` and `spanId`, and OTLP logging appender exports log records with span context.
In Grafana Explore:
1. Query logs in Loki.
2. Copy `traceId` from a log line.
3. Open Tempo and search by trace ID to jump to the full distributed trace.

## Contents

- `promql/log-006-mvp2-observability.promql`
- `logql/log-006-mvp2-observability.logql`
- `alerts/log-007-mvp2-alert-rules.yaml`
- `grafana/log-008-mvp2-ops-portal-dashboard.json`

## Usage

1. Import or copy the query snippets into Grafana Explore.
2. Use Prometheus for `promql/*` and Loki for `logql/*`.
3. Filter by `service`, `eventType`, and `correlationId` to pivot from metrics to logs.
4. Load `alerts/*` into Prometheus/Alertmanager rule provisioning.
5. Import `grafana/log-008-mvp2-ops-portal-dashboard.json` into Grafana Dashboards.
5. Validate pack consistency in CI/local:
   - `./scripts/check_observability_query_pack_consistency.sh`
   - `python3 scripts/validate_observability_pack.py`

## Scope

The LOG-006 pack is aligned to:

- Kafka processing metrics from `zero-kafka-starter`
- workflow/wallet business metrics already emitted by services
- structured JSON log fields from `zero-observability-starter`
- baseline alert rules for kafka processing, orchestrator workflow failures, wallet failures, race portal source degradation, and race portal cache-bypass anomaly detection

## Ops Portal (OBS-PORTAL-001)

`LOG-008 MVP2 Ops Portal` provides a single dashboard landing page for:
- core target up signal
- kafka/orchestrator/wallet operational indicators
- race portal source degradation trend
- race portal cache entries and cache bypass ratio trends
- race portal compare-row p95 trend
- links panel to runbooks and query packs

The links panel is intentionally static to keep this slice low-risk and documentation-first.
