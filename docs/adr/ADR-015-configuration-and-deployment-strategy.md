# ADR-015: Configuration and Deployment Strategy

## Status

✅ **Accepted**

## Context

Zero Project spans multiple microservices (Wallet, Wagering, Pool, Settlement, Event, Event Info, Orchestrator, Notification, Gateway) with both synchronous (gRPC) and asynchronous (Kafka) interactions. We need a **repeatable, secure, and observable** deployment workflow with **environmental parity** and **config governance** from dev → stage → prod. The strategy must also support blue/green and canary releases for minimal-risk rollouts.

## Decision

Adopt a **GitOps-centric** delivery model with declarative Kubernetes manifests (Helm/Kustomize), **environment overlays**, and CI/CD pipelines that produce **signed artifacts** with SBOMs and vulnerability scans. Configuration is externalized and versioned; secrets managed via Vault/KMS. Rollouts use **progressive delivery** (canary/blue-green) with automated health checks and fast rollback.

---

## Environments & Parity

* **Environments**: `dev`, `stage`, `prod` (optional `perf`).
* **Parity**: same Helm charts and container images across envs, differing only by values/overlays (resource sizes, endpoints, limits).
* **Smoke tests** promoted with the release candidate; promotion requires passing integration and contract tests.

## Artifacts & Versioning

* **Container images**: `registry/zero/<service>:<semver>-<gitsha>`; latest immutable tag per commit.
* **Provenance**: sign images (Cosign) and publish **SBOM** (CycloneDX/Syft).
* **Schema versioning**:

    * **Protobuf** (gRPC): semantic version in package namespace; backward compatible additive changes favored.
    * **OpenAPI** (Gateway): `/api/vN` in path; deprecation windows announced via `Sunset` headers.
    * **Kafka** events: topic suffix `vN` (ADR-010); schema registry enforces backward compatibility mode.

## CI/CD

* **CI** (GitHub Actions):

    * Build → Unit tests → Static analysis (SAST) → SBOM → Vulnerability scan → Container build → Sign image.
    * Run **contract tests** (gRPC/REST) against generated stubs and mocks.
    * Publish artifacts to registry.
* **CD (GitOps)**:

    * **Argo CD** (or Flux) watches the `ops` Git repo (manifests/Helm values).
    * PR-based changes to Helm values trigger progressive rollout; rollback via Git revert.

## Kubernetes Manifests

* **Helm Charts** per service with shared library chart for common bits (OTel, security context, probes).
* **Kustomize Overlays** per environment to tweak resources, HPA targets, and secrets references.
* **Probes**: liveness/readiness/startup; gRPC health checks where applicable.
* **HPA**: scale on CPU, memory, and **custom metrics** (Kafka lag for consumers).
* **Pod Security**: run as non-root, read-only FS, drop capabilities, resource quotas.

## Configuration Management

* **Externalized config**: Helm values + ConfigMaps for non-secret settings; feature flags via a config service or toggles.
* **Secrets**: managed by **Vault** (or cloud KMS) with CSI driver; rotation automated; apps read via env or volume.
* **Database**: migrations via **Flyway/Liquibase** on startup jobs; fail fast if incompatible.
* **Per-env routing**: Gateway routes and OAuth endpoints configured by env values (ADR-011, ADR-013).

## Progressive Delivery

* **Blue/Green** and **Canary** supported via Ingress/Gateway weight routing (header or percentage based).
* **Health checks**: automated rollback on elevated 5xx, SLO burn, or error budget breach (ADR-012 SLOs).
* **Feature flags**: enable dark launches and gradual exposure.

## Rollback & Disaster Recovery

* **Rollback**: Argo CD automatic rollback on health check failures; manual override available.
* **Backups**: PITR for Postgres; scheduled backups verified; recovery playbooks documented.
* **Kafka**: topic retention policies + snapshotting for fast rehydration of projections.

## Observability & Policy

* **OTel** sidecars/agents enabled by default (ADR-012).
* **Policy**: admission controllers enforce image signing, non-root user, resource requests/limits, and namespace network policies.
* **Dashboards as code**: Helm charts provision Grafana dashboards; alerts codified for CI linting.

## Consequences

**Benefits**

* ✅ Reproducible deployments with clear audit trails and fast rollback.
* ✅ Safer releases via canary/blue-green and SLO-based automated checks.
* ✅ Strong supply-chain integrity (SBOM, signing, policy).

**Trade-offs**

* ⚠️ Additional infra (Argo CD, Vault, monitoring stack) and operator expertise.
* ⚠️ More upfront work to maintain charts, overlays, and GitOps repos.

## Implementation Notes

* Create `deploy/helm/<service>` charts and `ops/` repo for env overlays.
* Standardize **values.yaml** keys for OTel, Kafka, DB, and security context.
* Provide **golden path** templates (`zero-service-template`) bootstrapping CI, Helm chart, and values.
* Enforce `--wait --atomic` Helm installs in automation.

## Alternatives Considered

* **Imperative CD** (push manifests via CI): rejected; prone to drift and manual errors.
* **Single-env pipelines**: rejected; misses parity and promotion rigor.

## Related ADRs

* ADR-000: Microservices with Event-Driven Architecture
* ADR-001: Events and Outbox Strategy
* ADR-007: gRPC Service Contracts for Internal Calls
* ADR-010: Message Delivery Guarantees
* ADR-011: API Gateway and Unified Front-End Access
* ADR-012: Observability, Logging, and Distributed Tracing
* ADR-013: Security and Access Control Model
* ADR-014: Resilience and Error Handling Strategy
* ADR-017: Compliance and Audit Policy *(proposed)*
