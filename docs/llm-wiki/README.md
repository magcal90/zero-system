# Zero LLM Wiki

## Purpose

This directory is the synthesis layer for Zero Project.

It exists to help humans and coding agents answer cross-cutting questions
without rediscovering the repository from scratch every time. It summarizes
how the system fits together, points back to canonical source documents, and
records the current understanding of architecture, rules, runtime flows,
testing, and active risks.

## Authority Model

The LLM wiki is descriptive, not normative.

Use this hierarchy:

1. Canonical source docs:
   - `docs/GOVERNANCE.md`
   - `docs/adr/`
   - `docs/rules/`
   - `docs/contracts/events/`
   - `docs/specs/openapi/`
   - `docs/schemas/`
   - `docs/test-vectors/`
2. Operational and planning docs:
   - `docs/deployment/`
   - `docs/devops/`
   - `docs/plans/`
3. This wiki:
   - `docs/llm-wiki/`
4. Derived/generated material:
   - `docs/generated/`

If a wiki page conflicts with a canonical source, the canonical source wins and
the wiki must be updated.

## How To Use It

Start with:

1. [index.md](index.md)
2. [00-project-overview.md](00-project-overview.md)
3. The topic page that matches the current question

Use the wiki to orient yourself, then follow its canonical-source links before
changing behavior, contracts, or architecture.

## Maintenance Rules

- Keep pages concise and synthesis-oriented.
- Link to canonical docs instead of copying large blocks from them.
- Update the wiki when a change alters:
  - domain truth
  - architecture boundaries
  - service responsibilities
  - runtime flow assumptions
  - event contracts
  - testing/certification meaning
  - active project plans or major risks
- Record meaningful wiki updates in [log.md](log.md).
- Do not treat `docs/generated/` as source-of-truth input unless a page clearly
  identifies the artifact as derived evidence.

## Page Map

- [00-project-overview.md](00-project-overview.md)
- [01-domain-and-business-truth.md](01-domain-and-business-truth.md)
- [02-architecture-and-bounded-contexts.md](02-architecture-and-bounded-contexts.md)
- [03-service-map.md](03-service-map.md)
- [04-core-runtime-flows.md](04-core-runtime-flows.md)
- [05-events-contracts-and-consistency.md](05-events-contracts-and-consistency.md)
- [06-data-model-and-persistence-truth.md](06-data-model-and-persistence-truth.md)
- [07-testing-certification-and-evidence.md](07-testing-certification-and-evidence.md)
- [08-operations-observability-and-readiness.md](08-operations-observability-and-readiness.md)
- [09-current-plans-risks-and-open-decisions.md](09-current-plans-risks-and-open-decisions.md)
- [10-documentation-reorganization-recommendations.md](10-documentation-reorganization-recommendations.md)
- [glossary.md](glossary.md)
- [domain/dividend-calculation.md](domain/dividend-calculation.md)
- [domain/settlement.md](domain/settlement.md)
