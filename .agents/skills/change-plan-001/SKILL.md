---
name: change-plan-001
description: Execute a structured multi-file refactor or interface change using a deterministic change plan.
---

## Scope

- Any change impacting multiple modules
- Interface signature changes
- Cross-service refactors
- Renaming or restructuring affecting many files

## Do Not

- Do not perform opportunistic refactors.
- Do not expand scope beyond stated objective.
- Do not mix unrelated cleanup changes.
- Do not violate architecture boundaries.

## Procedure

1. Identify impacted files using search.
2. List:
    - Interfaces changed
    - Call sites impacted
    - Tests requiring updates
3. Apply changes systematically:
    - Update interface
    - Update implementations
    - Update call sites
    - Update tests
4. Remove dead code or unused constants.
5. Re-run build and resolve compilation errors incrementally.
6. Summarize:
    - Files modified
    - Interfaces changed
    - Behavioral impact

## Verification

Follow Default Verification Commands from `.agents/README.md`.

Additionally:
- Ensure no unintended files were modified.
- Confirm architecture tests still pass.