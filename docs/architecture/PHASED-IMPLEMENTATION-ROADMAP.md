# Zero Project – Phased Implementation Roadmap

## Purpose
This roadmap organizes implementation into clear phases so the Zero Project can evolve from a stable betting core into a full production-ready wagering platform without losing architectural discipline.

## Planning Principles
- Build the **core transaction backbone first**.
- Add **customer-facing and operator-facing platforms second**.
- Add **enterprise controls and scaling capabilities third**.
- Prefer **clean boundaries, thin UIs, and reusable backends**.
- Defer anything that adds large surface area before the core event and money flows are stable.

---

## Phased Implementation Roadmap

| Phase | Goal | Scope | Main Deliverables | Dependencies | Success Criteria | Priority |
|---|---|---|---|---|---|---|
| **Phase 1** | Stabilize the core betting platform | Core domain services, transactional reliability, event flow, operational traceability | `wagering-service`, `wallet-service`, `bet-pool-service`, `event-service`, `event-info-service`, `settlement-service`, Kafka, Outbox, Debezium, core saga flows, base observability hooks | Domain model, event contracts, infra baseline, local/dev environment | End-to-end place-bet flow works reliably; wallet debit/refund compensation works; pool registration works; settlement path works; key flows are traceable | **Critical** |
| **Phase 1A** | Harden service boundaries and contracts | Internal architecture quality and consistency | Clean Architecture boundaries, DDD aggregate enforcement, protobuf/json contract decisions, error model, idempotency rules, correlation ID strategy | Phase 1 in progress | Services have clear responsibilities; contracts are versioned; retries and duplicates are handled safely | **Critical** |
| **Phase 1B** | Establish core operational diagnostics | Technical and business observability for the betting flow | structured logging, metrics, tracing, bet/ticket correlation IDs, Kafka lag visibility, outbox pipeline monitoring, basic dashboards | Phase 1 services emitting telemetry | Engineers can troubleshoot a failed or delayed bet end-to-end without manual log hunting across machines | **High** |
| **Phase 2** | Enable customer betting channels | Public-facing access layer and channel orchestration | `customer-bff`, `customer-web-app`, authentication integration, race browsing, odds display, bet slip, ticket history, wallet view | Stable Phase 1 APIs/events, account boundary, IAM foundations | Customer can log in, browse races, place bets, and view tickets/wallet safely through a dedicated channel layer | **High** |
| **Phase 2A** | Enable business operations control | Internal operations platform for race and settlement workflows | `ops-backend`, `ops-portal`, race lifecycle controls, result entry, scratch handling, all-clear workflow, exception handling, audit trails for manual actions | Stable core services, authorization model, operational use cases | Operators can safely control race lifecycle and settlement-related workflows without direct DB/service manipulation | **High** |
| **Phase 2B** | Enable reporting platform | Separate read/reporting path for operational and management reporting | reporting read models, `report-api`, `report-platform`, reporting store, Jasper integration, scheduled reports | Stable domain events, projection strategy, ETL/read model design | Reports run from reporting data stores rather than transactional service databases | **Medium-High** |
| **Phase 2C** | Expand observability into a first-class platform | Production-grade monitoring and troubleshooting surfaces | observability dashboards, alerting, trace search, domain diagnostics, support search by `ticketId` / `betId` / `accountId` / `raceId` | Phase 1B baseline telemetry | Ops and engineers can detect incidents early and isolate problems by service, flow, and business context | **High** |
| **Phase 3** | Add enterprise security and control capabilities | IAM, privileged workflows, governance, support tooling | RBAC, maker-checker approvals, admin roles, service-to-service auth, secrets/key management, privileged action auditing | Customer and ops platforms in place, clear user roles | Access is role-based, privileged actions are controlled and auditable, no ad hoc admin behavior | **Critical** |
| **Phase 3A** | Add customer support and investigation tooling | Service desk and bet/wallet investigation capabilities | support search UI, bet timeline view, wallet transaction investigation, case notes, dispute handling workflow | Correlation IDs, audit events, support data projections | Support staff can investigate customer issues without engineering intervention for common cases | **Medium-High** |
| **Phase 3B** | Add payments and treasury capabilities | Beyond wallet ledger into real money movement controls | deposits, withdrawals, payment gateway integration, reconciliation, treasury visibility, failed transfer repair workflows | Wallet maturity, finance integration design, compliance rules | Money movement is controlled, reconcilable, and operationally supportable | **Medium-High** |
| **Phase 3C** | Add compliance and audit capability | Regulatory-grade evidence and retention controls | immutable audit views, approval history, rule/config change history, retention/export policies, audit report packs | IAM, ops auditing, reporting platform | Regulatory and audit needs can be served without manual data stitching | **Medium** |
| **Phase 4** | Add risk, fraud, and advanced control systems | Protective controls for scale and abuse prevention | account limits, velocity checks, suspicious pattern detection, manual holds, anomaly dashboards, bot/abuse controls | Customer channels live, support tooling, data platform maturity | Platform can proactively detect and contain risky or abusive behavior | **Medium** |
| **Phase 4A** | Add data and analytics platform maturity | Long-term analytical and forecasting capability | warehouse/lakehouse, historical marts, KPI pipelines, replay/backfill support, product analytics, management dashboards | Reporting platform, stable event model, retention strategy | Historical analysis and strategic reporting no longer depend on ad hoc extracts | **Medium** |
| **Phase 4B** | Add platform engineering and delivery maturity | Sustainable engineering operations and release management | CI/CD, IaC, environment promotion, security scanning, test environments, deployment standards, service catalog | Codebase/module stability, infra conventions | Delivery becomes repeatable, secure, and low-friction across services and platforms | **High** |

---

## Phase Summary by Focus Area

| Focus Area | Phase 1 | Phase 2 | Phase 3 | Phase 4 |
|---|---|---|---|---|
| Core betting engine | Build and stabilize | Integrate with channels | Govern and secure | Optimize and scale |
| Customer experience | Minimal/no UI | Customer web and BFF | Support and account controls | Personalization and advanced controls |
| Business operations | Minimal operational scripts/tools | Ops portal and admin backend | Approval workflows and audit | Advanced control automation |
| Reporting | Basic operational visibility | Reporting platform and read store | Compliance evidence and exports | Advanced analytics |
| Observability | Base telemetry | First-class platform dashboards | Audit and support diagnostics | Predictive monitoring |
| Security | Basic technical controls | Initial auth integration | Full IAM / RBAC / approvals | Advanced risk controls |
| Money movement | Wallet ledger and compensation | Channel visibility | Payments / treasury | Advanced reconciliation and optimization |

---

## Recommended Implementation Order

| Order | Workstream | Reason |
|---|---|---|
| 1 | Core betting transaction flow | This is the foundation everything else depends on |
| 2 | Idempotency, contract clarity, and diagnostics | Prevents future platform work from resting on unstable foundations |
| 3 | Customer BFF before customer web app | Keeps channel logic out of UI and protects service boundaries |
| 4 | Ops backend before ops portal | Ensures privileged workflows are modeled cleanly before UI work |
| 5 | Reporting read models before full report platform | Prevents direct reporting access to OLTP services |
| 6 | IAM/RBAC before advanced ops expansion | Avoids uncontrolled privileged access patterns |
| 7 | Support/investigation tools | Reduces operational pain once real usage starts |
| 8 | Payments, compliance, and risk | Important, but should sit on a stable transactional and operational base |
| 9 | Advanced analytics and platform engineering maturity | Highest leverage after system shape is stable |

---

## What Should Be Coded Now

| Category | Start Now | Defer |
|---|---|---|
| Core services | Yes | No |
| Saga reliability and compensation | Yes | No |
| Outbox, Debezium, Kafka flow hardening | Yes | No |
| Basic observability instrumentation | Yes | No |
| Customer web UX polish | No | Yes |
| Full ops portal | No | Yes |
| Full reporting platform | No | Yes |
| Advanced IAM and approvals | No | Yes |
| Fraud/risk engines | No | Yes |
| Data warehouse / ML analytics | No | Yes |

---

## Immediate Next Sprint Recommendations

| Sprint Focus | Concrete Items |
|---|---|
| Core reliability | Complete place-bet happy path, failure compensation, idempotency, retry handling |
| Event pipeline hardening | Verify outbox-to-Kafka path, connector health, replay/repair process |
| Traceability | Add `traceId`, `correlationId`, `ticketId`, `betId`, `accountId`, `raceId`, `poolId` consistently |
| Diagnostics | Build basic dashboards for service health, Kafka lag, outbox backlog, bet flow |
| Architecture alignment | Lock service boundaries, event contracts, naming, and dependency rules |

---

## Exit Criteria Per Major Phase

| Phase | Exit Criteria |
|---|---|
| Phase 1 | End-to-end betting and settlement flows work reliably with traceability and compensation |
| Phase 2 | Customer and operator platforms can use the core safely through dedicated backend layers |
| Phase 3 | Security, support, and compliance controls are formalized and auditable |
| Phase 4 | Platform is scalable, analytically mature, and operationally resilient |

---

## Notes
- This roadmap is intentionally **phased by architectural dependency**, not by UI desirability.
- The goal is to avoid building portals and reports on top of unstable transaction and event flows.
- Any new feature should be mapped to a phase before implementation begins.
