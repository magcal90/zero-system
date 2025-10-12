# Non-Functional Requirements (NFRs)

This document defines the **operational envelope** for the Zero Project betting system.  
These requirements guide architecture, infrastructure, and testing.

---

## 1. Performance

- **Bet placement throughput**: ≥ 10,000 bets per second sustained.
- **Bet placement latency**: ≤ 100ms P95 for API acknowledgement.
- **Settlement processing**: complete within 2 minutes after race results publication.
- **Odds updates**: published within 1s of pool changes.

---

## 2. Scalability

- All core services (Wagering, Wallet, Pool, Settlement, Event Info) must support **horizontal scaling** via Kubernetes.
- Kafka clusters must scale to **millions of events per minute**.
- Read models (CQRS projections) must scale independently of write models.

---

## 3. Availability & Reliability

- **SLA**: 99.99% uptime during betting hours.
- **RPO (Recovery Point Objective)**: ≤ 1 second (via Kafka replication and database HA).
- **RTO (Recovery Time Objective)**: ≤ 5 minutes (automated failover).
- **Geo-redundancy**: active-active deployment across two regions.

---

## 4. Security

- **Authentication**: OAuth2.1 with JWT tokens for APIs.
- **Authorization**: role-based (customer, operator, admin).
- **Data protection**:
    - All traffic encrypted (TLS 1.3).
    - Sensitive data at rest encrypted (AES-256).
- **Fraud detection**:
    - Monitor abnormal bet volumes per account.
    - Rule-based and ML-based anomaly detection pipelines.
- **Compliance**:
    - KYC/AML checks integrated at account level.
    - Full audit logging of bet placement, wallet transactions, and settlements.

---

## 5. Observability

- **Logging**:
    - Structured JSON logs.
    - Centralized via ELK/EFK stack.
- **Metrics**:
    - Prometheus + Grafana dashboards.
    - Key KPIs: bets/sec, wallet balance mismatches, Kafka lag, settlement latency.
- **Tracing**:
    - Distributed tracing with OpenTelemetry + Jaeger.
    - Trace context propagated across gRPC and Kafka.

---

## 6. Test & Quality

- **Load testing**: simulate peak race-day volumes.
- **Chaos testing**: validate resilience under node failures, Kafka partition loss.
- **Security testing**: penetration tests, OWASP API checks.
- **Regulatory audits**: replay settlement runs for compliance certification.

---

## 7. Deployment & Operations

- **Containerization**: All services deployed in Docker containers.
- **Orchestration**: Kubernetes with Helm charts.
- **Service mesh**: Istio for secure service-to-service communication.
- **Environments**:
    - Dev → SIT → UAT → Pre-Prod → Prod.
    - Each with isolated DB + Kafka clusters.
- **CI/CD**: GitHub Actions (build, test, deploy pipelines).

---

## 8. Compliance & Auditability

- Settlement runs must be reproducible from snapshots.
- All transactions are immutable and traceable.
- Regulators can request:
    - Event replay from Kafka.
    - Settlement re-run with identical results.

---

## 9. Versioning & Backward Compatibility

- All Protobuf APIs follow semantic versioning.
- Additive changes allowed in MINOR versions.
- Breaking changes require MAJOR version bump.
- Services must remain backward compatible for at least one release cycle.

---

## References
- ADR-000: Architecture Decision
- ADR-001: Events & Outbox
- ADR-002: Idempotency in PlaceBet
- ADR-003: Settlement Formula Standardization
- `settlement-formulas.md`
- `rounding-rules.md`
