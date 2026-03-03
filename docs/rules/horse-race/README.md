# Horse Race Betting Game Rules (Extracted for Zero Project)

Source: `docs/external/rulebooks/horse-race-betting-game-rules.pdf` (effective 3 Jun 2025)

This folder contains **derived, developer-friendly** summaries and rule primitives to drive:
- Domain modelling (DDD aggregates, value objects, policies)
- Spec-Driven Development (OpenAPI + event contracts + YAML schemas)
- Test case generation (golden vectors for settlement/resulting)

> The PDF remains the authoritative legal rulebook; these Markdown files are *derived* and should be kept in sync with the PDF.

## Index
- `00-glossary.md`
- `01-core-rules-summary.md`
- `10-bet-types/` (A1..A16)
- `20-bet-methods-combinations.md` (box/banker/system combination counts)
- `30-settlement-rule-primitives.md`
- `40-domain-design-notes.md`
- `50-traceability-template.md`

## Bet-Type Header Rollout TODO
All `10-bet-types/*.md` files must include:
- `Source:`
- `RuleSetVersion:`
- `Status: EXTRACTED | VERIFIED | NORMALIZED`

Header applied in this pass:
- `a1-win-betting.md`
- `a5-place-forecast-betting.md`

Pending header rollout:
- `a2-place-betting.md`
- `a3-evens-and-odds-betting.md`
- `a4-forecast-betting.md`
- `a6-tierce-betting.md`
- `a7-trio-betting.md`
- `a8-quartet-betting.md`
- `a9-quadro-betting.md`
- `a10-double-betting.md`
- `a11-double-forecast-betting.md`
- `a12-double-trio-betting.md`
- `a13-triple-trio-betting.md`
- `a14-six-up-betting.md`
- `a15-all-up-betting.md`
- `a16-roll-betting.md`
