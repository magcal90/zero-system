# ADR-016: Testing and Certification Framework

## Status

✅ **Accepted**

## Context

Zero Project is a safety‑critical, regulator‑audited betting platform. Beyond correctness, we must prove **determinism**, **financial accuracy**, and **resilience** across synchronous (gRPC) and asynchronous (Kafka) flows. A consistent, automated testing strategy is needed to gate releases and to certify settlement/rule changes.

## Decision

Adopt a **test pyramid + certification harness** that combines fast unit tests, contract tests, integration/e2e saga tests, data-driven settlement regression, performance & chaos tests, and security scans. Tests must run in CI, be reproducible, and produce artifacts suitable for regulator review.

---

## Test Pyramid & Scope

1. **Unit Tests (fast, isolated)**

    * Business rules (bet expansion, mask ops, wallet math, settlement calculators).
    * Pure functions preferred; deterministic seeds; property-based tests for edge cases.
2. **Contract Tests (boundary correctness)**

    * **gRPC**: schema-locked request/response using generated stubs; method auth scopes validated.
    * **REST (Gateway)**: OpenAPI validation; error model (problem+json) and headers.
    * **Kafka**: JSON envelope/payload contract compatibility using `docs/contracts/events/` as canonical source, including topic headers/keys and lifecycle/versioning checks.
3. **Integration Tests (containerized)**

    * **Testcontainers** for Postgres, Kafka, Schema Registry, Redis.
    * Outbox relay + consumer idempotency; DLQ routing.
    * Flyway/Liquibase migrations verified on startup.
4. **E2E & Saga Tests**

    * PlaceBet debit → Pool accept → Ticket issuance; compensation on rejection/timeouts.
    * Roll Bet orchestration across multiple legs with settlement events.
    * Trace continuity assertions (traceId/correlationId across hops).
5. **Performance/Load Tests**

    * Throughput targets: 10k+ bets/sec aggregate; p95 latency SLOs (ADR‑012/ADR‑011).
    * Spike tests around race jump; soak tests for memory/GC stability.
6. **Chaos/Resilience Tests**

    * Broker outages, consumer lag, DB slowness, network partitions; verify DLQ/replay and SLOs.
7. **Security Tests**

    * SAST/secret scans; dependency/CVE scan.
    * DAST for Gateway endpoints (auth, rate limits, CORS, CSRF).
    * AuthZ tests: scope/role enforcement, mTLS, Kafka ACLs (ADR‑013).

---

## Settlement & Financial Certification

* **Golden Datasets**: versioned CSV/JSON with race pools, stakes, scratches, dead heats, expected dividends/payouts.
* **Deterministic Engine**: settlement calculators seeded and **pure**; results invariant under replay.
* **Rule Snapshots**: embed `formulaVersionId` and rounding rules (ADR‑003, ADR‑075) in outputs; diffable audit.
* **Tolerance = 0** for payouts/dividends (except agreed rounding policy ADR‑075). Any deviation fails the gate.
* **Certification Report**: CI produces a signed PDF/HTML summary with inputs, outputs, and checksums for regulator review.

---

## RNG & Non‑Determinism Controls

* Any RNG used in simulations/test fixtures must:

    * Be seeded from a fixed test seed (configurable) for reproducibility.
    * **Never** influence money‑moving logic in production paths.

---

## Tooling & Conventions

* **JUnit 5**, **AssertJ**, **Testcontainers**, **WireMock** (edge mocks), **gRPC test stubs**.
* **spring-kafka-test** for embedded consumer assertions; or Kafka Testcontainers.
* **Pact** for consumer-driven REST contracts where applicable.
* **Protobuf compatibility tests** only for approved gRPC contracts.
* **K6/Gatling** for performance; **Toxiproxy**/**chaos-mesh** for chaos.
* Deterministic clock abstraction for time‑dependent code; freeze time in tests.
* Standard test data builders; anonymized fixtures (no PII).

---

## CI Gates & Reporting

* **Coverage**: global ≥ 80%, critical packages ≥ 90% branches; mutation testing for core calculators.
* **Contracts**: fail on schema incompatibility; OpenAPI checks, Kafka JSON contract checks, and protobuf compatibility checks for approved gRPC surfaces.
* **SLO Guardrails**: block releases if p95 latency or error budgets breached in perf env.
* **Security**: block on critical CVEs; SBOM published (ADR‑015); image signed.
* **Artifacts**: test reports, traces (for failing suites), and certification bundles stored with build.

---

## Consequences

**Benefits**

* ✅ High confidence releases with regulator‑ready evidence.
* ✅ Early detection of breaking changes via contract and saga tests.
* ✅ Deterministic, reproducible results; streamlined audits.

**Trade‑offs**

* ⚠️ Longer CI time due to containers and perf/chaos suites; mitigate with parallelism and nightly heavy runs.
* ⚠️ Investment needed to curate golden datasets and mutation tests.

---

## Implementation Notes

* Provide `zero-testing-starter` (testcontainers, base Kafka consumer test harness, clock freezer, common assertions).
* Keep **golden datasets** in `docs/testdata/settlement/` with checksum manifest.
* Create `perf/` folder with K6 scripts and SLO thresholds; automate via GitHub Actions matrix.
* Schedule weekly chaos suite in staging with automatic rollback checks (ADR‑014/015).

---

## Alternatives Considered

* **Manual QA focus**: insufficient for scale and regulatory repeatability.
* **Minimal integration tests only**: misses cross‑service regressions and contracts.

---

## Related ADRs

* ADR‑000: Microservices with Event‑Driven Architecture
* ADR‑001: Events and Outbox Strategy
* ADR‑003: Settlement Formula Standardization
* ADR‑007: gRPC Service Contracts for Internal Calls
* ADR‑010: Message Delivery Guarantees
* ADR‑011: API Gateway and Unified Front-End Access
* ADR‑012: Observability, Logging, and Distributed Tracing
* ADR‑013: Security and Access Control Model
* ADR‑014: Resilience and Error Handling Strategy
* ADR‑015: Configuration and Deployment Strategy
* ADR‑017: Compliance and Audit Policy *(proposed)*
