#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

STRICT=0
REPORT_PATH="${REPORT_PATH:-/tmp/id-compat-window-report.json}"

usage() {
  cat <<'EOF'
Usage: ./scripts/check_id_compat_window.sh [--strict] [--report PATH]

Checks compatibility-window blockers for mixed UUID/ULID rollout:
  1) OpenAPI UUID format constraints on opaque IDs.
  2) UUID-only parsing assumptions in runtime listeners/controllers.

Default mode is report-only. --strict exits non-zero on findings.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --strict)
      STRICT=1
      shift
      ;;
    --report)
      REPORT_PATH="$2"
      shift 2
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

python3 - "$REPORT_PATH" <<'PY'
import json
import shutil
import subprocess
import sys
from pathlib import Path

report_path = Path(sys.argv[1])
root = Path(".").resolve()

opaque_id_fields = {
    "requestId", "correlationId", "ticketId", "betId", "workflowId", "rollBetId"
}

openapi_findings = []
for spec in sorted((root / "docs" / "specs" / "openapi").glob("*-service.openapi.yaml")):
    lines = spec.read_text(encoding="utf-8").splitlines()
    for idx, line in enumerate(lines):
        stripped = line.strip()
        if not stripped.endswith(":"):
            # Detect parameter blocks like:
            # - in: path
            #   name: workflowId
            #   schema:
            #     type: string
            #     format: uuid
            if not stripped.startswith("name: "):
                continue
            field = stripped.split(":", 1)[1].strip()
            if field not in opaque_id_fields:
                continue
            current_indent = len(line) - len(line.lstrip(" "))
            has_uuid_format = False
            for j in range(idx + 1, len(lines)):
                candidate = lines[j]
                candidate_stripped = candidate.strip()
                if not candidate_stripped:
                    continue
                candidate_indent = len(candidate) - len(candidate.lstrip(" "))
                if candidate_indent <= current_indent:
                    break
                if candidate_stripped == "format: uuid":
                    has_uuid_format = True
                    break
            if has_uuid_format:
                openapi_findings.append(
                    {
                        "file": str(spec.relative_to(root)),
                        "line": idx + 1,
                        "field": field,
                        "issue": "uuid-format-on-opaque-id-parameter",
                    }
                )
            continue
        field = stripped[:-1]
        if field in opaque_id_fields:
            window = lines[idx + 1: idx + 8]
            if any("format: uuid" in w for w in window):
                openapi_findings.append(
                    {
                        "file": str(spec.relative_to(root)),
                        "line": idx + 1,
                        "field": field,
                        "issue": "uuid-format-on-opaque-id-schema",
                    }
                )

runtime_paths = [
    "wagering-service", "orchestrator-service", "notification-service", "event-info-service", "wallet-service", "settlement-service"
]
if shutil.which("rg"):
    cmd = [
        "rg", "-n",
        r"UUID\.fromString\(|::uuid\b",
        *runtime_paths,
    ]
else:
    cmd = [
        "grep", "-R", "-nE",
        r"UUID\.fromString\(|::uuid\b",
        *runtime_paths,
    ]
runtime_out = subprocess.run(cmd, capture_output=True, text=True, check=False)
runtime_findings = []
for line in runtime_out.stdout.splitlines():
    if "/src/test/" in line:
        continue
    if any(token in line for token in ("workflow_id='${workflow_id}'::uuid", "runbook", "docs/")):
        continue
    runtime_findings.append({"match": line})

doc = {
    "check": "id-compat-window",
    "openapiFindings": openapi_findings,
    "runtimeFindings": runtime_findings,
    "findingCount": len(openapi_findings) + len(runtime_findings),
    "pass": len(openapi_findings) == 0 and len(runtime_findings) == 0,
}
report_path.write_text(json.dumps(doc, indent=2), encoding="utf-8")
print(json.dumps(doc, indent=2))
print(f"[ID-COMPAT] report={report_path}")
PY

if [[ "$STRICT" == "1" ]]; then
  if python3 - "$REPORT_PATH" <<'PY'
import json, sys
doc = json.load(open(sys.argv[1], "r", encoding="utf-8"))
raise SystemExit(0 if doc.get("pass") else 2)
PY
  then
    :
  else
    echo "[FAIL] ID compatibility blockers detected" >&2
    exit 2
  fi
fi

echo "[PASS] ID compatibility window check complete"
