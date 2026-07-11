# Current Plans, Risks, And Open Decisions

## Active Plans

Primary active planning references:

- `docs/plans/ENGINEERING-DEBT-COMPLEXITY-6W-PLAN.md`
- `docs/plans/service-modularization-and-event-strategy-plan.md`
- `docs/plans/service-modularization-execution-plan.md`
- `docs/plans/SPRING-BOOT-4-MIGRATION-PLAN.md`
- `docs/plans/DOCS-HYGIENE-PLAN.md`

## Current High-Value Themes

1. Correctness over superficial green checks
2. Runtime stability over unnecessary abstraction
3. Service-boundary cleanup without abandoning event-driven architecture
4. Better evidence for finance/reporting trust
5. Documentation that makes system truth faster to retrieve

## Open Decisions Worth Tracking

- Which service/module doc tree becomes definitively canonical after cleanup
- How far the remaining Notification/Integration modularization goes before architecture freeze
- Which proof artifacts become merge-time versus release-time gates
- Whether additional wiki linting should become a repository script

## Risk Statement

The biggest systemic risk is not missing documentation. It is fragmented
documentation creating false confidence: a reader finds a plausible doc,
builds from it, and accidentally reinforces stale or incomplete system truth.
