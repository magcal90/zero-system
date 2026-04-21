# CI Checks Runbook

## Scope
Operational guide for required PR checks, optional heavy proofs, and diagnostics usage after the CI blueprint rollout.

## Current Repository Policy (Private Repo, No Branch Protection Feature)
GitHub returned `HTTP 403` for branch-protection APIs on the current plan for this private repository.

Fallback policy in effect:
- Use PR template checklist to enforce manual gate confirmation.
- Maintainer must verify both required checks passed before merge:
- `PR Guardrails`
- `Module Verification`
- Do not bypass these checks for normal feature PRs.

## Billing/Quota Failure Mode (GitHub Actions)
If a workflow fails immediately with:
- `The job was not started because recent account payments have failed or your spending limit needs to be increased`

Then CI did not execute repository code. Use this temporary fallback until billing is restored:
1. Run local strict gate:
   - `./scripts/run_mvp2_readiness_gate.sh --strict`
2. Confirm summary is pass:
   - `jq '{status, phases: (.phases|length)}' /tmp/mvp2-readiness-summary.json`
3. Preserve evidence bundle path from script output:
   - `/tmp/mvp2-evidence-<timestamp>.tar.gz`
4. Re-trigger GitHub workflow only after billing/quota is fixed.

## Required PR Checks
Set these as required in branch protection for `main`:
- `PR Guardrails`
- `Module Verification`

These two checks are the default PR gate.

## Non-Required Heavy Checks
Do not require these on every PR:
- `Main Runtime Proof` (push to `main`)
- `Nightly System Proof` (schedule/manual)
- `Release Readiness` (manual/tag)
- `runtime-readiness-report` (manual)
- `runtime-readiness-jlink` (manual)

## Why This Split
- PR latency stays low and reliable.
- Architecture/contract/docs guardrails still run on every PR.
- Heavy Docker/CDC/runtime proofs run out-of-band where flakiness is easier to isolate.

## Branch Protection (GitHub UI)
1. GitHub -> Repository -> Settings -> Branches.
2. Edit branch protection rule for `main`.
3. Enable required status checks.
4. Select only:
   - `PR Guardrails`
   - `Module Verification`

## Branch Protection (GitHub CLI)
Example for repo `magcal90/zero-system`:

```bash
gh api \
  -X PUT \
  repos/magcal90/zero-system/branches/main/protection \
  -H "Accept: application/vnd.github+json" \
  -f required_status_checks.strict=true \
  -f enforce_admins=false \
  -F required_pull_request_reviews='{}' \
  -F restrictions='null' \
  -f required_status_checks.contexts[]='PR Guardrails' \
  -f required_status_checks.contexts[]='Module Verification'
```

Adjust review/admin settings to your team policy.

## Manual Workflow Runs
Run strict readiness manually:

```bash
gh workflow run runtime-readiness-report.yml --repo magcal90/zero-system -f mode=strict

# jlink runtime path (build + tag + strict gate on prebuilt images)
gh workflow run runtime-readiness-jlink.yml --repo magcal90/zero-system -f mode=strict
```

Strict-mode policy notes:
- In strict mode, race-portal runtime smoke requires orchestrator readiness.
- Any phase artifact reporting `"status": "SKIPPED"` fails strict mode unless the phase is explicitly allowlisted.
- Optional allowlist for controlled exceptions:
  - `MVP2_STRICT_SKIP_ALLOWLIST="Phase Name 1,Phase Name 2"`
- Local enforcement helper:
  - `./scripts/check_mvp2_strict_skip_guard.sh /tmp/mvp2-readiness-summary.json`

Run release readiness manually:

```bash
gh workflow run release-readiness.yml --repo magcal90/zero-system -f mode=strict
```

## Local Pre-Push Gate
Run the local PR-equivalent gate before commit/push:

```bash
./scripts/run_local_pr_gate.sh
```

Optional runtime extension:

```bash
./scripts/run_local_pr_gate.sh --with-runtime strict
```

Status portal focused smoke:

```bash
./scripts/check_status_portal_smoke.sh
```

Race portal focused smoke:

```bash
./scripts/check_race_portal_smoke.sh
./scripts/check_orchestrator_internal_openapi_parity.sh
./scripts/check_race_portal_runtime_smoke.sh
```

Generated annotation docs drift check:

```bash
python3 scripts/generate_annotations_docs.py --check
```

## Architecture Enforcement Rule IDs
Architecture-enforcement Enforcer execution IDs were normalized to current module taxonomy:
- `zero-ban-adapters-in-usecase`
- `zero-ban-adapters-in-api`
- `zero-ban-cross-service-adapters-in-persistence-adapter`

When triaging `maven-enforcer-plugin` failures in CI logs, use these IDs as the canonical names.
Legacy ID names from older docs/logs are no longer the active configuration.

## Boot 4 Test Notes
- API-versioned MVC controllers (`@RequestMapping(..., version = "x.y")`) require an `ApiVersionStrategy` in standalone `MockMvc` tests.
- Preferred standalone setup pattern:
  - build strategy from `ApiVersionConfigurer`
  - set on `MockMvcBuilders.standaloneSetup(...).setApiVersionStrategy(...)`
- In constrained JVM environments (CI sandboxes/WSL), Mockito inline agent attach can fail.
  - For affected modules, add test resource:
    - `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`
    - content: `mock-maker-subclass`
  - Keep scope local to affected modules; do not apply globally unless needed.

## Diagnostics Retrieval
Get latest run logs and artifacts:

```bash
gh run list --repo magcal90/zero-system --limit 10
gh run view <run-id> --repo magcal90/zero-system --log
gh run download <run-id> --repo magcal90/zero-system -D /tmp/ci-artifacts
```

For runtime failures, inspect:
- `mvp2-readiness-summary.json`
- `mvp2-readiness-phases-*.tsv`
- `mvp2-readiness-artifacts-*.tsv`
- `dup-proof.log`
- compose/service logs under diagnostics artifact bundles
- `meta/manifest.json` and `meta/index.txt` in diagnostics bundles for quick file lookup

For generated annotation docs guard:
- Generator script: `scripts/generate_annotations_docs.py`
- Output files:
  - `docs/generated/annotations-inventory.md`
  - `docs/generated/annotations-data-dictionary.md`
- Shared docs gate (`scripts/verify-docs.sh`) and PR Guardrails both enforce `--check`.

For status portal checks:
- Endpoint: `GET /internal/status-portal`
- UI page: `/internal/status-portal/index.html`
- Contract doc: `docs/devops/STATUS-PORTAL-CONTRACT.md`

For race portal checks:
- Endpoint: `GET /internal/race-portal/{raceId}`
- Lookup: `GET /internal/race-portal/lookup?meetingId=...&raceNumber=...`
- Compare: `GET /internal/race-portal/compare?meetingId=...&limit=...&offset=...&sort=raceNumber_desc|raceNumber_asc`
- Optional cache bypass: append `refresh=true` to race portal endpoints for troubleshooting.
- UI page: `/internal/race-portal/index.html`
- Contract doc: `docs/devops/RACE-PORTAL-CONTRACT.md`
- Runtime smoke artifact: `/tmp/race-portal-runtime-smoke.json`
- Runtime smoke also asserts invalid compare query (`sort=bad`) returns `400`.
- Input guardrails:
  - `meetingId/raceId` token pattern `^[A-Za-z0-9._:-]{1,120}$`
  - `raceNumber=1..999`
  - `limit=1..50`, `offset>=0`, `sort in [raceNumber_desc,raceNumber_asc]`
- Portal metrics:
  - `zero.race.portal.cache.entries{entity=snapshot|meeting_comparison}`
  - `zero.race.portal.compare.rows`

Secure operator usage:
- keep `STATUS_PORTAL_AUTH_ENABLED=true` outside local-only environments
- use non-default basic auth credentials via environment/secret injection
- do not expose `/internal/status-portal*` or `/internal/race-portal*` directly to public networks

## Validation Checklist For This Slice
Use one test PR each for:
- docs-only change (`docs/**`)
- one service change (for example `wagering-service/**`)
- infra/workflow change (`scripts/**` or `.github/workflows/**`)

Expected behavior:
- `PR Guardrails` always runs.
- `Module Verification` runs targeted jobs only for touched service areas.
- `common/**` or infra/workflow-only changes should primarily trigger `verify-infra` (plus routing summary), not all service jobs.
- Heavy runtime workflows are not in mandatory PR path.

## CI Maintenance Hooks
- CODEOWNERS defines CI ownership for workflow/script/docops paths:
  - `.github/CODEOWNERS`
- Lightweight manual CI integrity workflow:
  - `.github/workflows/ci-self-check.yml`

## Ownership Mapping References
- Alert/SLO ownership map: `docs/devops/ALERT-SLO-OWNERSHIP-MAP.md`
- Boot negative-path coverage: `docs/devops/BOOT-NEGATIVE-PATH-CHECKS.md`
- Event contract compatibility policy: `docs/contracts/events/COMPATIBILITY-POLICY.md`
