# Autonomous Task Runner

Use this workflow when Codex should execute bounded repository tasks sequentially.

## Inputs
- `README_AI.md`
- `.codex/bootstrap.md`
- `docs/ai/codex-continuous-slice-runner-prompt.md`
- a task file from `tasks/`

## Execution Rules
- Process one task at a time.
- Restate the task before changing files.
- Keep the change bounded to the current task scope.
- Run verification after each task.
- Stop on the documented stop conditions.
- Do not auto-commit unless explicitly instructed.

## Default Verification
```bash
tools/verify-docs.sh
scripts/run_contract_tests.sh
```

## Optional Diagnostics
If a task touches Kafka, outbox, or workflow runtime behavior, run the debugging scripts in `scripts/` before moving to the next task.
