# Module Gradecard (Type-Aware) - 2026-04-21

## Rubric Variants
- `domain-core` / `usecase`: weighted on domain purity, invariants, ports, and test depth.
- `api` / `boot`: weighted on delivery thinness, runtime readiness, and contract parity.
- `persistence-adapter` / `messaging-adapter`: weighted on adapter contracts, failure semantics, and governance checks.
- `infra/platform/tests/docs`: weighted on reuse value, enforcement coverage, and operability.

## Outcome
Type-aware rescoring avoids penalizing domain modules for intentionally lacking runtime-surface criteria.

## Notable Deltas vs flat rubric
- Domain modules: generally adjusted upward for boundary purity and invariants.
- API/boot modules: unchanged to slightly higher where strict runtime/readiness evidence exists.
- Adapter modules: unchanged where contract/resiliency tests already exist; higher when newly added in ARC-COMP-004/005.

## Priority Backlog
1. Increase wallet/pool persistence-adapter contract depth with additional conflict/retry scenarios.
2. Expand domain-core property/invariant test packs in non-core contexts (event, notification, dividend).
3. Maintain ownership-linked SLO mapping as new runtime checks are introduced.
