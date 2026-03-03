# Zero Project Documentation Stabilization -- Executable PR Plan

**Purpose:** A commit-by-commit execution checklist Codex can follow
safely.\
**Constraint:** Documentation-only changes. No application code
modifications.

------------------------------------------------------------------------

# Execution Model

Each PR must:

-   Touch only the files listed.
-   Include a clear commit title (provided below).
-   Pass acceptance criteria before proceeding to the next PR.
-   Avoid mixing unrelated cleanups.
-   Prefer deprecation + archive over deletion unless explicitly safe.

Order is mandatory. Do not skip steps.

------------------------------------------------------------------------

# PR-1 --- Lock Canonical Governance Chain

## Commit Title

`docs: define canonical contract governance chain`

## Objective

Freeze one authoritative specification chain and topic naming policy to
prevent further drift.

## Files To Edit

-   `docs/CONVENTIONS.md`
-   `docs/contracts/events/README.md`
-   `README_AI.md`
-   `README.md` (if it references contract location ambiguously)

## Required Edits

1.  Add explicit section:

```{=html}
<!-- -->
```
    ## Canonical Specification Chain
    ADRs → Event Catalog → Proto/OpenAPI → Service Specs → Runtime Docs

2.  Add topic naming standard:

```{=html}
<!-- -->
```
    {context}.{entity}.{event-action}.v{major}

3.  State:
    -   All integration topics MUST be versioned.
    -   No non-versioned topics may exist in `event-catalog.yaml` as
        active.
4.  Define:
    -   Policy docs are normative.
    -   Architecture docs are descriptive.

## Acceptance Criteria

-   No document in the repo defines an alternative topic naming format.
-   All governance docs reference the same canonical chain wording.
-   No contradictions remain between README_AI and CONVENTIONS.

------------------------------------------------------------------------

# PR-2 --- Normalize and Complete Event Catalog

## Commit Title

`docs: normalize and complete event contract catalog`

## Objective

Make `event-catalog.yaml` fully authoritative and machine-checkable.

## Files To Edit

-   `docs/contracts/events/event-catalog.yaml`
-   `docs/contracts/events/README.md`

## Required Edits

Add required metadata fields to every entry:

``` yaml
topic:
version:
owner:
producer:
consumers:
compatibility: backward|forward|full|none
lifecycle: draft|active|deprecated|retired
visibility: internal|external
deprecated_since:
replaced_by:
```

-   Remove or convert all non-versioned topics.
-   Ensure all active event payload definitions are represented.
-   Add a "Migration Appendix" section at bottom of catalog README.

## Acceptance Criteria

-   Zero active topics without `.vN`.
-   Every active event payload has a catalog entry.
-   Every catalog entry includes compatibility + lifecycle fields.

------------------------------------------------------------------------

# PR-3 --- Unify Event Envelope Strategy

## Commit Title

`docs: consolidate canonical event envelope policy`

## Objective

Resolve protobuf vs JSON envelope contradictions.

## Files To Edit

-   `docs/contracts/events/README.md`
-   `docs/schemas/event-envelope.schema.json`
-   `docs/schemas/events/event-envelope.json`
-   `docs/services/COMMON-DOMAIN.md`

## Required Edits

1.  Declare ONE canonical envelope model.
2.  Mark the alternative envelope file as DEPRECATED.
3.  Update event-catalog to reference canonical envelope.

## Acceptance Criteria

-   Exactly one envelope is marked canonical.
-   All references across docs point to the same envelope.
-   No conflicting validation description remains.

------------------------------------------------------------------------

# PR-4 --- Align SYSTEM-DESIGN with OpenAPI

## Commit Title

`docs: align system design with OpenAPI contracts`

## Objective

Eliminate API path contradictions.

## Files To Edit

-   `docs/architecture/system-design.md`
-   `docs/services/EVENT-INFO-SERVICE.md`

## Required Edits

-   Remove hardcoded REST paths in SYSTEM-DESIGN.
-   Replace with reference to OpenAPI contracts.
-   Clarify Event Info REST vs GraphQL/SSE status.

## Acceptance Criteria

-   No API path in SYSTEM-DESIGN contradicts OpenAPI.
-   Event Info interaction style is unambiguous.

------------------------------------------------------------------------

# PR-5 --- Fill Service Spec Coverage Gaps

## Commit Title

`docs: add missing service specs for module coverage`

## Objective

Ensure documentation coverage matches module topology.

## Files To Create

-   `docs/services/SALE-TERMINAL-SERVICE.md`
-   `docs/services/ONLINE-SALE-SERVICE.md`

## Required Content Template

    ## Responsibility
    ## Owned Aggregates
    ## Consumed Events
    ## Produced Events
    ## APIs (link to OpenAPI)
    ## Dependencies
    ## Saga Participation
    ## Data Ownership

## Acceptance Criteria

-   Every `*-service` module in `pom.xml` has a matching service doc.
-   No broken cross-links remain.

------------------------------------------------------------------------

# PR-6 --- Consolidate Root Governance Docs

## Commit Title

`docs: consolidate root governance and onboarding`

## Objective

Remove overlap and stale navigation at repo root.

## Files To Edit

-   `README.md`
-   `CONTRIBUTING.md`
-   `README_AI.md`
-   `AGENTS.md`

## Acceptance Criteria

-   A new contributor can follow:
    `README → CONTRIBUTING → docs/README → architecture/contracts/services`
-   No root doc contradicts policy docs.

------------------------------------------------------------------------

# PR-7 --- Broken Link and Path Hygiene Pass

## Commit Title

`docs: fix internal links and path consistency`

## Acceptance Criteria

-   Zero broken local markdown links.
-   No reference to missing artifacts remains.

------------------------------------------------------------------------

# PR-8 --- ADR Synchronization

## Commit Title

`docs: sync ADR index and archive stale gap analysis`

## Acceptance Criteria

-   ADR index matches actual ADR files.
-   No doc claims missing ADRs that exist.

------------------------------------------------------------------------

# PR-9 --- Runtime Port Alignment

## Commit Title

`docs: align runtime guide with docker-compose ports`

## Acceptance Criteria

-   All documented ports match compose.
-   No mismatch remains.

------------------------------------------------------------------------

# Completion Rule

Do not proceed with new feature implementation until PR-1 through PR-5
are merged.
