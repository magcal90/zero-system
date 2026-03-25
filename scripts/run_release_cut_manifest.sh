#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BUNDLE="${1:-}"
if [[ -z "$BUNDLE" ]]; then
  BUNDLE="$(ls -1t /tmp/mvp2-evidence-*.tar.gz 2>/dev/null | head -n 1 || true)"
fi
[[ -n "$BUNDLE" && -f "$BUNDLE" ]] || { echo "Missing evidence bundle"; exit 1; }

OUT="docs/generated/release-cut-manifest.json"

python3 - <<'PY' "$BUNDLE" "$OUT"
import hashlib
import json
import subprocess
import sys
from pathlib import Path

bundle = Path(sys.argv[1])
out = Path(sys.argv[2])
sha = hashlib.sha256(bundle.read_bytes()).hexdigest()
commit = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
doc = {
    "commit": commit,
    "bundle": str(bundle),
    "bundleSha256": sha,
}
out.write_text(json.dumps(doc, indent=2), encoding="utf-8")
print(f"[PASS] release cut manifest: {out}")
PY

