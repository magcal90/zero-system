# Common Taxonomy Alignment (Transitional)

## Purpose
This note records the low-risk SB4-011 alignment between the Spring Boot 4 blueprint taxonomy and the current repository layout, without high-churn module moves.

## Blueprint Target Taxonomy
- `common-domain`
- `common-events`
- `common-api`
- `common-security`
- `common-test-fixtures`

## Current Modules and Transitional Mapping
| Current module | Transitional target mapping | SB4-011 decision |
|---|---|---|
| `common/common-domain` | `common-domain` (plus temporary event envelope overlap) | Keep as-is, document overlap |
| `common/common-api` | future split candidates: `common-events` / `common-api` / `common-security` | Defer physical split |
| `common/common-persistence-adapter` | shared data/infrastructure concern (outside target taxonomy) | Keep as-is, defer redesign |
| `common-proto` | contract/schema support alongside common taxonomy | Keep as-is, defer ownership remap |

## Deferred High-Churn Work
- Creating and adopting new `common-events`, `common-api`, `common-security`, and `common-test-fixtures` modules.
- Moving Java packages/classes from `com.zero.common.*` to new module namespaces.
- Renaming existing artifacts (`common-api`, `common-persistence-adapter`) and rewriting consumers.

## Guardrails Until Physical Alignment
- Do not introduce new broad cross-cutting runtime logic into `common-domain`.
- Prefer new platform/runtime cross-cutting wiring in `platform/*` starters, not in `common/*`.
- Treat `common/*` as stable during SB4 migration slices unless a slice explicitly approves high-churn refactoring.
