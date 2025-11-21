# ADR-017: Compliance and Audit Policy

## Status

✅ **Accepted**

## Context

Zero Project is a **regulated betting platform**; every wager, payout, and configuration change must be **traceable, reproducible, and auditable**. Regulators require provable data lineage and the ability to replay or verify results. The platform also handles personally identifiable information (PII) and financial transactions that must meet compliance standards such as ISO‑27001, GDPR/PDPA, and internal audit controls.

## Decision

Implement a **comprehensive compliance and audit policy** that covers data capture, retention, immutability, replay, and privacy governance across all services.

---

## 1. Audit Log Design

* **Immutable append-only model**:

    * Each service writes structured audit events to a dedicated `audit_log` table or Kafka topic `zero.audit.evt.v1`.
    * Each event includes: `timestamp`, `service`, `operation`, `principalId`, `entityType`, `entityId`, `oldValue?`, `newValue?`, `correlationId`, `traceId`, `sourceIp`, `result`, `checksum`.
* **Integrity**:

    * Hash chain (`prev_hash`, `hash`) for tamper detection.
    * Daily checksum roll‑up stored in an offline audit vault.
* **Access**:

    * Read-only queries through Audit Service API; audit roles only; no delete/update permitted.

---

## 2. Retention & Archival

| Data Type                  | Retention                      | Archival Target                     | Notes                                                  |
| -------------------------- | ------------------------------ | ----------------------------------- | ------------------------------------------------------ |
| Audit logs                 | 7 years                        | Object store (immutable bucket)     | Regulatory minimum; WORM policy.                       |
| Betting/Settlement records | 7 years                        | Data warehouse                      | Includes payout & formula version snapshots (ADR‑003). |
| Wallet transactions        | 10 years                       | Data warehouse                      | Required for financial reconciliation.                 |
| Event/Kafka topics         | 90 days active, 1 year archive | Kafka tiered storage / object store | Long replay for dispute handling.                      |
| PII (accounts)             | 2 years after inactivity       | Encrypted archive or deletion       | Compliant with PDPA/GDPR data minimization.            |

---

## 3. Replay & Verification

* **Kafka as source of truth**: Rebuild projections by replaying topics; Outbox pattern ensures completeness (ADR‑001).
* **Replay Tooling**:

    * Admin CLI for selective replay by topic, key, or time window.
    * Replayed events flagged (`replay=true`) and traced via correlation id.
* **Settlement Verification**:

    * Settlement batches replayed deterministically using stored rule snapshots and formula version (ADR‑003, ADR‑016).
    * Differences trigger audit alerts; reconciliation jobs export variance reports.
* **Immutable Evidence**:

    * Certification artifacts (ADR‑016) hashed and stored with build metadata for regulator access.

---

## 4. Data Privacy & PII Governance

* **Classification**:

    * All schema fields labeled `PUBLIC`, `INTERNAL`, `SENSITIVE`, `PII`, or `FINANCIAL`.
* **Masking & Encryption**:

    * PII encrypted at rest (field or column level) and masked in logs (ADR‑012, ADR‑013).
    * Kafka payloads containing PII encrypted via KMS envelope keys.
* **Right to Erasure (GDPR/PDPA)**:

    * Logical deletion through tokenization (replace identifiers with hashes) while retaining transaction integrity.
    * Audit trail of erasure requests kept for 7 years.

---

## 5. Access Control & Governance

* **Role Separation**: Operators, auditors, developers have distinct roles; only audit role may view full audit logs.
* **Principle of Least Privilege**: Enforced through IdP groups and scopes (ADR‑013).
* **Break-glass Accounts**: emergency-only, rotated quarterly, dual approval required.
* **Access Logging**: every query to sensitive tables logged with correlation id, timestamp, and user.

---

## 6. Compliance Framework & Reporting

* **Standards Alignment**: ISO‑27001, ISO‑22301, PDPA, GDPR, and regulator-specific betting codes.
* **Controls Mapping**:

    * A.12.4 (Event Logging), A.16 (Incident Management), A.18 (Compliance), PCI DSS 10 (Logging & Monitoring).
* **Reports**:

    * Monthly audit summary (access, anomalies, retention compliance).
    * Annual third-party audit attestation.
    * Regulator pack: system diagrams, formula standards (ADR‑003), settlement verification reports, trace samples.

---

## 7. Tooling & Automation

* **Audit Service**: microservice aggregating audit events from all domains; queryable API + export.
* **Data Vault**: append-only store (e.g., S3 + Glacier or WORM-enabled MinIO) with checksum verification.
* **Compliance CI Checks**:

    * Schema labels validated (`PII`, `FINANCIAL`, etc.).
    * Retention/archival schedules linted in CI.
    * SBOM + CVE scan results archived with each build (ADR‑015).

---

## Consequences

**Benefits**

* ✅ Regulator-ready, immutable audit trail with replay and verification tools.
* ✅ Clear governance for data retention and privacy compliance.
* ✅ Built-in audit observability across async and sync boundaries.

**Trade-offs**

* ⚠️ Increased storage and archival costs.
* ⚠️ Operational overhead for retention management and audit exports.

---

## Implementation Notes

* Provide `zero-audit-starter` library for structured audit event emission and Kafka publishing.
* Schedule daily checksum job → Audit Vault; verify integrity monthly.
* Integrate replay tooling with DLQ replay (ADR‑014) for unified recovery.
* Document regulator contact process and SLA for evidence delivery.

---

## Alternatives Considered

* **Central database audit triggers only**: limited context, lacks cross-service traceability.
* **External SIEM-only logging**: good for monitoring, poor for structured replay and integrity validation.

---

## Related ADRs

* ADR‑000: Microservices with Event‑Driven Architecture
* ADR‑001: Events and Outbox Strategy
* ADR‑003: Settlement Formula Standardization
* ADR‑012: Observability, Logging, and Distributed Tracing
* ADR‑013: Security and Access Control Model
* ADR‑014: Resilience and Error Handling Strategy
* ADR‑015: Configuration and Deployment Strategy
* ADR‑016: Testing and Certification Framework
