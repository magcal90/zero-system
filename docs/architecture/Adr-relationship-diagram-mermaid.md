# ADR Relationship Diagram (Mermaid)

%% Zero Project ADR Relationship Diagram (Mermaid)
%% Suitable for embedding in GitHub Markdown

graph TD
subgraph Foundational_Layer[Foundational Layer]
A000[ADR-000: Microservices & Events]
A001[ADR-001: Events & Outbox]
A004B[ADR-004B: Database per Service]
A007[ADR-007: gRPC Contracts]
A010[ADR-010: Message Delivery Guarantees]
end

subgraph Domain_Layer[Domain Layer]
A002[ADR-002: Idempotency]
A004[ADR-004: Roll Bet Orchestration]
A005[ADR-005: Retail vs Online]
A006[ADR-006: Bitmask Selections]
A009[ADR-009: Pool Authoritative State]
end

subgraph Interface_Layer[Interface Layer]
A011[ADR-011: API Gateway]
A013[ADR-013: Security & Access Control]
end

subgraph Operational_Layer[Operational Layer]
A012[ADR-012: Observability]
A014[ADR-014: Resilience & Error Handling]
A015[ADR-015: Config & Deployment]
end

subgraph Compliance_Layer[Compliance Layer]
A016[ADR-016: Testing & Certification]
A017[ADR-017: Compliance & Audit]
end

%% Layer relationships
Foundational_Layer --> Domain_Layer
Domain_Layer --> Interface_Layer
Interface_Layer --> Operational_Layer
Operational_Layer --> Compliance_Layer

%% Cross dependencies
A001 --> A010
A004B --> A001
A004 --> A014
A011 --> A013
A012 --> A017
A016 --> A017

classDef layer fill:#222,color:#fff,stroke:#888,stroke-width:1px;
class Foundational_Layer,Domain_Layer,Interface_Layer,Operational_Layer,Compliance_Layer layer;
