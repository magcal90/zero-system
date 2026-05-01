#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT

passing_artifact="$tmpdir/passing-artifact.json"
failing_artifact="$tmpdir/failing-artifact.json"
passing_summary="$tmpdir/passing-summary.json"
failing_summary="$tmpdir/failing-summary.json"

cat >"$passing_artifact" <<'JSON'
{
  "check": "regression-artifact",
  "pass": true
}
JSON

cat >"$failing_artifact" <<'JSON'
{
  "check": "regression-artifact",
  "pass": false
}
JSON

cat >"$passing_summary" <<JSON
{
  "status": "PASS",
  "failedPhase": null,
  "phases": [
    {
      "name": "Evidence Bundle",
      "status": "PASS",
      "durationSeconds": 0,
      "artifacts": [
        {
          "path": "$passing_artifact",
          "exists": true
        }
      ]
    }
  ]
}
JSON

cat >"$failing_summary" <<JSON
{
  "status": "PASS",
  "failedPhase": null,
  "phases": [
    {
      "name": "Evidence Bundle",
      "status": "PASS",
      "durationSeconds": 0,
      "artifacts": [
        {
          "path": "$failing_artifact",
          "exists": true
        }
      ]
    }
  ]
}
JSON

./scripts/check_mvp2_readiness_artifact_consistency.sh "$passing_summary"

if ./scripts/check_mvp2_readiness_artifact_consistency.sh "$failing_summary"; then
  echo "[test][FAIL] PASS summary with pass=false artifact should fail" >&2
  exit 1
fi

echo "[test][PASS] readiness artifact consistency regression checks passed"
