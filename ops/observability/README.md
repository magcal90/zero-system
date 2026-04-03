# Observability Query Pack

This folder stores dashboard/query assets for local MVP operations.

## Contents

- `promql/log-006-mvp2-observability.promql`
- `logql/log-006-mvp2-observability.logql`

## Usage

1. Import or copy the query snippets into Grafana Explore.
2. Use Prometheus for `promql/*` and Loki for `logql/*`.
3. Filter by `service`, `eventType`, and `correlationId` to pivot from metrics to logs.

## Scope

The LOG-006 pack is aligned to:

- Kafka processing metrics from `zero-kafka-starter`
- workflow/wallet business metrics already emitted by services
- structured JSON log fields from `zero-observability-starter`
