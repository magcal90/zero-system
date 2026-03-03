# Zero Project Spec Governance Gap Plan

## 1) Executive Summary
- Documentation is not yet a coherent “single truth” for a completed betting platform; topic naming, envelope format, and API contracts conflict across key docs.
- The highest-risk gap is event contract governance: the event catalog is treated as canonical but is incomplete and inconsistent with topic naming references elsewhere.
- Topic naming is split between versioned (`*.v1`) and non-versioned (`bet.placed`, `settlement.completed`) forms, creating contract ambiguity and integration risk.
- Envelope strategy is contradictory: one JSON envelope requires `schemaRef`, another uses different fields, while broader docs claim protobuf-first.
- Service-spec coverage is incomplete for modules listed in root `pom.xml` (notably `sale-terminal-service`, `online-sale-service`), and some cross-links reference missing files.
- OpenAPI specs and system-level design are misaligned on API paths and interaction style, especially for Event Info (claimed GraphQL/SSE vs documented REST only).
- ADR governance has drift: `ADR-index.md` and `adr_gap_analysis.md` disagree on ADR maturity and next steps.
- Runtime docs contain port mismatches (e.g., `dividend` documented at `8083` but composed at `8086`).
- Root governance docs overlap and contain stale pointers, increasing onboarding friction for both humans and AI tooling.
- Recommended first wave: lock canonical chain + topic standard + envelope policy, then repair catalog coverage, links, and module coverage before further feature work.

## 2) Findings Table (Prioritized)

| Severity | Finding | Evidence (file + lines) | Impact | Proposed resolution |
|---|---|---|---|---|
| High | Topic naming standard conflicts across governance docs | `docs/contracts/events/event-catalog.yaml:5-74`, `docs/architecture/kafka-topics-schema.md:27-45`, `docs/CONVENTIONS.md:27-30` | Teams cannot reliably choose topic names; contract/test drift is likely | Adopt one naming policy (versioned topics) in ADR + conventions; mark legacy names deprecated with migration map |
| High | Canonical event catalog is incomplete and under-specified | `docs/contracts/events/README.md:16-21`, `docs/contracts/events/event-catalog.yaml:1-74`, schema inventory mismatch (`docs/schemas/events/` vs catalog) | Producers/consumers may rely on undocumented events; weak compatibility governance | Expand catalog to full coverage and required metadata (owner, version, compatibility, lifecycle, visibility) |
| High | Service documentation coverage does not match module topology | `pom.xml:42-59`, missing docs under `docs/services/`, broken link from `docs/services/SETTLEMENT-SERVICE.md:132` | Missing bounded-context specs block safe implementation and reviews | Add missing service specs and fix cross-links; enforce module→service-doc parity |
| High | Envelope strategy contradiction (protobuf-first vs JSON/schemaRef envelopes) | `docs/services/COMMON-DOMAIN.md:57-59`, `docs/schemas/event-envelope.schema.json:8-18`, `docs/schemas/events/event-envelope.json:6-20` | Integration contracts ambiguous; validation behavior unclear | Declare ONE canonical envelope; deprecate the other envelope file(s); remove `schemaRef` requirement if not used |
| Medium | API documentation drift between system design and OpenAPI | `docs/architecture/SYSTEM-DESIGN.md:132-138`, `docs/specs/openapi/wagering-service.openapi.yaml:8-94`, `docs/services/EVENT-INFO-SERVICE.md:13`, `docs/specs/openapi/event-info-service.openapi.yaml:8-58` | Teams build against different interfaces | Align SYSTEM-DESIGN to OpenAPI (or vice versa); split REST vs GraphQL/SSE artifacts explicitly |
| Medium | ADR governance drift and stale planning narrative | `docs/adr/ADR-index.md` vs present ADR files; `docs/adr/adr_gap_analysis.md` statements contradict current ADR set | Governance trust degrades | Update ADR index; archive or rewrite stale gap analysis under `docs/reviews/` |
| Medium | Runtime docs do not match compose ports | `docs/deployment/docker-demo.md:28-33`, `docker-compose.yml:152` | Broken local onboarding | Update runtime docs to reflect compose; treat compose as runtime truth |
| Medium | Broken/missing references in root/docs navigation | root docs and `docs/README.md`, `docs/TOC.md` linking to missing/old paths | Onboarding friction | Fix links and normalize paths; add link-check CI |
| Medium | Architecture docs include stale relative paths and missing artifacts | `docs/architecture/ARCHITECTURE.md`, `docs/architecture/DATA-MODELS.md` referencing missing files | Readers cannot trace architecture end-to-end | Repair paths/case; replace missing references with canonical targets |
| Low | Root docs overlap without clear hierarchy | `README.md`, `README_AI.md`, `AGENTS.md`, `CONTRIBUTING.md` overlap | Repetitive/conflicting guidance | Define root-doc responsibilities + cross-link policy; reduce duplicated policy text |
| Low | “Completed system” messaging weakened by unresolved decisions living in specs | `docs/architecture/SYSTEM-DESIGN.md:191-195`, `docs/services/POOL-SERVICE.md:139-143` | Maturity is misread | Move unresolved items to `docs/CONSIDERATIONS.md` and keep service specs normative |

## 3) Canonical Source-of-Truth Proposal

### Authoritative chain
**ADRs (policy) → Contracts (event catalog + OpenAPI) → Schemas (proto/OpenAPI) → Service specs → Runtime docs**

### Policy vs derived docs
- **Policy (normative):**
  - `docs/adr/*.md`
  - `docs/CONVENTIONS.md`
  - `docs/contracts/events/event-catalog.yaml`
  - `docs/specs/openapi/*.openapi.yaml`
  - `common-proto/**` (event payload authority)
- **Derived/reference (non-normative):**
  - `docs/architecture/**` summaries
  - run/how-to docs under `docs/deployment/**`
  - any JSON schemas under `docs/schemas/**` (if retained) must be explicitly marked *derived*

### Topic naming standard (explicit)
- Use: `{context}.{entity}.{event-action}.v{major}`
- All integration topics must be versioned; no non-versioned production topics in the canonical catalog.
- Legacy non-versioned topics are listed in a migration appendix with `deprecated_since` and `replaced_by`.

### Catalog field governance (allowed values)
- `lifecycle`: `draft | active | deprecated | retired`
- `compatibility`: `backward | forward | full | none`
- `visibility`: `internal | external`

### API path/versioning standard
- REST: `/api/v1/...` is authoritative in OpenAPI.
- Optional GraphQL/SSE must be documented as separate artifacts under `docs/contracts/graphql/` and `docs/contracts/streaming/`.
- System design docs must link to contracts rather than re-declare divergent paths.

## 4) Target Documentation Structure (Proposed)

- Root (`/`): onboarding + contribution control plane
  - `README.md` (project overview + quickstart)
  - `CONTRIBUTING.md` (workflow and contribution policy)
  - `README_AI.md` (AI-specific contribution flow)
  - `AGENTS.md` (roles/RACI, ownership)
- `/docs/architecture`: system-level intent, context, trade-offs (non-normative)
- `/docs/contracts`: interface contract governance
  - `events/` (catalog + lifecycle metadata + topic governance doc)
  - `openapi/` (per-service OpenAPI specs)
  - optional `graphql/` and `streaming/`
- `/docs/services`: bounded-context/service specifications aligned to modules
- `/docs/adr`: decision records and index
- `/docs/reviews`: audits, gap analyses, remediation plans
- `/docs/deployment`: runtime/deployment/runbooks
- `/docs/archive`: deprecated or superseded documents retained for traceability

## 5) Merge / Move / Delete Recommendations

### Safety rule
Prefer **DEPRECATED banner + move to `docs/archive/`** over deletion unless the file is clearly duplicated and misleading.

### A) Merge candidates
- `docs/architecture/kafka-topics-schema.md` + any event-topic mapping doc → `docs/contracts/events/topic-governance.md`
  - Rationale: topic policy must live adjacent to the catalog.

### B) Move/rename candidates
- Normalize casing and location:
  - `docs/architecture/SYSTEM-DESIGN.md` → `docs/architecture/system-design.md`
  - `docs/deployment/docker-demo.md` stays in deployment but ensure references match
- Move `.tmp` or scratch docs:
  - Any `*.tmp` under `docs/services/` → `docs/archive/` (or delete only if confirmed unused)

### C) Delete/deprecate candidates
- Deprecate/Archive: `docs/adr/adr_gap_analysis.md` (replace with dated review in `docs/reviews/`)
- Deprecate one envelope JSON file after canonical decision:
  - Either `docs/schemas/event-envelope.schema.json` or `docs/schemas/events/event-envelope.json` (keep one canonical)

## 6) Step-by-step Remediation Plan (Prioritized)

### Step 1: Lock canonical contract policy
- Objective: stop further drift by defining one authoritative chain and naming policy.
- Files to edit:
  - `docs/CONVENTIONS.md`
  - `docs/contracts/events/README.md`
  - `README_AI.md`
- Specific edits:
  - Add explicit “normative vs derived” sections.
  - Define topic format `{context}.{entity}.{event-action}.v{major}`.
  - Declare “OpenAPI + proto + catalogs are the contracts; system design is descriptive.”
- Acceptance criteria:
  - Policy docs contain no alternative naming formats.
  - All three files reference the same canonical chain.
- Suggested PR: `docs: define canonical contract governance chain`

### Step 2: Complete and upgrade event catalog metadata
- Objective: make `event-catalog.yaml` complete and machine-checkable.
- Files to edit:
  - `docs/contracts/events/event-catalog.yaml`
  - `docs/contracts/events/README.md`
- Specific edits:
  - Add missing events for all active event payloads (prefer proto as inventory; if JSON retained, reconcile explicitly).
  - Add required fields: `version`, `owner`, `compatibility`, `lifecycle`, `visibility`, `deprecated_since`, `replaced_by`.
  - Add a migration appendix for legacy non-versioned topics.
- Acceptance criteria:
  - No unversioned topic remains `active`.
  - Catalog includes explicit lifecycle and compatibility per event.
- Suggested PR: `docs: normalize and complete event contract catalog`

### Step 3: Unify envelope strategy
- Objective: resolve protobuf vs JSON envelope contradictions.
- Files to edit:
  - `docs/contracts/events/README.md`
  - `docs/schemas/event-envelope.schema.json`
  - `docs/schemas/events/event-envelope.json`
  - `docs/services/COMMON-DOMAIN.md`
- Specific edits:
  - Choose canonical envelope (recommend: proto-first).
  - Mark the other envelope file as DEPRECATED and move to `docs/archive/` if appropriate.
  - Remove mandatory `schemaRef` from canonical envelope if not used in runtime validation.
- Acceptance criteria:
  - Exactly one envelope model is canonical and referenced by catalog and docs.
- Suggested PR: `docs: consolidate canonical event envelope policy`

### Step 4: Align OpenAPI with system-level design
- Objective: remove API path and interface contradictions.
- Files to edit:
  - `docs/architecture/system-design.md` (after rename)
  - `docs/services/EVENT-INFO-SERVICE.md`
- Specific edits:
  - Replace divergent examples with references to OpenAPI paths.
  - For Event Info: either add GraphQL/SSE contract docs (minimal) or mark them planned/not in MVP.
- Acceptance criteria:
  - SYSTEM-DESIGN contains no endpoint paths that contradict OpenAPI.
- Suggested PR: `docs: align system design with OpenAPI contracts`

### Step 5: Fill module-to-service-doc coverage
- Objective: ensure each service module has a corresponding service spec.
- Files to create/edit:
  - Create `docs/services/SALE-TERMINAL-SERVICE.md`
  - Create `docs/services/ONLINE-SALE-SERVICE.md`
  - Ensure canonical wagering spec exists and references are correct
- Acceptance criteria:
  - Every `*-service` module in `pom.xml` has a `docs/services/*` spec.
- Suggested PR: `docs: add missing service specs for module coverage`

### Step 6: Root doc consolidation and onboarding flow
- Objective: remove overlap and stale pointers in root docs.
- Files to edit:
  - `README.md`, `CONTRIBUTING.md`, `README_AI.md`, `AGENTS.md`
- Acceptance criteria:
  - One linear onboarding path works: `README.md → CONTRIBUTING.md → docs/README.md`.
- Suggested PR: `docs: consolidate root governance and onboarding`

### Step 7: Broken-link and path correction pass
- Objective: make internal references resolvable.
- Files to edit:
  - `docs/architecture/**`, `docs/services/**`, `docs/README.md`, `docs/TOC.md`
- Acceptance criteria:
  - Zero broken local links (via link checker).
- Suggested PR: `docs: fix internal links and path consistency`

### Step 8: ADR synchronization
- Objective: make ADR index consistent with ADR files.
- Files to edit:
  - `docs/adr/ADR-index.md`
  - Deprecate/archive `docs/adr/adr_gap_analysis.md` into `docs/reviews/` or `docs/archive/`
- Acceptance criteria:
  - ADR index matches filesystem; no doc claims missing ADRs that exist.
- Suggested PR: `docs: sync ADR index and retire stale gap analysis`

### Step 9: Runtime port/path alignment
- Objective: ensure deployment docs match the running stack.
- Files to edit:
  - `docs/deployment/docker-demo.md`
- Acceptance criteria:
  - Documented ports match `docker-compose.yml`.
- Suggested PR: `docs: align runtime guide with compose ports`

## 7) Optional Automation Checks (Proposed)
- `docs-check:event-catalog-coverage`: verify every active event payload has a catalog entry (inventory source: proto; JSON optional derived).
- `docs-check:module-service-spec-coverage`: parse `pom.xml` modules and require corresponding `docs/services/*` docs.
- `docs-check:markdown-links`: fail CI on broken relative links.
- `docs-check:port-consistency`: verify docs port table matches `docker-compose.yml`.
- `docs-check:adr-index-sync`: ensure ADR index matches `docs/adr/ADR-*.md`.