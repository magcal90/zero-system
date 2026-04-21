# Task ARC-COMP-012: Module-Type-Aware Rescoring

## Status
Completed.

## Goal
Re-score module architecture/completeness with module-type-aware rubric for fairer assessment.

## Scope
- Define rubric variants for domain/usecase, api/boot, adapters, infra, and test modules.
- Recompute scorecard using latest repo state and evidence.
- Publish score deltas and prioritized follow-up backlog.

## Changes Applied
- Added type-aware rescoring artifact with rubric variants and prioritized backlog:
  - `docs/generated/module-grade-type-aware-2026-04-21.md`

## Acceptance Criteria
- Updated scorecard published with transparent rubric and deltas.
- Domain modules are no longer penalized for lacking runtime-surface criteria by design.
- Next-cycle improvement backlog is explicit and actionable.

## Verification
- `python3 scripts/generate_annotations_docs.py --check`
- `./scripts/verify-docs.sh HEAD~1`
