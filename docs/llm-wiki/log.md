# Zero LLM Wiki Log

## [2026-05-12] bootstrap | LLM wiki foundation

- Created the project synthesis layer under `docs/llm-wiki/`.
- Added orientation, architecture, flow, proofing, operations, and planning pages.
- Added a documentation reorganization recommendation page instead of moving
  large doc trees immediately.

## [2026-05-12] cleanup | Canonical service-doc path alignment

- Added explicit readme files for `docs/services/` and `docs/design/services/`.
- Clarified that canonical service specs live at
  `docs/services/<service>/overview.md`.
- Updated governance, agent ownership, docs navigation, and the wiki's service
  map/reorganization guidance to match that rule.

## [2026-05-12] cleanup | Service-doc content drift alignment

- Clarified that current Kafka mutation paths and planned gRPC decision paths
  can coexist under the modularization plan.
- Updated Wallet, Pool, and Wagering supporting docs to avoid describing the
  old async-only stance as the final target.
- Marked standalone Dividend documentation as current-topology material while
  pointing to the target `resulting-module` direction inside Settlement.

## [2026-05-12] cleanup | Canonical overview hardening

- Strengthened service overview pages so they read as real canonical entry
  points instead of placeholders.
- Added ownership boundaries, target-state notes, and stronger links back to
  the modularization plan for Wagering, Wallet, Pool, Settlement, Event Info,
  Notification, Orchestrator, Event, and Dividend documentation.
- Refreshed documentation navigation to surface both the canonical service index
  and the LLM wiki service map.

## [2026-05-12] cleanup | Diagram and generated-doc alignment

- Updated key architecture/service diagrams to state when they describe current
  standalone Dividend topology versus the target resulting-module direction.
- Removed the old implication that logging/monitoring is a business microservice
  in the primary dependency diagram.
- Added `docs/generated/README.md` so generated/evidence artifacts are clearly
  marked as derived rather than canonical.
- Tightened wiki cross-links to finance truth, generated-artifact semantics, and
  evidence-oriented reading paths.

## [2026-05-12] cleanup | Documentation navigation check

- Added `scripts/check_docs_navigation_consistency.py`.
- The check ensures canonical service overviews stay indexed, wiki pages remain
  reachable from the wiki index, and `docs/generated/README.md` stays present.

## [2026-05-20] modularization | Execution plan and guardrails

- Added `docs/plans/service-modularization-execution-plan.md` with current
  topology inventory, migration slice status, deferred runtime moves, and next
  code-migration gates.
- Added ArchUnit guardrails for Pool/Settlement separation, Settlement access to
  standalone Dividend internals, Event Info read-side boundaries, Notification
  boundaries, and Orchestrator persistence isolation.

## [2026-05-20] modularization | Settlement resulting foundation

- Added Settlement-side `ResultingDeclarationService`.
- Settlement can now calculate dividends from pool snapshots and race results,
  then publish `DividendDeclared` through its own declaration/outbox path when
  `zero.settlement.resulting.publisher-enabled=true`.
- The compatibility flag defaults to false so standalone Dividend remains the
  runtime publisher until cutover proof is ready.

## [2026-05-21] modularization | Settlement resulting inputs

- Added Settlement-owned persistence for resulting inputs: pool snapshots, race
  results, and declaration markers.
- Added Settlement consumers for pool snapshots and published race results.
- Added `ResultingCoordinationService` so Settlement can handle either input
  arrival order and declare once both inputs are present.
- `DividendDeclared` publication remains gated by
  `zero.settlement.resulting.publisher-enabled`.

## [2026-05-31] modularization | Settlement resulting runtime proof

- Verified passive mode end to end with standalone Dividend active and
  Settlement resulting publication disabled.
- Verified isolated cutover mode end to end with standalone Dividend disabled
  and Settlement publishing `betting.dividend.declared.v1` through its outbox.
- Confirmed the unchanged `zero.dividend.evt.v1` topic continues to drive
  Settlement processing and creates two bet settlement records for INT-001.
- Corrected Compose wiring so
  `ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED` is configured on
  `settlement-service`.

## [2026-05-31] modularization | Settlement official dividend read API

- Added the existing `GET /api/v1/dividends/races/{raceId}` response contract
  under Settlement.
- Switched Race Portal's official-dividend source from standalone Dividend to
  Settlement.
- Verified Race Portal returns official WIN dividend `1.00` with its dividend
  source marked available while standalone Dividend is disabled.

## [2026-05-31] modularization | Settlement resulting runtime default

- Enabled Settlement resulting publication by default in Compose.
- Moved standalone Dividend behind the explicit `legacy-dividend` Compose
  profile.
- Removed standalone Dividend from normal INT-001, showcase, randomized,
  readiness-image, LGTM-readiness, and metrics-smoke runtime requirements.
- Kept the passive standalone-Dividend regression mode available through
  explicit environment flags.
- Verified both default cutover and explicit legacy passive INT-001 runtime
  paths.

## [2026-05-31] modularization | Settlement dividend read persistence

- Replaced the temporary in-memory Settlement dividend repository with a
  Settlement-owned JPA adapter and `settlement_declared_dividend` table.
- Preserved the official-dividend HTTP response contract.
- Verified default INT-001 without standalone Dividend.
- Verified the same official dividend remains queryable after recreating the
  Settlement container against the same Postgres volume.

## [2026-06-04] modularization | Standalone Dividend reference inventory

- Inventoried remaining standalone Dividend references.
- Confirmed `dividend-domain-core` is still a transitional calculation library
  used by Settlement and must move before physical source deletion.
- Corrected the Race Portal Java fallback official-dividend URL from standalone
  Dividend to Settlement.

## [2026-06-04] modularization | Settlement-owned dividend calculation core

- Moved a behavior-preserving copy of the dividend calculation core into
  Settlement domain core under `com.zero.settlement.domain.core.resulting`.
- Switched Settlement resulting code to the Settlement-owned calculator package.
- Removed Settlement use-case dependency on `dividend-domain-core`.
- Kept the standalone Dividend source tree for a later physical removal slice.

## [2026-06-04] modularization | Standalone Dividend removal

- Removed the old standalone `dividend-service` deployable, source modules,
  OpenAPI spec, Debezium connector, CI workflow, and passive-mode runtime
  scripts.
- Settlement is now the current owner of resulting/dividend calculation,
  declared-dividend persistence, and the official dividend read endpoint.
- The canonical `zero.dividend.evt.v1` topic and `DividendDeclared` contract
  remain unchanged; the producer is now `settlement-service`.
- Verified INT-001 and the Settlement resulting cutover proof without a running
  `dividend-service` container.
