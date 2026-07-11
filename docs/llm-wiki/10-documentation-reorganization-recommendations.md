# Documentation Reorganization Recommendations

## Goal

Reduce retrieval ambiguity without destabilizing the existing documentation base.

## Recommendation 1: Keep One Canonical Service Spec Tree

Today both areas are active:

- `docs/services/`
- `docs/design/services/`

Recommended direction:

- keep `docs/services/<service>/overview.md` as the canonical service-spec path,
  matching `docs/GOVERNANCE.md`
- treat `docs/design/services/` as supporting design notes unless a deliberate
  migration makes it canonical later
- update any contradictory pages during a focused cleanup pass

This baseline is now explicit through:

- `docs/services/README.md`
- `docs/design/services/README.md`
- `docs/GOVERNANCE.md`
- `AGENTS.md`

## Recommendation 2: Make Architecture Layers Explicit

Use:

- `docs/adr/` for decisions
- `docs/architecture/` for current platform/system architecture
- `docs/design/architecture/` for supporting design artifacts and diagrams

The wiki should continue to summarize across them, but the folders themselves
should state their purpose clearly.

## Recommendation 3: Mark Generated Material As Derived

`docs/generated/` should remain easy to find, but it should be consistently
described as generated or evidentiary rather than normative. Add that note to
future generated indexes or overview files where practical.

## Recommendation 4: Use The Wiki As The Orientation Layer

`docs/README.md` and `docs/TOC.md` should route new readers toward:

1. governance
2. the LLM wiki
3. canonical docs relevant to the task

That will be more useful than growing the TOC into a giant file list.

## Recommendation 5: Defer Large Moves Until The Cleanup Slice

Do not batch-move dozens of docs in the same change as the wiki bootstrap. A
follow-up reorganization should:

1. inventory overlaps
2. classify canonical versus descriptive pages
3. replace true duplicates with redirect stubs if needed
4. update links and verification scripts

## Suggested Next Documentation Slice

The next cleanup pass after this alignment should focus on:

- identifying direct content contradictions between canonical service overviews
  and supporting design briefs
- replacing only true duplicates with redirect stubs where practical
- aligning stale supporting docs to the modularization plan where they could
  mislead implementation

The path ownership problem is now addressed. The first content-drift pass has
also normalized the clearest contradictions around:

- selective gRPC for immediate internal decisions versus durable Kafka facts
- Dividend/Resulting moving toward `settlement-service`

The remaining problem is deeper per-service duplication, not headline
architecture inconsistency.

## Redirect-Stub Decision For This Pass

No top-level service brief or `docs/design/services/` file was converted into a
redirect stub in this pass. They still contain enough distinct operational,
historical, or implementation detail to retain for now.

The canonical overview files were strengthened instead, so the next cleanup pass
can judge duplication against a better reference point rather than deleting docs
prematurely.

## Status After This Pass

Settled:

- the LLM wiki exists as the orientation layer
- canonical service specs are the overview files under `docs/services/<service>/`
- service/design doc path ownership is explicit
- the clearest sync-vs-async and Dividend/Resulting target-state contradictions
  have been corrected
- canonical overview pages now carry enough boundary context to guide retrieval

Intentionally deferred:

- deeper per-service duplication cleanup
- non-canonical historical diagrams/plans that mention retired standalone
  Dividend as past context
- redirect stubs for supporting docs that remain materially useful

Navigation integrity now has a small repository check:

- `python3 scripts/check_docs_navigation_consistency.py`
