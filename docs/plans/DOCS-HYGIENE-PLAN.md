# DOCS-HYGIENE-PLAN

## Scope
This plan addresses `python3 scripts/lint_docs.py` failures only.

Baseline snapshot (2026-03-28):
- Total findings: `462`
- `trailing whitespace`: `442`
- `first line should be a Markdown heading`: `17`
- `file is empty`: `3`

## Categorized Backlog

### Category A: Whitespace normalization (highest volume)
- Problem: trailing whitespace in many legacy docs.
- Size: `442` findings.
- Representative hotspots:
  - `docs/services/POOL-SERVICE.md` (32)
  - `docs/services/SETTLEMENT-SERVICE.md` (27)
  - `docs/ai/zero_project_codex_prompts.md` (24)
  - `docs/adr/ADR-006-Bitmask-Selections.md` (24)
  - `docs/services/EVENT-SERVICE.md` (22)
  - `docs/services/COMMON-DOMAIN.md` (21)
  - `docs/schemas/SPEC-INDEX.md` (21)
  - `docs/TASKS.md` (21)
  - `docs/SPEC-INDEX.md` (21)
  - `docs/services/DIVIDEND-SERVICE.md` (20)

### Category B: Heading-first-line conformance
- Problem: file first line is not a Markdown heading.
- Size: `17` findings.
- Affected groups:
  - `docs/services/*` architecture/service docs
  - `docs/architecture/*` reference docs
  - `docs/design/*` shared architecture docs
  - `docs/adr/ADR-010-Message-Delivery-Guarantees.md`

### Category C: Empty documentation stubs
- Problem: empty files fail lint and create governance ambiguity.
- Size: `3` findings.
- Files:
  - `docs/skills/SK-ARCH-GUARD-001.md`
  - `docs/skills/SK-CHANGE-PLAN-001.md`
  - `docs/skills/SK-REF-PROTO-001.md`

## Priority Order
1. Category C (empty stubs)
2. Category B (heading-first-line)
3. Category A (whitespace normalization)

Rationale:
- C and B are structurally meaningful and low-churn.
- A is mostly mechanical and high-volume; best handled in controlled batches.

## Recommended First Cleanup Batch (only)
Batch ID: `DOCS-HYGIENE-BATCH-01`

Target files (20 findings total, tightly scoped):
1. `docs/skills/SK-ARCH-GUARD-001.md` (empty)
2. `docs/skills/SK-CHANGE-PLAN-001.md` (empty)
3. `docs/skills/SK-REF-PROTO-001.md` (empty)
4. `docs/architecture/topic-naming.md` (heading-first-line)
5. `docs/architecture/event-schema.md` (heading-first-line)

Planned actions in this batch:
- Add minimal non-empty placeholders to the 3 skill docs (title + TODO scope note).
- Add proper first-line Markdown heading to the 2 architecture docs.
- Do not perform broad whitespace cleanup in Batch-01.

Batch-01 acceptance:
- `python3 scripts/lint_docs.py` shows these 5 files no longer failing.
- No content-semantic rewrites beyond minimal lint conformance.

## Batch-01 Execution Notes (2026-03-28)
- Files cleaned:
  - `docs/skills/SK-ARCH-GUARD-001.md`
  - `docs/skills/SK-CHANGE-PLAN-001.md`
  - `docs/skills/SK-REF-PROTO-001.md`
  - `docs/architecture/topic-naming.md`
  - `docs/architecture/event-schema.md`
- Issue categories reduced:
  - Category C (`file is empty`): reduced from 3 to 0 for all planned files.
  - Category B (`first line should be a Markdown heading`): reduced by 2 for the planned files.
- Mechanical fixes applied:
  - Added minimal placeholder headings/TODO stubs for empty skill docs.
  - Added first-line Markdown headings to two architecture docs.
- Backlog intentionally left for later batches:
  - Category A trailing-whitespace backlog (high-volume, unchanged in Batch-01).
  - Remaining Category B heading-first-line findings outside Batch-01 target files.
- Newly discovered risk or ambiguity:
  - None; Batch-01 changes were mechanical and scoped exactly to planned files.

## DOCS-HYGIENE-BATCH-02
Batch goal: clear all remaining Category B (`first line should be a Markdown heading`) findings only.

Target files:
1. `docs/services/SETTLEMENT-SERVICE.md`
2. `docs/services/EVENT-SERVICE.md`
3. `docs/services/COMMON-DOMAIN.md`
4. `docs/services/WORKFLOW-ORCHESTRATOR-SERVICE.md`
5. `docs/services/DIVIDEND-SERVICE.md`
6. `docs/services/EVENT-INFO-SERVICE.md`
7. `docs/services/NOTIFICATION-SERVICE.md`
8. `docs/services/POOL-SERVICE.md`
9. `docs/services/WALLET-SERVICE.md`
10. `docs/adr/ADR-010-Message-Delivery-Guarantees.md`
11. `docs/architecture/Adr-relationship-diagram-mermaid.md`
12. `docs/design/services/WAGERING-SERVICE.md`
13. `docs/design/data/KAFKA-TOPICS-COMBINED.md`
14. `docs/design/architecture/CONTEXT-MAP.md`
15. `docs/design/shared/CONVENTIONS.md`

### Batch-02 Execution Notes (2026-03-28)
- Files cleaned: all 15 target files above.
- Mechanical fixes applied:
  - removed leading blank first line where file already had a valid heading below.
  - inserted/moved only minimal first-line Markdown heading in files where first line was non-heading text/comments.
  - no prose rewrite, no section restructuring, no trailing-whitespace cleanup.
- Category B reduction/result:
  - `first line should be a Markdown heading`: reduced from 15 to 0.
- Remaining backlog by category after Batch-02:
  - Category A (`trailing whitespace`): 442
  - Category B (`first line should be a Markdown heading`): 0
  - Category C (`file is empty`): 0
- Newly discovered risk or ambiguity:
  - None.

### Recommendation for DOCS-HYGIENE-BATCH-03
- Scope only Category A trailing-whitespace cleanup in the highest-volume hotspot files first:
  - `docs/services/POOL-SERVICE.md`
  - `docs/services/SETTLEMENT-SERVICE.md`
  - `docs/ai/zero_project_codex_prompts.md`
  - `docs/adr/ADR-006-Bitmask-Selections.md`
  - `docs/services/EVENT-SERVICE.md`
- Keep Batch-03 mechanical (whitespace-only) with no prose/content changes.

## DOCS-HYGIENE-BATCH-03
Batch goal: reduce Category A (`trailing whitespace`) in top hotspot files only.

Target files:
1. `docs/services/POOL-SERVICE.md`
2. `docs/services/SETTLEMENT-SERVICE.md`
3. `docs/ai/zero_project_codex_prompts.md`
4. `docs/adr/ADR-006-Bitmask-Selections.md`
5. `docs/services/EVENT-SERVICE.md`

### Batch-03 Execution Notes (2026-03-28)
- Files cleaned: all 5 target files above.
- Mechanical fixes applied:
  - removed trailing whitespace only.
  - no wording changes, no section reordering, no heading/content rewrites.
- Trailing-whitespace reduction achieved:
  - in target files: `126 -> 0` (`31 + 26 + 24 + 24 + 21` removed).
  - overall Category A backlog: `442 -> 316` (reduced by `126`).
- Remaining backlog by category after Batch-03:
  - Category A (`trailing whitespace`): 316
  - Category B (`first line should be a Markdown heading`): 0
  - Category C (`file is empty`): 0
- Newly discovered risk or ambiguity:
  - None.

### Recommendation for DOCS-HYGIENE-BATCH-04
- Continue Category A whitespace-only cleanup on next highest-signal files:
  - `docs/services/COMMON-DOMAIN.md`
  - `docs/schemas/SPEC-INDEX.md`
  - `docs/TASKS.md`
  - `docs/SPEC-INDEX.md`
  - `docs/services/DIVIDEND-SERVICE.md`
- Keep Batch-04 mechanical and file-scoped (no prose/content changes).

## DOCS-HYGIENE-BATCH-04
Batch goal: continue Category A (`trailing whitespace`) reduction in next hotspot files only.

Target files:
1. `docs/services/COMMON-DOMAIN.md`
2. `docs/schemas/SPEC-INDEX.md`
3. `docs/TASKS.md`
4. `docs/SPEC-INDEX.md`
5. `docs/services/DIVIDEND-SERVICE.md`

### Batch-04 Execution Notes (2026-03-28)
- Files cleaned: all 5 target files above.
- Mechanical fixes applied:
  - removed trailing whitespace only.
  - no wording/content rewrites, no section reordering, no heading changes.
- Trailing-whitespace reduction achieved:
  - in target files: `102 -> 0` (`20 + 21 + 21 + 21 + 19` removed).
  - overall Category A backlog: `316 -> 214` (reduced by `102`).
- Remaining backlog by category after Batch-04:
  - Category A (`trailing whitespace`): 214
  - Category B (`first line should be a Markdown heading`): 0
  - Category C (`file is empty`): 0
- Newly discovered risk or ambiguity:
  - None.

### Recommendation for DOCS-HYGIENE-BATCH-05
- Continue Category A whitespace-only cleanup on highest remaining hotspot files:
  - `docs/design/context-map-tactical.md`
  - `docs/design/shared/prompts/PROMPTS.md`
  - `docs/design/domain/usecases/UC-003-PublishResult.md`
  - `docs/design/domain/usecases/UC-002-CloseRace.md`
  - `docs/SPEC-FLOW.md`
- Keep Batch-05 mechanical and file-scoped (no prose/content changes).

## DOCS-HYGIENE-BATCH-05
Batch goal: continue Category A (`trailing whitespace`) reduction in next hotspot files only.

Target files:
1. `docs/design/context-map-tactical.md`
2. `docs/design/shared/prompts/PROMPTS.md`
3. `docs/design/domain/usecases/UC-003-PublishResult.md`
4. `docs/design/domain/usecases/UC-002-CloseRace.md`
5. `docs/SPEC-FLOW.md`

### Batch-05 Execution Notes (2026-03-28)
- Files cleaned: all 5 target files above.
- Mechanical fixes applied:
  - removed trailing whitespace only.
  - no wording/content rewrites, no section reordering, no heading changes.
- Trailing-whitespace reduction achieved:
  - in target files: `78 -> 0` (`17 + 16 + 15 + 15 + 15` removed).
  - overall Category A backlog: `214 -> 136` (reduced by `78`).
- Remaining backlog by category after Batch-05:
  - Category A (`trailing whitespace`): 136
  - Category B (`first line should be a Markdown heading`): 0
  - Category C (`file is empty`): 0
- Newly discovered risk or ambiguity:
  - None.

### Recommendation for DOCS-HYGIENE-BATCH-06
- Continue Category A whitespace-only cleanup on highest remaining hotspot files:
  - `docs/architecture/DATA-MODELS.md`
  - `docs/SHIELDS.md`
  - `docs/design/domain/rules/bet-rules.md`
  - `docs/design/domain/usecases/UC-008-AmendRaceResult.md`
  - `docs/design/domain/usecases/UC-007-HandleRaceCancellation.md`
- Keep Batch-06 mechanical and file-scoped (no prose/content changes).

## Docs-Hygiene Closeout (2026-03-29)
- Closeout trigger:
  - successful repository-wide trailing-whitespace cleanup script run.
- Script status:
  - `scripts/trim_md_trailing_ws.sh` is present under `scripts/` and used as the canonical mechanical cleaner/checker.
- Current lint status:
  - `python3 scripts/lint_docs.py`: PASS
  - Category A (`trailing whitespace`): 0
  - Category B (`first line should be a Markdown heading`): 0
  - Category C (`file is empty`): 0
- Ongoing lightweight guard:
  - `git ls-files '*.md' | xargs scripts/trim_md_trailing_ws.sh --check`
  - `python3 scripts/lint_docs.py`
- Operating mode:
  - docs hygiene is now in maintenance mode.
  - future work should be regression-prevention checks, not new cleanup batches unless regressions reappear.
