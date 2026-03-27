# Zero Project ADR Index

This index summarizes architecture decision records under `docs/adr/`.

| ADR | Title | Status |
|-----|-------|--------|
| 000 | Microservices with Event-Driven Architecture | Accepted |
| 001 | Events and Outbox Strategy | Accepted |
| 002 | Idempotency for PlaceBet API | Accepted |
| 003 | Settlement Formula Standardization | Proposed |
| 004 | Roll Bet Orchestration | Accepted |
| 005 | Retail vs Online Wagering Split | Accepted |
| 006 | Bitmask-based Bet Selections | Accepted |
| 007 | gRPC Service Contracts for Internal Calls | Accepted |
| 008 | Correlation and Tracking Identifiers | Accepted |
| 009 | Retain Pool Service as Authoritative State Store | Accepted |
| 010 | Message Delivery Guarantees, Idempotency, and Topic Conventions | Accepted |
| 011 | API Gateway and Unified Front-End Access | Accepted |
| 012 | Observability, Logging, and Distributed Tracing | Accepted |
| 013 | Security and Access Control Model | Accepted |
| 014 | Resilience and Error Handling Strategy | Accepted |
| 015 | Configuration and Deployment Strategy | Accepted |
| 016 | Testing and Certification Framework | Accepted |
| 017 | Compliance and Audit Policy | Accepted |
| 018 | CDC Outbox Standard | Proposed |
| 019 | Deductions Are Meeting/Product Configurable with Version Pinning | Proposed |
| 020 | Rectification Recovery Policy Uses Receivables (Option B) | Accepted |
| 021 | JSON Kafka Event Contracts | Accepted |
| 022 | Orchestrator Identity Policy Lock | Proposed |

## Notes
- ADR files are append-only historical records.
- Use `docs/adr/README.md` for authoring rules and template.
- Keep this index synchronized when ADR status changes.
- Historical ADR gap analyses belong under `docs/reviews/`, not `docs/adr/`.

Last updated: 2026-03-27
