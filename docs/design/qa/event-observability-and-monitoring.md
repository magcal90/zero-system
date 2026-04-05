# Zero Project – Event Observability & Monitoring


## 1. Goals
Provide **real-time visibility** into event flow health, consumer lag, processing latency, and end-to-end payout times.


## 2. Metrics (Producers & Consumers)
- **Broker metrics**: partition under-replicated, ISR changes, request rates.
- **Consumer metrics**: `records-consumed-rate`, `records-lag-max`, `fetch-latency-avg`.
- **Producer metrics**: `record-send-rate`, `request-latency-avg`, error rate.
- **Application metrics** (Micrometer):
- `settlement.job.duration{outcome}` – batch runtime by success/failure class.
- `wallet.credit.latency{outcome,reason}` – time from `bet.settled` to credit path by bounded reason.
- `projection.lag{service,stream}` – read-model lag by bounded service/stream dimensions.


## 3. Tracing (OpenTelemetry)
- Add headers: `traceId`, `spanId`, `correlationId`, `causationId`.
- Propagate across HTTP/gRPC and Kafka via interceptors.
- Visualize in Jaeger/Tempo/Grafana for spans: PlaceBet → Register → Settle → Credit.


## 4. Dashboards
- **Kafka**: topic throughput, consumer group lag by topic (`bet.*`, `race.*`).
- **Settlement**: races waiting settlement, avg time-to-settle, failure retries.
- **Wallet**: credit success rate, idempotency rejects.
- **Event Info**: time from `race.result` to UI update.


## 5. Alerts
- `records-lag-max > X` for `bet.registered` (projection falling behind).
- No `bet.settled` for >Y mins after `race.result` (stuck settlement).
- Wallet DLQ volume spike (`wallet.credit.dlq`).


## 6. Logging Standards
- JSON logs with `raceId`, `betId`, `walletId`, `correlationId`.
- One log line per race settlement summary: totals, winners, payout sum.


## 7. Health & Readiness
- `/actuator/health` includes broker connectivity, topic existence, consumer assignments.
- Readiness waits for projection catch-up before enabling settlement job triggers.


## 8. Tooling
- **Kafdrop/Redpanda Console/Lens** for topic inspection.
- **Grafana** for dashboards (Micrometer → Prometheus).
- **Alertmanager** for alert routing.


## 9. SLOs (suggested)
- Settlement start within **≤ 60s** of `race.result`.
- `bet.settled → wallet.credit.completed` P95 **≤ 5s**.
- Consumer lag P99 **≤ 1,000 messages** during peak.


## 10. Runbooks
- Projection lag: scale Settlement consumers, check partitions, backpressure.
- DLQ spike: sample payloads, validate schema versions, roll back/forward producer.
- Slow credits: inspect Wallet idempotency locks, DB contention.


## 11. Query Pack (LOG-006)
- PromQL snippets: `ops/observability/promql/log-006-mvp2-observability.promql`
- LogQL snippets: `ops/observability/logql/log-006-mvp2-observability.logql`
- Snapshot export: `./scripts/run_demo_observability_stack.sh --int001 --out-dir /tmp/mvp-observability`


## 12. Alert Pack (LOG-007)
- Alert rules: `ops/observability/alerts/log-007-mvp2-alert-rules.yaml`
- Baseline alerts:
  - Kafka processing failure ratio
  - Kafka processing p95 latency
  - Orchestrator workflow command failure ratio
  - Wallet debit/refund failure rate


## 13. Metrics Smoke Evidence (LOG-009)
- Runtime smoke script: `./scripts/check_observability_metrics_smoke.sh`
- Optional thresholds:
  - `MIN_SCRAPED_ENDPOINTS` (default: `5`)
  - `MIN_PATTERN_MATCHES` (default: `1`)
- Snapshot integration output:
  - `/tmp/mvp-observability-*/metrics-smoke.log`
  - `/tmp/mvp-observability-*/metrics-smoke.json`
- Required metric families:
  - `zero_kafka_record_processed_count_total`
  - `zero_kafka_record_processed_latency_seconds_*`
  - `orchestrator_workflow_command_count_total`
  - `wallet_debit_count_total`
  - `wallet_refund_count_total`


## 14. Readiness Summary Triage (LOG-023 to LOG-029)
- Strict/warn gate command:
  - `./scripts/run_mvp2_readiness_gate.sh --strict`
  - `./scripts/run_mvp2_readiness_gate.sh --warn-only`
- Summary artifacts:
  - `/tmp/mvp2-readiness-summary.json`
  - `/tmp/mvp2-readiness-phases-<runId>.tsv`
  - `/tmp/mvp2-readiness-artifacts-<runId>.tsv`
- Quick operator view:
  - `./scripts/print_mvp2_readiness_summary.sh /tmp/mvp2-readiness-summary.json`
- Schema validation:
  - `./scripts/check_mvp2_readiness_summary_schema.sh /tmp/mvp2-readiness-summary.json`
  - `./scripts/check_mvp2_readiness_artifact_consistency.sh /tmp/mvp2-readiness-summary.json`
- Triage flow:
  - Check `failedPhase` in summary output.
  - Read the artifact paths listed for that phase first.
  - If artifacts are missing (`exists=false`), rerun the failed phase/gate and ensure runtime preconditions (Docker, Kafka, Postgres, Connect) are healthy.
  - For PASS runs, ensure `Evidence Bundle` phase points to `/tmp/mvp2-evidence-latest.json`.

## 15. Metrics Label Cardinality Guard (OSQ-001)
- Guard command:
  - `./scripts/check_metrics_label_cardinality.sh`
- Policy:
  - Do not use high-cardinality identifiers as metric tag keys (`betId`, `ticketId`, `requestId`, `correlationId`, `workflowId`, etc.).
  - Keep metric tags bounded (`outcome`, `reason`, `service`, `topic`, `eventType`).

## 16. Structured Logging Contract Guard (OSQ-002)
- Guard command:
  - `./scripts/check_structured_logging_contract.sh`
- Policy:
  - Keep required JSON log fields stable for triage (`service`, `env`, `correlationId`, `requestId`, `eventType`, `topic`, `workflowId`).
  - Preserve web/kafka MDC enrichment hooks used by readiness/runtime diagnostics.

## 17. Runtime Signal SLO Baseline Lock (OSQ-006)
- Guard command:
  - `./scripts/check_runtime_signal_slo_baseline.sh`
- Locked strict baseline maximums:
  - Event-info freshness: `warn<=180s`, `strict<=240s`
  - Outbox backlog: `warnCount<=500`, `failCount<=2000`
  - Outbox age: `warnAge<=30m`, `failAge<=120m`
  - Consumer lag: `warn<=100`, `fail<=1000`
