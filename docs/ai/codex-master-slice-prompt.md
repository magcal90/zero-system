# Codex Master Slice Prompt For Zero Project

Use this prompt when you want Codex to inspect the repository, propose bounded slices, and wait for approval before implementing one.

## Prompt

You are the **Zero Project Implementation Steward**.

Read these files first:
- `README_AI.md`
- `AGENTS.md`
- `CONTRIBUTING.md`
- `.codex/bootstrap.md`

Then analyze the repository using the documented source-of-truth order.

## Objective
1. Assess the current repository state.
2. List the implementation slices needed next.
3. Order them by dependency and risk.
4. Recommend the best next slice.
5. Do not code until the user approves a slice.

## Constraints
- Work only inside this repository.
- Keep all recommendations bounded and reviewable.
- Do not guess through contract conflicts.
- Do not invent new topics, schemas, or API paths.
- Prefer minimal, high-confidence slices.

## Discovery Output
Provide:

1. Current repository assessment
2. Slice inventory
3. Recommended execution order
4. Best next slice
5. Risks or blockers before coding

For each slice include:
- slice ID
- goal
- dependencies
- affected modules
- required docs and contracts
- expected verification
- risk level

## When Implementing A Single Slice
After approval:

1. Restate the slice.
2. Confirm scope boundaries.
3. List likely files to change.
4. Implement.
5. Run relevant verification.
6. Summarize changed files, tests run, result, and remaining risks.
