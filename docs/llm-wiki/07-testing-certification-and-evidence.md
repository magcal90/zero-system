# Testing, Certification, And Evidence

## What The Test Strategy Must Prove

The project cannot rely on passing checks that bypass the real business path.
Testing must increasingly prove:

- actual data flowing end to end
- every in-scope bet type
- wallet debit and credit reconciliation
- payout and refund outcomes
- projection freshness
- settlement and saga completion

## Proof Layers

Use separate layers intentionally:

- unit tests for local logic
- integration and contract tests for service interfaces
- runtime proof scripts for cross-service behavior
- finance/evidence artifacts for trustable certification

Starting sources:

- `docs/tests/TEST-STRATEGY.md`
- `docs/deployment/HORSE-RACING-MVP-EVIDENCE-CHECKLIST.md`
- `docs/deployment/MVP2-READINESS-099.md`
- `docs/tests/e2e-bettype-canonical-fixtures.json`
- `docs/contracts/finance-truth-report.schema.json`

## Derived Evidence

Generated reports under `docs/generated/` can support certification and release
review, but they are evidence artifacts, not normative product truth.

## Current Direction

Fast PR checks should stay fast. The full bet-type end-to-end matrix belongs in
on-demand or release-oriented assurance unless later policy changes.
