# Task 108: Demo One-Click Observability Stack

## Status
Completed (2026-03-26).

## Implementation Notes
- Added one-click observability wrapper: `scripts/run_demo_observability_stack.sh`.
- Supports bounded snapshot output for demo/evidence capture.

## Goal
Provide one-command startup for demo observability views (containers, topics, connectors, DB snapshots, key API views).

## Scope
1. Consolidate existing presentation/debug scripts into a one-click wrapper.
2. Add bounded runtime mode for capture-friendly evidence output.
3. Document presenter workflow and fallback checks.

## Acceptance
1. One command brings up consistent demo observability view.
2. Output contains required MVP storytelling checkpoints.
3. Script supports bounded capture mode for CI/evidence.

## Regression Gate
- `./scripts/mvp_presentation_view.sh`
- `./scripts/debug_system.sh --int001`
- `./scripts/check_event_pipeline.sh --int001`
