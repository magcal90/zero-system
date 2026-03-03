# ADR Guide

## Purpose
`docs/adr/` stores Architecture Decision Records for Zero System.
Each ADR captures one significant architectural or cross-cutting decision.

## File Naming
- Pattern: `ADR-XXX-<short-title>.md`
- Example: `ADR-010-Message-Delivery-Guarantees.md`
- Live ADR filenames must match `ADR-###-*.md`.
- Drafts and variants must be stored under `docs/adr/drafts/`.

## Minimum ADR Sections
1. Title (`# ADR-XXX: ...`)
2. Status (`Accepted`, `Proposed`, `Deprecated`, `Superseded`)
3. Context
4. Decision
5. Consequences
6. Alternatives Considered
7. Related ADRs

## Update Rules
- Update `docs/adr/ADR-index.md` when adding/changing ADR status.
- Keep references to topic/versioning consistent with ADR-010.
- If an ADR is superseded, keep the old file and mark status clearly.

## Template
```markdown
# ADR-XXX: Title

**Status:** Proposed
**Date:** YYYY-MM-DD

## Context
...

## Decision
...

## Consequences
...

## Alternatives Considered
...

## Related ADRs
- ADR-000
```
