# Security, AuthZ, Roles

Auth:
- OIDC/JWT for bettors
- mTLS for services

Roles:
- Bettor, Operator, Supervisor, Auditor, Admin, Service

Authorization:
- RBAC/ABAC via JWT claims
- Sensitive ops (Settlement, Overrides) require Operator/Supervisor

Data Protection:
- PII encryption, vault-managed secrets, sanitized logs
