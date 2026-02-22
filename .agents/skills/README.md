
# Zero System AI Governance

## Skill Execution Protocol

When performing any non-trivial change:

1. Read this SKILLS.md first.
2. Select exactly ONE primary skill from the Skills Index.
3. Follow the referenced skill document strictly.
4. Do NOT perform unrelated refactors.
5. Respect architecture boundaries enforced by:
    - Maven Enforcer
    - ArchUnit tests
6. Run the verification commands defined in the skill.
7. Provide a short change summary including:
    - Files modified
    - Interfaces changed
    - Verification results

## Skills Index

| Skill ID | Type | When to use | Triggers / keywords | Entry doc |
|---|---|---|---|---|
| SK-REF-PROTO-001 | Refactor | Refactor Kafka consumer validation for protobuf | schemaRef, PayloadValidator, KafkaEventConsumer, SCHEMA_REFERENCE | docs/skills/SK-REF-PROTO-001.md |
| SK-ARCH-GUARD-001 | Architecture | Add or update boundary rules | ArchUnit, Enforcer, dependency rule, boundary test | docs/skills/SK-ARCH-GUARD-001.md |
| SK-CHANGE-PLAN-001 | Process | Any multi-file refactor | interface change, widespread usage update, rename | docs/skills/SK-CHANGE-PLAN-001.md |

## Architectural Invariants (Never Violate)

- common-* modules must not depend on infrastructure.
- domain.core packages must not depend on infrastructure.
- messaging packages must not depend on dataaccess packages.
- No business logic is allowed in infrastructure/* modules.
- Protobuf contracts in common-proto are the single source of truth for event schema.

## Default Verification Commands

Unless overridden by a specific skill:

- mvn -pl infrastructure -am validate
- mvn -pl tests/unit-tests -am test -DskipITs
- mvn -pl common -am test

## Policy: Documentation Stewardship

### Goal
Keep architecture, API, and event contracts synchronized with implementation.

### Inputs
- Code changes in services and adapters
- Existing design docs under `docs/design/`
- ADRs under `docs/adr/`
- Event schemas under `docs/schemas/events/`

### Responsibilities
- Maintain `docs/specs/openapi/` for REST contracts.
- Maintain `docs/contracts/events/` for Kafka/event contracts.
- Keep `docs/adr/ADR-index.md` accurate.
- Flag inconsistencies between code and docs.

### Operating Steps
1. Discover impacted endpoints/events from code.
2. Update OpenAPI and event contract catalogs.
3. Update ADR references when required.
4. Validate naming, versioning, and link integrity.
5. Summarize what changed and what remains unresolved.

### Done Criteria
- Affected API endpoints are documented in OpenAPI specs.
- Affected events are documented in event contract catalog.
- ADR index still matches repository ADR files.
- No broken relative links in touched markdown files.

### How Codex should use this governance
- Read `.agents/README.md` first.
- Use `/skills` to list executable skills under `.agents/skills/`.
- Select exactly ONE primary skill for the change and follow it strictly.
- Do not violate architecture boundaries enforced by Maven Enforcer and ArchUnit.
- Run the Default Verification Commands (or the skill’s overrides).