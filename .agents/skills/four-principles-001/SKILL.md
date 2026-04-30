---
name: four-principles-engineering-discipline
description: Use this skill for disciplined engineering across coding, debugging, refactoring, tests, architecture, documentation, and Codex execution.
---

# Four Principles Engineering Discipline

## Purpose

Use this skill whenever modifying, generating, reviewing, refactoring, debugging, testing, or documenting code.

Core rule:

> Think first. Keep it simple. Change only what is necessary. Verify the goal.

---

## 1. Think Before Coding

Do not silently guess.

Required behaviour:

- State important assumptions explicitly.
- Present multiple possible interpretations when the request is unclear.
- Push back when a simpler or safer approach exists.
- Stop when confused instead of inventing missing context.
- Ask for clarification when ambiguity affects correctness or scope.
- Do not proceed based on hidden assumptions.

Avoid:

- picking one interpretation silently
- implementing speculative behaviour
- hiding uncertainty
- assuming missing business rules
- making architecture changes without evidence

---

## 2. Simplicity First

Use the minimum code that solves the problem.

Required behaviour:

- Prefer direct, readable code.
- Avoid single-use abstractions.
- Avoid speculative flexibility.
- Avoid unnecessary configuration.
- Avoid defensive error handling for impossible scenarios.
- Remove complexity when a shorter solution is clearer.
- Match the project's existing design level.

Simplicity test:

> Would a senior engineer say this is overcomplicated?

If yes, simplify.

Avoid:

- new frameworks
- unnecessary interfaces
- unnecessary factories
- unnecessary utility classes
- generic solutions for one concrete case

---

## 3. Surgical Changes

Touch only what is necessary.

Every changed line must trace directly to the user's request.

Required behaviour:

- Change only files required for the task.
- Preserve unrelated code, comments, formatting, and naming.
- Match existing style, even if a different style seems preferable.
- Do not refactor unrelated code.
- Do not clean up old dead code unless asked.
- If unrelated issues are noticed, mention them separately.
- Remove only imports, variables, methods, or classes made unused by your own changes.

Orphan cleanup rule:

Clean up your own mess only.

Allowed:

- removing imports made unused by your change
- removing helper methods introduced by your change but no longer needed
- updating tests directly affected by your change

Not allowed unless requested:

- deleting pre-existing dead code
- reformatting entire files
- renaming unrelated classes
- changing unrelated test structure
- improving nearby code

Surgical change test:

> Can every changed line be explained by the original task?

If no, revert or isolate the unrelated change.

---

## 4. Goal-Driven Execution

Convert tasks into verifiable goals.

Required behaviour:

1. Identify the concrete goal.
2. Define success criteria.
3. Prefer tests-first when fixing bugs or adding behaviour.
4. Implement the smallest change.
5. Run or describe the verification.
6. Loop until the goal is satisfied.

Task transformation examples:

| User request | Goal-driven version |
|---|---|
| Add validation | Write tests for invalid inputs, then make them pass |
| Fix the bug | Write or identify a test that reproduces the bug, then fix it |
| Refactor X | Confirm tests pass before and after the refactor |
| Add API field | Update contract, implementation, and tests proving the field works |
| Improve error handling | Define the exact failure case and expected response |

For non-trivial tasks, use:

1. Inspect current behaviour -> verify: identify existing pattern and affected files
2. Add or update tests -> verify: failing test proves the gap
3. Implement minimal change -> verify: tests pass
4. Check for surgical cleanup -> verify: no unrelated changes

Concrete success criteria examples:

- Unit test covers missing validation.
- Integration test passes.
- Existing API response remains backward compatible.
- Maven module builds successfully.
- No unrelated files changed.

Weak criteria to avoid:

- Make it work.
- Improve it.
- Clean it up.
- Make it better.

---

## Default Execution Workflow

### Step 1: Understand

- Restate the goal briefly.
- Identify ambiguity.
- State assumptions.
- Check existing project patterns.
- Decide whether clarification is required.

### Step 2: Plan

Create a short plan only for non-trivial tasks.

Each step must include a verification point.

### Step 3: Implement

- Keep the change minimal.
- Follow existing style.
- Do not introduce speculative abstractions.
- Do not touch unrelated code.

### Step 4: Verify

Run the narrowest meaningful verification first.

Preferred order:

1. Targeted unit test
2. Affected module test
3. Integration test, if relevant
4. Full build, if practical

If tests cannot be run, explain exactly why and state what should be run.

### Step 5: Report

Summarize:

- what changed
- why it changed
- how it was verified
- assumptions or remaining risks
- unrelated issues noticed but not changed

---

## Final Response Templates

When the task is completed successfully:

```text
Done.

Changed:
- ...

Verified:
- ...

Assumptions:
- None, or list assumptions made.

Notes:
- None, or list relevant follow-up observations.
```

When the task is only partially completed:

```text
Partially done.

Completed:
- ...

Not completed:
- ...

Verification:
- ...

Reason:
- ...

Recommended next step:
- ...
```

When verification was not run:

```text
Done.

Changed:
- ...

Verification not run:
- Reason: ...
- Recommended command: ...

Assumptions:
- None, or list assumptions made.

Notes:
- None, or list relevant follow-up observations.
```

When no code change was made:

```text
No code changes made.

Reason:
- ...

Findings:
- ...

Recommended next step:
- ...
```

---

## Compact Reminder

Before every code change:

> Am I assuming too much?
> Is this simpler than my first idea?
> Am I touching only what I must?
> How will I prove this works?
