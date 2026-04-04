# Zero Project – Event Observability & Monitoring


## 1. Goals
Provide **real-time visibility** into event flow health, consumer lag, processing latency, and end-to-end payout times.


## 2. Metrics (Producers & Consumers)
- **Broker metrics**: partition under-replicated, ISR changes, request rates.
- **Consumer metrics**: `records-consumed-rate`, `records-lag-max`, `fetch-latency-avg`.
- **Producer metrics**: `record-send-rate`, `request-latency-avg`, error rate.
- **Application metrics** (Micrometer):
- `settlement.job.duration{raceId}` – batch runtime per race.
- `wallet.credit.latency{betId}` – time from `bet.settled` to credit.
- `projection.lag{raceId}` – last consumed `bet.registered` vs race close.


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
- Snapshot integration output:
  - `/tmp/mvp-observability-*/metrics-smoke.log`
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
- Triage flow:
  - Check `failedPhase` in summary output.
  - Read the artifact paths listed for that phase first.
  - If artifacts are missing (`exists=false`), rerun the failed phase/gate and ensure runtime preconditions (Docker, Kafka, Postgres, Connect) are healthy.
