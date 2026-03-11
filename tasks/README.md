# Task Workspace

## Purpose
This directory holds bounded implementation slices for Codex-driven execution.

## Naming
- Use zero-padded numeric prefixes: `001-...`, `002-...`
- Keep one slice per file
- Prefer small, reviewable tasks over broad epics

## Required Task Sections
Each task file should include:

1. Goal
2. Scope
3. Source of truth
4. Deliverables
5. Verification
6. Stop conditions

## Execution
Run tasks sequentially with:

```bash
scripts/run_tasks.sh
```

Run a single task with:

```bash
scripts/run_tasks.sh tasks/001-int001-happy-path.md
```
