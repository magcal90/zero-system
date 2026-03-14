# Cloud Native Practices
...
# Cloud-Native Architecture

This document describes the **cloud-native aspects** of the Zero Project Horse Racing System.  
It explains how the system is designed for scalability, resilience, and operability in a cloud environment.

---

## 1. Principles
- **12-Factor App** adherence.
- **Containerized microservices** (Docker images).
- **Immutable deployments** (CI/CD pipelines, GitOps).
- **API-first** (REST for edge, synchronous RPC only for true decision boundaries).
- **Event-driven** (Kafka as the backbone).
- **Observability** (logs, metrics, traces).

---

## 2. Deployment Model
- Services are packaged as **Docker containers**.
- Orchestrated by **Kubernetes**.
- Separate namespaces for `dev`, `sit`, `uat`, and `prod`.
- Configurations externalized (ConfigMaps, Secrets).
- Stateless services scale horizontally; stateful workloads isolated (Oracle DB, Redis).

---

## 3. Scalability
- **Horizontal Pod Autoscaling** for stateless services.
- **Partitioned Kafka topics** for parallel event consumption.
- **Read replicas / caching** for frequently accessed data.
- **Service sharding** where domain-driven splits make sense (e.g., Pools).

---

## 4. Resilience & Recovery
- **Circuit breakers** and **retries** on the small set of synchronous decision calls that remain.
- **Idempotent consumers** for Kafka events.
- **Compensating transactions** (Saga pattern) for rollback.
- **Multi-zone deployments** for high availability.
- **Disaster Recovery (DR)** with active-passive replication across regions.

---

## 5. Observability
- **Logging** → Centralized (ELK stack or OpenSearch).
- **Metrics** → Prometheus + Grafana dashboards.
- **Tracing** → OpenTelemetry (distributed tracing across services).
- **Audit** → All business events persisted and replayable.

---

## 6. Security
- **Authentication** → Corporate LDAP / Azure AD, OAuth2 / OIDC for APIs.
- **Authorization** → Role-based, enforced at gateway and service levels.
- **Secrets Management** → Kubernetes Secrets or Vault.
- **TLS Everywhere** → All REST/gRPC/Kafka secured.

---

## 7. DevOps & Delivery
- **CI/CD Pipelines** with automated builds, tests, and container publishing.
- **GitOps** for environment sync (ArgoCD / Flux).
- **Blue-Green / Canary Deployments** to minimize downtime.
- **Chaos Testing** to validate resilience.

---

## 8. Compliance
- Deployment must comply with **Singapore Pools regulatory requirements**.
- Data residency rules observed (customer and betting data stay in-region).
- Audit logs immutable and retained per compliance policy.

---

## 9. References
- [ARCHITECTURE.md](ARCHITECTURE.md) – high-level architecture.
- [TEST-STRATEGY.md](TEST-STRATEGY.md) – testing in cloud environments.
- [event-schema.md](../architecture/event-schema.md) – event payloads.  
