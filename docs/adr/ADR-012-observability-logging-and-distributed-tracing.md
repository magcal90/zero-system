# ADR-012: Observability, Logging, and Distributed Tracing

## Status

✅ **Accepted**

## Context

Zero Project is a distributed, event-driven platform with mixed **gRPC (sync)** and **Kafka (async)** paths across Wallet, Wagering, Pool, Settlement, Event, Event Info, Notification, and Orchestrator services.
We need a **uniform observability model** for:

* **Regulatory auditability** (who did what, when, and why),
* **Production triage** (trace a ticket/bet across services),
* **Capacity planning** (rates, latencies, error budgets),
* **Proactive alerting** (SLOs on critical paths: PlaceBet, SettleRace, CreditPayout).

## Decision

Adopt a platform-wide observability standard comprising **OpenTelemetry (OTel)** tracing/metrics, **structured JSON logs**, and a curated **metrics/alerting** set.

### Core Principles

1. **Trace Everything**: Generate an OTel trace for *every inbound request* (gateway edge) and *every Kafka message* (producer/consumer spans).
2. **Single Correlation Model**: Use `correlationId` (ADR-008) and W3C `traceparent` across HTTP, gRPC, and Kafka.
3. **Structured Logs Only**: JSON logs with stable keys; no free-form logging in production.
4. **PII-Minimal**: Never log secrets or PII; use redaction on known fields.
5. **Golden Signals**: Standardize SLO-worthy metrics and alerting thresholds.
6. **Actionable Dashboards**: Per service + end-to-end flows; drill-down via correlation/trace ids.

---

## Tracing

* **Propagation**

    * HTTP/REST: W3C `traceparent`, `tracestate` headers at API Gateway (ADR-011).
    * gRPC: OTel metadata interceptors inject/extract W3C context.
    * Kafka: Add trace context into message headers (`traceparent`, `correlationId`, `ticketId`, `betId`).
* **Span Semantics**

    * Name spans by *operation*: `PlaceBet`, `WalletDebit`, `PoolAcceptBet`, `ComputeDividends`, `CreditPayout`.
    * Tag with domain attrs: `channel`, `ticketId`, `betId`, `raceId`, `poolId`.
    * Error tagging: `error=true`, `exception.type/message`.
* **Sampling**

    * Default **parent-based, 10%** head sampling in prod.
    * **Always-on** sampling for `PlaceBet` failures and settlement jobs.
    * **Dynamic sampling** via OTel Collector for incident focus (e.g., raise to 50% for a service).

---

## Logging (Structured JSON)

* **Format**: one JSON object per line (ECS-like fields).
* **Mandatory fields**: `timestamp`, `level`, `service`, `env`, `correlationId`, `traceId`, `spanId`, `message`, `event`, `ticketId?`, `betId?`, `raceId?`, `poolId?`.
* **PII/Security**

    * Never log full tokens, credentials, card/bank details, or personal identifiers.
    * Apply redaction for known keys; hash irreversible IDs if needed for joins.
* **Levels**

    * `INFO` for lifecycle state changes; `DEBUG` gated by feature flag; `WARN/ERROR` with actionable context only.
* **Retention**

    * App logs: 14–30 days hot; 180 days warm archive (compress + object store) for auditability.

---

## Metrics & Alerts

* **Golden Signals** (per service & edge):

    * **Traffic**: RPS (HTTP/gRPC), msgs/sec (Kafka), queue lag.
    * **Errors**: `5xx` rate, gRPC status != `OK`, DLQ rate.
    * **Latency**: p50/p95/p99 end-to-end and per-hop.
    * **Saturation**: CPU, memory, JVM heap/GC, DB connections, Kafka consumer lag.
* **Domain KPIs**

    * PlaceBet: acceptance rate, failed debits, compensation rate.
    * Settlement: pools settled per minute, dividend publish latency.
    * Wallet: credit/debit throughput, idempotency dedupe hit-rate.
* **SLOs** (initial targets)

    * PlaceBet end-to-end **p95 < 250ms** (retail), **< 400ms** (online).
    * Settlement publish-to-credit **p95 < 2s** after official result publication event (for example `RaceResultPublished` when active/cataloged).
    * Gateway 5xx rate **< 0.1%** rolling 5 min.
* **Alerting**

    * Multi-window, multi-burn-rate SLO alerts (e.g., 2%/1h and 5%/5m).
    * Kafka consumer lag > threshold (per topic/partition) + increasing trend.
    * Outbox-to-Kafka relay lag > 5m (ADR-001).
    * DLQ rate > 0 for > 5m on critical topics.

---

## Kafka Observability

* **Headers**: `traceparent`, `correlationId`, `idempotencyKey?`, `entityId`.
* **Consumer Metrics**: commit latency, processing time, deserialization errors, redelivery count.
* **DLQ Policy**: standardized topic suffix `.dlq` (ADR-010); expose DLQ dashboards + replay tools.

---

## Storage & Tooling

* **Traces**: OTel SDKs → OTel Collector → backend (e.g., Tempo/Jaeger).
* **Metrics**: Prometheus metrics from JVMs + JMX; dashboards in Grafana.
* **Logs**: Ship JSON logs via collector/Fluent Bit → Elasticsearch/OpenSearch (or Loki) with index lifecycle policies.

---

## Governance & DevEx

* **SDK & Starters**: Provide `zero-observability-starter` for Spring Boot (auto OTel, log MDC, correlation, Kafka interceptors).
* **Contract Tests**: Ensure headers propagation (HTTP/gRPC/Kafka) and log fields presence.
* **Dashboards as Code**: Grafana dashboards versioned in Git; CI validates via JSON lint.

---

## Consequences

**Benefits**

* ✅ Fast triage with end-to-end traces and consistent correlation across async/sync paths.
* ✅ Regulator-ready audits via structured logs and retained traces.
* ✅ Proactive reliability via SLOs and golden-signal alerts.

**Trade-offs**

* ⚠️ Overhead from tracing/logging; mitigated with sampling and log rate limits.
* ⚠️ Operational complexity of OTel Collector and storage backends.

---

## Implementation Notes

* Enable OTel Java agent on all services; add Kafka producer/consumer instrumentation.
* Standardize logback encoders for JSON; include MDC fields for correlation.
* Gateway (ADR-011) injects `traceparent` if missing; rejects requests missing auth or exceeds rate limits with standardized error body.

---

## Alternatives Considered

* **Minimal logs-only approach**: insufficient for async tracing and root cause.
* **Vendor-proprietary APM**: faster start, potential lock-in and higher cost.

---

## Related ADRs

* ADR-000: Microservices with Event-Driven Architecture
* ADR-001: Events and Outbox Strategy
* ADR-007: gRPC Service Contracts for Internal Calls
* ADR-008: Correlation & Tracking Identifiers
* ADR-010: Message Delivery Guarantees
* ADR-011: API Gateway and Unified Front-End Access
* ADR-013: Security and Access Control Model *(proposed)*
* ADR-014: Resilience and Error Handling Strategy *(proposed)*
