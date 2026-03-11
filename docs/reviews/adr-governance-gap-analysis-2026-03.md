# ADR Governance Gap Analysis (2026-03)

## Status
Reviewed and archived.

## Summary

The historical ADR gap analysis previously stored in [`docs/adr/adr_gap_analysis.md`](../adr/adr_gap_analysis.md) is no longer authoritative.

Why it was retired:
- it described ADR coverage only through ADR-010
- it treated ADR-011 through ADR-017 as missing future work even though those ADRs now exist
- it no longer matched the ADR index or the current ADR set on disk

## Current position

- The canonical ADR inventory is [`docs/adr/ADR-index.md`](../adr/ADR-index.md).
- Live ADR files under [`docs/adr/`](../adr/README.md) are the source of truth for status and content.
- Broader documentation/governance remediation is tracked in [`docs/reviews/spec-governance-gap-plan.md`](./spec-governance-gap-plan.md).

## Follow-up rule

Future ADR gap analyses should be written under `docs/reviews/` with a review date and should not be kept under `docs/adr/` as if they were active architecture records.
