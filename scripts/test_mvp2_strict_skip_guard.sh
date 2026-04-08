#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT

strict_fail_summary="$tmpdir/strict-fail.json"
strict_allow_summary="$tmpdir/strict-allow.json"
warn_summary="$tmpdir/warn.json"

cat >"$strict_fail_summary" <<'JSON'
{
  "mode": "strict",
  "phases": [],
  "strictSkipAllowlist": [],
  "strictSkipViolations": [
    {
      "phase": "Race Portal Runtime Smoke",
      "artifacts": [
        {
          "path": "/tmp/race-portal-runtime-smoke.json",
          "reason": "orchestrator-unreachable"
        }
      ]
    }
  ]
}
JSON

cat >"$strict_allow_summary" <<'JSON'
{
  "mode": "strict",
  "phases": [],
  "strictSkipAllowlist": [
    "Race Portal Runtime Smoke"
  ],
  "strictSkipViolations": []
}
JSON

cat >"$warn_summary" <<'JSON'
{
  "mode": "warn-only",
  "phases": [],
  "strictSkipAllowlist": [],
  "strictSkipViolations": [
    {
      "phase": "Race Portal Runtime Smoke",
      "artifacts": [
        {
          "path": "/tmp/race-portal-runtime-smoke.json",
          "reason": "orchestrator-unreachable"
        }
      ]
    }
  ]
}
JSON

if ./scripts/check_mvp2_strict_skip_guard.sh "$strict_fail_summary"; then
  echo "[test][FAIL] strict summary with skip violations should fail" >&2
  exit 1
fi

./scripts/check_mvp2_strict_skip_guard.sh "$strict_allow_summary"
./scripts/check_mvp2_strict_skip_guard.sh "$warn_summary"

echo "[test][PASS] strict skip guard regression checks passed"
