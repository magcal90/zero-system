# ADR-011: API Gateway and Unified Front-End Access

## Status

✅ **Accepted**

## Context

Zero Project exposes multiple client channels:

* **Betting UI** (web/mobile) for account-based wagering.
* **Race Operations Console** (internal admin UI) for race/pool lifecycle.
* **Public Race Info Portal** (real-time odds, results, dividends).
* **Retail Terminals** (cash) via a lightweight REST adapter.

Back-end services are split by bounded contexts (Wagering, Wallet, Pool, Settlement, Event, Event Info, Notification, Orchestrator). We already standardised **gRPC for service-to-service** calls (ADR-007) and **Kafka for events** (ADR-000/001/010). We now need a unified, secure, observable **edge** for all external clients and UIs, while keeping internal contracts stable.

## Decision

Adopt a **single API Gateway** as the system edge for all external clients and UIs. The gateway provides routing, authentication/authorization, rate limiting, observability, and protocol mediation. We will start with **Spring Cloud Gateway** for tight alignment with Spring Boot services, while keeping the design **gateway-agnostic** (Kong/NGINX Gateway compatible) via declarative route config and OpenAPI contracts.

### Scope of the Gateway

1. **North–South traffic only** (external → platform). East–West remains gRPC (ADR-007).
2. **AuthN/AuthZ** with **OAuth2/OpenID Connect** (Authorization Code + PKCE for UIs; Client Credentials for service/bot clients).
3. **Rate limiting & quotas** per client, per route, per channel (retail/online/admin/public).
4. **Request/Response policies**: validation, schema/version enforcement, CORS, headers enrichment (correlation IDs), error normalization.
5. **Protocol support**: REST/HTTP(S), WebSocket/SSE passthrough for live updates from Event Info Service.
6. **Observability**: OpenTelemetry traces, structured access logs, metrics, and audit events.

### Routing Model (initial)

* `/api/v1/wagering/**` → **OnlineWageringService** (REST boundary → gRPC inside).
* `/api/v1/wallet/**` → **Wallet Service** (balance, statements).
* `/api/v1/event/**` → **Event Service** (meetings, races, runners; read-only for UIs).
* `/api/v1/event-info/**` → **Event Info Service** (read-optimised projections; GraphQL/SSE endpoints exposed as `/graphql` & `/sse`).
* `/api/v1/settlement/**` → **Settlement Service** (operator-only; guarded by admin scopes).
* `/api/v1/retail/**` → **RetailWageringService** (retail adapters; restricted networks/scopes).

> Versioning: use **URI versioning** (`/api/v1/...`) with **semantic versioning** in OpenAPI. Breaking changes land in new prefixes (e.g., `/api/v2`).

### Security & Access Control

* **Identity Provider**: OIDC-compliant (pluggable: Keycloak/Azure AD/Okta).
* **Token types**:

    * End-user UIs: OAuth2 Authorization Code + PKCE → JWT access tokens.
    * Server/batch: Client Credentials.
* **Scopes/Claims** examples:

    * `bet:place`, `wallet:read`, `event:read`, `event-info:read`, `ops:manage`, `settlement:manage`.
* **mTLS** optional for privileged B2B partners.
* **PII** minimization at edge; headers scrubbed; **no PII in logs or Kafka keys** (ADR-010).

### Reliability & Traffic Management

* **Rate limiting** (token bucket/Redis) and **burst control** to protect down-stream services (race jump spikes).
* **Circuit breakers & timeouts** at gateway to shed load gracefully; standardized 5xx/4xx error bodies.
* **Blue/Green & Canary routing** toggled by header or percentage for safe rollout of breaking backends.
* **Global headers**: propagate `X-Correlation-Id` (ADR-008); add `traceparent`/`tracestate` for OpenTelemetry.

### Developer Experience & Contracts

* **OpenAPI** is the single source of truth for REST edge contracts.
* Gateway performs **request validation** against OpenAPI schemas (reject 400 early).
* **API Catalog** published for UIs/partners; deprecation policy with sunset headers.

### Real-Time Delivery (UI)

* **Event Info**:

    * **GraphQL** for rich queries.
    * **SSE/WebSocket** channels proxied by the gateway for live odds/results/dividends.
    * Response throttling/de-duplication at source to control fan-out.
* **CDN** in front of public read-only endpoints for caching (results/history pages) with short TTLs; no caching for authenticated endpoints.

### Configuration & Ops

* **Declarative routes** in Git (Helm values/Kustomize); reviewed via PRs.
* **Per-environment** overrides (dev/stage/prod) for upstream URLs, limits, auth providers.
* **Dashboards/Alerts**: rate-limit hits, 4xx/5xx surge, p95/99 latency, upstream health, auth failures.

## Consequences

**Benefits**

* ✅ Single secured entry point; consistent auth, throttling, and observability.
* ✅ Decouples UI evolution from internal service topology and protocols.
* ✅ Safer deployments (canary/blue-green) and simpler partner onboarding.

**Trade-offs**

* ⚠️ Additional operational component to scale/monitor.
* ⚠️ Misconfiguration can create bottlenecks; requires IaC discipline and tests.

## Implementation Notes

* Start with **Spring Cloud Gateway** + Redis (rate limit) + OTel Java agent.
* Enforce **OpenAPI validation** at the edge; generate SDKs for the UIs.
* Configure **CORS** per route; **HSTS**, TLS 1.2+, and secure headers (CSP for portals).
* Use **header-based canary** (e.g., `X-Canary: true`) and weighted routing for gradual rollouts.

## Out of Scope (covered by other ADRs)

* Inter-service gRPC (ADR-007).
* Kafka semantics, idempotency, outbox (ADR-000/001/010/002).
* Detailed deployment/CI/CD (future ADR-015).

## Alternatives Considered

* **Direct service exposure per UI**: simpler but duplicates auth/throttling and complicates topology; rejected.
* **Service Mesh as Edge** (e.g., Istio Ingress only): still needs an app-layer gateway for OAuth2/OIDC, validation, and API productization.

## Related ADRs

* ADR-000: Microservices with Event-Driven Architecture
* ADR-001: Events and Outbox Strategy
* ADR-002: Idempotency for PlaceBet API
* ADR-007: gRPC Service Contracts for Internal Calls
* ADR-008: Correlation & Tracking Identifiers
* ADR-010: Message Delivery Guarantees
* ADR-012: Observability, Logging, and Distributed Tracing *(proposed)*
* ADR-013: Security and Access Control Model *(proposed)*
* ADR-015: Configuration and Deployment Strategy *(proposed)*
