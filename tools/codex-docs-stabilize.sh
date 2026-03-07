#!/usr/bin/env bash
set -euo pipefail

# codex-docs-stabilize.sh
#
# Runs the Zero docs stabilization PR plan sequentially using Codex CLI.
# Creates one commit per PR step on a single branch.
#
# Usage:
#   ./codex-docs-stabilize.sh /path/to/zero-system
#
# Optional env vars:
#   CODEX_MODEL=gpt-5-codex
#   CODEX_SANDBOX=workspace-write        # read-only | workspace-write | danger-full-access
#   CODEX_APPROVAL=never                 # untrusted | on-request | never
#   BRANCH_NAME=docs/spec-governance-stabilization
#
# References:
#   Codex CLI flags and codex exec: developers.openai.com/codex/cli/reference/  (see citations in chat)

REPO_DIR="${1:-}"
if [[ -z "$REPO_DIR" ]]; then
  echo "Usage: $0 /path/to/zero-system"
  exit 1
fi

CODEX_MODEL="${CODEX_MODEL:-gpt-5-codex}"
CODEX_SANDBOX="${CODEX_SANDBOX:-workspace-write}"
CODEX_APPROVAL="${CODEX_APPROVAL:-never}"
BRANCH_NAME="${BRANCH_NAME:-docs/spec-governance-stabilization2}"

cd "$REPO_DIR"

require_cmd() {
  command -v "$1" >/dev/null 2>&1 || { echo "Missing required command: $1"; exit 1; }
}

require_clean_git() {
  if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    echo "ERROR: Not a git repository: $REPO_DIR"
    exit 1
  fi
  if [[ -n "$(git status --porcelain)" ]]; then
    echo "ERROR: Working tree is not clean. Commit/stash changes first."
    git status --porcelain
    exit 1
  fi
}

run_codex_step() {
  local step="$1"
  local commit_msg="$2"
  local prompt="$3"

  echo
  echo "=============================="
  echo "Running $step"
  echo "Commit: $commit_msg"
  echo "=============================="

  local out_dir="docs/reviews/_codex_runs"
  mkdir -p "$out_dir"
  local out_file="$out_dir/${step}.last_message.txt"

  # Run Codex non-interactively in this repo.
  # -C sets working directory, -s sandbox policy, -a approvals policy, -m model override.
  # --output-last-message writes assistant summary to file for auditing.
  codex exec \
    --cd "$REPO_DIR" \
    --sandbox "$CODEX_SANDBOX" \
    --ask-for-approval "$CODEX_APPROVAL" \
    --model "$CODEX_MODEL" \
    --output-last-message "$out_file" \
    "$prompt"

  # If Codex made changes, commit them with the PR commit title.
  if [[ -n "$(git status --porcelain)" ]]; then
    git add -A
    git commit -m "$commit_msg"
  else
    echo "WARN: No changes detected for $step; skipping commit."
  fi
}

main() {
  require_cmd codex
  require_cmd git

  require_clean_git

  echo "Creating branch: $BRANCH_NAME"
  git checkout -b "$BRANCH_NAME"

  # PR-1
  run_codex_step "PR-1" "docs: define canonical contract governance chain" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-1 ONLY: Lock canonical governance chain.

Edits allowed: documentation files only.
Do NOT change application code.

Files to edit:
- docs/CONVENTIONS.md
- docs/contracts/events/README.md
- README_AI.md
- README.md (only if it references contract location ambiguously)

Requirements:
1) Add a section defining the canonical specification chain:
   ADRs → Event Catalog → Proto/OpenAPI → Service Specs → Runtime Docs
2) Define topic naming standard:
   {context}.{entity}.{event-action}.v{major}
3) State: all integration topics MUST be versioned; no non-versioned topics may be active in event-catalog.yaml
4) Define "Policy (normative)" vs "Derived (descriptive)" docs and the precedence rule.

Acceptance criteria:
- No file in repo defines an alternative topic format.
- README_AI and CONVENTIONS are consistent and non-contradictory.

After edits:
- Ensure links referenced in these docs point to existing files/paths.
PROMPT
)"

  require_clean_git || true  # branch now has commits; allow dirty check after each step via commit.

  # PR-2
  run_codex_step "PR-2" "docs: normalize and complete event contract catalog" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-2 ONLY: Normalize and complete the event contract catalog.

Edits allowed: documentation files only.

Files to edit:
- docs/contracts/events/event-catalog.yaml
- docs/contracts/events/README.md

Requirements:
1) Update each catalog entry to include required metadata fields:
   - topic
   - version
   - owner
   - producer
   - consumers
   - compatibility (allowed: backward|forward|full|none)
   - lifecycle (allowed: draft|active|deprecated|retired)
   - visibility (allowed: internal|external)
   - deprecated_since (optional)
   - replaced_by (optional)
2) Convert or remove non-versioned topics:
   - No unversioned topic may remain lifecycle=active
   - For legacy topics: mark deprecated and set replaced_by to the versioned topic
3) Reconcile coverage:
   - Catalog must cover all ACTIVE event payload definitions.
   - Prefer proto as authority; if docs/schemas/events JSON exists, explicitly mark whether those are derived and ensure catalog coverage rules are clear.
4) Add a "Migration Appendix" to the README describing legacy topic replacements.

Acceptance criteria:
- Zero active topics without .vN
- Every active event has compatibility+lifecycle+owner set
- README clearly defines allowed values and governance rules
PROMPT
)"

  # PR-3
  run_codex_step "PR-3" "docs: consolidate canonical event envelope policy" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-3 ONLY: Unify event envelope strategy.

Edits allowed: documentation files only.

Files to edit:
- docs/contracts/events/README.md
- common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
- common-proto/src/main/proto/com/zero/events/common/v1/EventMetadata.proto
- docs/services/COMMON-DOMAIN.md
- docs/contracts/events/event-catalog.yaml (only if needed to reference canonical envelope)

Requirements:
1) Decide and declare ONE canonical envelope model (recommend proto-first if repo claims protobuf authoritative).
2) Mark the non-canonical envelope as DEPRECATED:
   - Add a banner at top
   - Move to docs/archive/ ONLY if safe and does not break links (otherwise keep in place with DEPRECATED banner)
3) Remove schemaRef as "required" in the canonical documentation if the project no longer uses schemaRef validation.
4) Ensure event catalog references the canonical envelope policy location.

Acceptance criteria:
- Exactly one envelope is canonical and referenced consistently.
- No contradictory envelope guidance remains.
PROMPT
)"

  # PR-4
  run_codex_step "PR-4" "docs: align system design with OpenAPI contracts" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-4 ONLY: Align system-level design docs with OpenAPI.

Edits allowed: documentation files only.

Files to edit:
- docs/architecture/SYSTEM-DESIGN.md (if you rename, update all references)
- docs/services/EVENT-INFO-SERVICE.md
- docs/specs/openapi/* (ONLY if needed to fix obvious doc-only mismatch; prefer updating SYSTEM-DESIGN)

Requirements:
1) Remove/avoid hardcoding REST paths in SYSTEM-DESIGN that conflict with OpenAPI.
2) Replace with references to canonical OpenAPI files under docs/specs/openapi/.
3) For Event Info:
   - If GraphQL/SSE is MVP: add minimal contract artifacts under docs/contracts/graphql/ and docs/contracts/streaming/
   - If not MVP: mark GraphQL/SSE as planned and ensure service doc and OpenAPI do not contradict.
4) Update any cross-links if you move/rename files.

Acceptance criteria:
- SYSTEM-DESIGN contains no endpoint paths that contradict OpenAPI.
- Event Info outputs are unambiguous (current vs planned).
PROMPT
)"

  # PR-5
  run_codex_step "PR-5" "docs: add missing service specs for module coverage" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-5 ONLY: Fill module-to-service-doc coverage gaps and fix broken service cross-links.

Edits allowed: documentation files only.

Read:
- root pom.xml to identify modules
- docs/services/* to identify gaps

Create missing service docs if modules exist without docs:
- docs/services/SALE-TERMINAL-SERVICE.md
- docs/services/ONLINE-SALE-SERVICE.md
Also ensure WAGERING service spec exists at a canonical path (create or fix references).

Each service doc must include:
## Responsibility
## Owned Aggregates
## Consumed Events (link to event catalog entries)
## Produced Events (link to event catalog entries)
## APIs (link to OpenAPI)
## Dependencies
## Saga Participation
## Data Ownership

Fix cross-links:
- Any file referencing missing docs (e.g., settlement referencing wagering doc) must be corrected.

Acceptance criteria:
- Every *-service module in pom.xml has a corresponding docs/services/* doc
- No broken links remain within docs/services
PROMPT
)"

  # PR-6
  run_codex_step "PR-6" "docs: consolidate root governance and onboarding" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-6 ONLY: Consolidate repo-root governance docs and remove overlap.

Edits allowed: documentation files only.

Files to edit (if present):
- README.md
- CONTRIBUTING.md or CONTRIBUTION.md
- README_AI.md
- AGENTS.md
- SKILL.md / SKILLS.md (only if needed to fix navigation)

Requirements:
1) Define responsibilities clearly:
   - README: overview + quickstart + where docs live
   - CONTRIBUTING: contribution workflow + doc governance
   - README_AI: Codex/AI workflow only
   - AGENTS: roles/ownership only
2) Remove duplicated policy content and stale pointers.
3) Ensure a linear onboarding path works:
   README → CONTRIBUTING → docs/README → (architecture/contracts/services)

Acceptance criteria:
- No root file links to missing docs/paths.
- Root docs do not contradict docs/CONVENTIONS.md and contracts README.
PROMPT
)"

  # PR-7
  run_codex_step "PR-7" "docs: fix internal links and path consistency" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-7 ONLY: Fix broken links and path/case consistency across docs.

Edits allowed: documentation files only.

Targets:
- docs/README.md
- docs/TOC.md (if exists)
- docs/architecture/**
- docs/services/**
- docs/contracts/**

Requirements:
1) Fix incorrect relative paths (avoid "docs/docs/..." style mistakes).
2) Fix case mismatches.
3) Replace references to missing docs (e.g., BET-RULES.md, EVENT-SCHEMA.md) with canonical existing targets, or create minimal stubs if truly required (docs-only).
4) If a doc is obsolete, add DEPRECATED banner and move to docs/archive/ (only if safe).

Acceptance criteria:
- All internal links resolve (best-effort; ensure at least the ones touched are correct).
PROMPT
)"

  # PR-8
  run_codex_step "PR-8" "docs: sync ADR index and archive stale gap analysis" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-8 ONLY: ADR governance synchronization.

Edits allowed: documentation files only.

Files:
- docs/adr/ADR-index.md
- docs/adr/adr_gap_analysis.md (or similarly named)

Requirements:
1) Ensure ADR-index lists all ADR files present (including ADR-018 if it exists).
2) If adr_gap_analysis is stale/contradictory:
   - Add DEPRECATED banner
   - Move to docs/archive/ or docs/reviews/ with a dated filename, OR rewrite as historical note (docs-only)

Acceptance criteria:
- ADR-index matches ADR files on disk.
- No ADR governance doc claims missing ADRs that exist.
PROMPT
)"

  # PR-9
  run_codex_step "PR-9" "docs: align runtime guide with docker-compose ports" "$(cat <<'PROMPT'
You are the Zero Documentation Steward.

Perform PR-9 ONLY: Align runtime/deployment docs with docker-compose ports.

Edits allowed: documentation files only.

Files to edit:
- docs/deployment/docker-demo.md (or equivalent)
- docker-compose.yml is read-only reference (do NOT change compose)

Requirements:
1) Correct any documented port mismatches (e.g., dividend 8083 vs 8086).
2) Add a note: "Runtime port source of truth: docker-compose.yml"
3) Ensure any endpoint examples match the canonical OpenAPI base paths.

Acceptance criteria:
- Documented ports match docker-compose mappings.
PROMPT
)"

  echo
  echo "All steps executed. Branch: $BRANCH_NAME"
  echo "Review commits, then push and open PRs (or split into PRs as desired)."
}

main "$@"
