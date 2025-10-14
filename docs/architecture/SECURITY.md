# SECURITY.md
> **Zero Project – Security Architecture and Controls**  
> Comprehensive overview of authentication, authorization, data protection, auditing, and operational security for all Zero Project services.

---

## 1) Purpose

This document establishes the **security principles**, **mechanisms**, and **operational practices** for the Zero Project betting system.  
It aligns with:
- **Clean Architecture / DDD** boundaries
- **ISO 27001**, **OWASP ASVS**, and **PCI DSS** standards
- The project’s requirements for integrity, fairness, and traceability in wagering operations.

---

## 2) Security Objectives

| Objective | Description |
|------------|--------------|
| **Integrity** | Prevent tampering or manipulation of bets, wallets, or results. |
| **Confidentiality** | Protect customer data, account credentials, and financial records. |
| **Availability** | Ensure system resilience under load (race jumps, result publication). |
| **Traceability** | Maintain immutable, auditable logs of all transactions and operations. |
| **Compliance** | Align with gambling authority, AML/KYC, and personal data laws. |

---

## 3) Architecture Security Principles

1. **Zero Trust by Default** — All service-to-service traffic is authenticated and authorized.
2. **Defense in Depth** — Layered protection from API, message broker, DB, OS, and network.
3. **Least Privilege** — Every component gets only the permissions it needs.
4. **Immutable Ledgers** — No destructive updates for bets, transactions, or results.
5. **Separation of Concerns** — Authentication, authorization, and auditing handled by separate modules.
6. **Event Integrity** — Kafka events are signed, versioned, and idempotent.
7. **Data Encryption Everywhere** — At rest, in transit, and in backups.

---

## 4) Authentication and Authorization

| Area | Mechanism | Implementation |
|------|------------|----------------|
| **User Authentication (Online Channels)** | OAuth2 + OpenID Connect | via Corporate LDAP or Azure AD |
| **Retail Terminals** | Client Certificate or Hardware Token | Bound to device ID; managed via Sale Terminal Service |
| **Service-to-Service** | mTLS (mutual TLS) | Service mesh enforces identity and encryption |
| **Internal API Auth** | JWT with short expiry (≤15 min) | Issued by Security Gateway; validated by each service |
| **Role-Based Access** | RBAC per domain context | e.g., Operator, Trader, Auditor, System |
| **Fine-Grained AuthZ** | Spring Security / Policy Engine | Supports resource-level permissions |

---

## 5) Data Protection

| Layer | Control | Details |
|--------|----------|---------|
| **At Rest** | AES-256 encryption | Database and backups encrypted. |
| **In Transit** | TLS 1.3 mandatory | Applies to REST, gRPC, Kafka, SFTP. |
| **Sensitive Data Masking** | Tokenization | Account IDs, personal info masked in logs. |
| **PII Segregation** | Separate schema | Account & KYC data stored in `accountdb`. |
| **Hashing** | Argon2 or bcrypt | Used for stored credentials (if applicable). |
| **Secure Configs** | HashiCorp Vault | Secrets, keys, and DB credentials managed centrally. |
| **Audit Trails** | Immutable append-only | Settlement and Wallet transactions never updated. |

---

## 6) Kafka / Event Security

| Concern | Mitigation |
|----------|-------------|
| **Unauthorized Topic Access** | SASL/SCRAM or mTLS between producers/consumers |
| **Data Tampering** | Message signatures (SHA-256 hash + timestamp) |
| **Replay Attacks** | Idempotency keys and sequence numbers per event |
| **Schema Drift** | Protobuf versioning and validation |
| **Data Retention** | Strict topic TTL and archival policies |
| **DLQ Handling** | Segregated “dead-letter” topics with limited access |

---

## 7) Database and Ledger Security

| Component | Security Measure |
|------------|------------------|
| **Wallet & Settlement** | Append-only immutable ledgers |
| **Event Info Projections** | Read-only replicas; no upstream writes |
| **Access Control** | Role-based DB credentials via Vault |
| **Audit Log Hashing** | Daily hash chain for all transactions |
| **Backups** | Encrypted, compressed, stored in offsite vault |
| **Data Lifecycle** | Archival after N months; anonymization after retention window |

---

## 8) Network and Infrastructure Security

| Layer | Controls |
|--------|-----------|
| **Perimeter** | Cloud WAF, firewall, VPN for ops access |
| **Service Mesh** | Istio/Linkerd for mTLS, traffic policies |
| **API Gateway** | Rate limiting, API key validation, JWT verification |
| **Container Runtime** | Read-only filesystem, non-root users |
| **Kubernetes Security** | RBAC, PodSecurityPolicy, namespace isolation |
| **CI/CD Security** | Signed artifacts, dependency scanning, SBOM |
| **Monitoring** | Fail2Ban, intrusion detection (Falco) |
| **Zero Downtime Patching** | Rolling update with health checks |

---

## 9) Logging, Auditing & Monitoring

| Area | Strategy |
|-------|----------|
| **Transaction Logs** | Stored in immutable `walletdb` and `settlementdb`. |
| **Event Logs** | Kafka events archived to S3 with digital signatures. |
| **Operational Logs** | Centralized ELK/OpenTelemetry pipeline. |
| **Security Logs** | Retained ≥ 12 months for compliance. |
| **Audit Trail Hashing** | Daily chain digest stored in HSM or Blockchain (optional). |
| **Alerts** | Configurable severity thresholds, automated Slack/email notifications. |

---

## 10) Compliance & Governance

| Domain | Compliance Reference |
|---------|----------------------|
| **Gambling Regulation** | Alignment with jurisdictional gaming authorities |
| **AML/KYC** | Integration with 3rd-party screening APIs |
| **PCI DSS** | Wallet encryption, isolated payment vault |
| **GDPR / PDPA** | PII minimization and right-to-erasure controls |
| **ISO 27001** | Information security management alignment |
| **SOC 2** | Logging, auditability, and operational discipline |

---

## 11) Incident Response Plan

1. **Detection** — Event anomalies, intrusion alerts, or fraud detection triggers.
2. **Containment** — Isolate compromised pods or revoke service credentials.
3. **Eradication** — Patch vulnerabilities, rotate secrets, purge malicious payloads.
4. **Recovery** — Rebuild from clean image; replay event logs for data reconciliation.
5. **Post-Mortem** — Capture timeline, root cause, and mitigation updates.
6. **Reporting** — Notify stakeholders and regulators within SLA (e.g., 72 hours for PDPA).

---

## 12) Security Testing Strategy

| Test Type | Frequency | Tools |
|------------|------------|--------|
| **Static Code Analysis (SAST)** | On every build | SonarQube, Semgrep |
| **Dependency Scanning** | Continuous | OWASP Dependency Check, Snyk |
| **Dynamic Application Security Testing (DAST)** | Pre-release | OWASP ZAP |
| **Penetration Testing** | Quarterly | External vendor |
| **Container Scanning** | CI pipeline | Trivy, Grype |
| **Secret Scanning** | Continuous | GitGuardian |
| **Chaos/Security GameDays** | Bi-annually | Simulate breaches and failovers |

---

## 13) Security Roles & Responsibilities

| Role | Responsibility |
|-------|----------------|
| **Security Officer** | Defines policies, approves exceptions. |
| **DevOps Engineer** | Implements secure CI/CD pipelines. |
| **Developers** | Follow secure coding practices. |
| **Auditor** | Reviews access, transactions, and regulatory compliance. |
| **Incident Response Team** | Handles breaches and coordinates containment. |

---

## 14) Key Management

| Key Type | Storage | Rotation Policy |
|-----------|----------|------------------|
| TLS Certificates | Vault / Cert Manager | 90 days |
| JWT Signing Keys | Vault | 180 days |
| Database Credentials | Vault Dynamic Secrets | 30 days |
| Kafka Credentials | SCRAM or mTLS | 90 days |
| Backup Encryption Keys | HSM or Vault Transit | 180 days |

---

## 15) Summary

✅ All services secured with **mutual TLS, JWT, and Vault-managed secrets**.  
✅ **Immutable ledgers** (Wallet & Settlement) guarantee non-repudiation.  
✅ **Kafka events signed and idempotent** for traceability.  
✅ **Defense-in-depth** applied across application, infrastructure, and CI/CD.  
✅ **Security testing integrated** into every development and deployment stage.

---
