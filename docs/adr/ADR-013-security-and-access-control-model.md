# ADR-013: Security and Access Control Model

## Status

✅ **Accepted**

## Context

Zero Project exposes public APIs (via the API Gateway), operator consoles, and partner/B2B integrations. Internally, services communicate via gRPC and Kafka. The platform must meet **least privilege**, **regulatory auditability**, and **defense-in-depth** requirements while keeping developer ergonomics high.

## Decision

Adopt a **centralized identity & access control model** based on **OAuth2/OpenID Connect** (OIDC) for external clients, **service accounts + mTLS** for inter-service trust, and **fine-grained authorization** with scopes/roles that map to bounded contexts.

### 1) Identity & Authentication

* **OIDC Provider**: Keycloak/Azure AD/Okta (pluggable).
* **Flows**:

    * **Authorization Code + PKCE** for UIs (Betting UI, Ops Console).
    * **Client Credentials** for server-to-server/automation.
    * **Device Code** optional for retail terminals with limited UX.
* **Token Profile**: JWT access tokens (short-lived, ≤10m), refresh tokens for UIs (≤12h, rotating).
* **Claims**: `sub`, `iss`, `aud`, `exp`, `scope`, `roles`, `channel`, `tenant?` (future multi-tenant), plus `ticketId?` only when necessary; avoid PII.

### 2) Authorization (Edge & Services)

* **Scopes** (examples): `bet:place`, `wallet:read`, `wallet:transfer`, `event:read`, `ops:manage`, `settlement:manage`, `eventinfo:read`.
* **Roles** → group scopes: `ROLE_BETTOR`, `ROLE_OPERATOR`, `ROLE_RETAIL_AGENT`, `ROLE_ADMIN`.
* **RBAC/ABAC**: Start RBAC; allow **attribute-based rules** (e.g., channel=retail) for conditional access.
* **Gateway Enforcement** (ADR-011): reject unauthenticated/unauthorised requests; inject `X-Principal-Id`, `X-Scopes` to upstreams.
* **Service Enforcement**: gRPC auth interceptors validate tokens/MTLS; method-level annotations map to scopes.

### 3) Service-to-Service Trust

* **mTLS** for gRPC between services (SPIFFE/SPIRE or CA-rotated certificates).
* **Service Accounts**: one per service + per environment; least-privilege secrets.
* **Kafka Security**: SASL/OAUTHBEARER or mTLS + **topic ACLs** by service account; **no PII** in keys (ADR-010).
* **Schema Registry**: authZ gates per subject; write vs read separated.

### 4) Secrets & Key Management

* **Secrets Store**: Vault or cloud KMS-backed store; no secrets in Git.
* **Rotation**: regular rotation of TLS certs, OAuth client secrets, Kafka creds; automate via CI/CD.
* **Encryption at Rest**: DB TDE (Postgres + disk encryption), object store SSE-KMS; selective field-level encryption for sensitive attributes.
* **Encryption in Transit**: TLS 1.2+ everywhere; HSTS at gateway.

### 5) Data Protection & Privacy

* **PII Classification**: tag schemas/events; avoid PII in logs/events/headers; mask in UIs and logs.
* **Access Logging**: structured logs with `principalId`, `scope`, `correlationId`, `traceId` (ADR-012).
* **Retention**: adhere to data minimization; configurable purging/archival policies.

### 6) Web Security (UIs)

* **CSP** (default-deny, allowlist assets), **X-Frame-Options/SameSite/CSRF** protections, **CORS** only for required origins, **rate limits** per IP/client.
* **Session**: rely on tokens; no sticky sessions required.
* **Public Portal**: behind CDN; cache public GETs; no authenticated caching.

### 7) Supply Chain & Runtime Hardening

* **SBOM** (CycloneDX/Syft) and **dependency scanning** in CI; block critical CVEs.
* **Image Signing** (Sigstore/Cosign) and **policy enforcement** (admission controller).
* **Runtime**: drop Linux capabilities; run non-root; read-only FS; network policies; resource limits.
* **SAST/DAST**: enforced in CI; fail PRs on critical findings.

### 8) Incident Response & Audit

* **Audit Events**: login, token issuance, privileged ops (settlement changes), config changes; immutable append-only store.
* **Playbooks**: key compromise, token leakage, user lockout; revoke/rotate quickly via IdP + Vault.
* **Forensics**: preserve logs/traces/metrics; time-synced (NTP) across systems.

## Consequences

**Benefits**

* ✅ Consistent, least-privilege access across all channels and services.
* ✅ Regulator-ready auditability and revocation/rotation procedures.
* ✅ Defense-in-depth from edge to broker to database.

**Trade-offs**

* ⚠️ More operational components (IdP, Vault, cert management, ACLs).
* ⚠️ Additional developer overhead (scopes, roles, interceptors, test fixtures).

## Implementation Notes

* Provide `zero-security-starter` for Spring Boot (resource server, scope-to-method mapping, gRPC interceptors).
* Golden path examples for UI → Gateway → Service; sample policies and Postman collections.
* Helm values for per-env IdP endpoints, JWKS cache TTL, clock skew, token TTLs, and certificate rotation windows.

## Alternatives Considered

* **API keys** for end users: rejected (no user identity, weak revocation).
* **Per-service bespoke auth**: rejected; central IdP keeps contracts clean and manageable.

## Related ADRs

* ADR-000: Microservices with Event-Driven Architecture
* ADR-001: Events and Outbox Strategy
* ADR-007: gRPC Service Contracts for Internal Calls
* ADR-008: Correlation & Tracking Identifiers
* ADR-010: Message Delivery Guarantees
* ADR-011: API Gateway and Unified Front-End Access
* ADR-012: Observability, Logging, and Distributed Tracing
* ADR-015: Configuration and Deployment Strategy *(proposed)*
* ADR-017: Compliance and Audit Policy *(proposed)*
