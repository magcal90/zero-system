#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT_DIR="${1:-/tmp/ci-diagnostics}"
RUN_LABEL="${CI_DIAG_RUN_LABEL:-unknown-run}"
mkdir -p "$OUT_DIR/meta" "$OUT_DIR/docker" "$OUT_DIR/services" "$OUT_DIR/health" "$OUT_DIR/connectors" "$OUT_DIR/reports"

if docker compose version >/dev/null 2>&1; then
  COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  COMPOSE=(docker-compose)
else
  COMPOSE=()
fi

if [[ "${#COMPOSE[@]}" -gt 0 ]]; then
  "${COMPOSE[@]}" ps >"$OUT_DIR/docker/compose-ps.txt" 2>&1 || true
  "${COMPOSE[@]}" logs --no-color >"$OUT_DIR/docker/compose-logs.txt" 2>&1 || true

  services=(postgres kafka connect event-service wallet-service wagering-service pool-service settlement-service orchestrator-service notification-service event-info-service online-sale-service dividend-service)
  for svc in "${services[@]}"; do
    "${COMPOSE[@]}" logs --no-color --tail=300 "$svc" >"$OUT_DIR/services/${svc}.log" 2>&1 || true
  done
fi

endpoints=(
  "event-service|http://localhost:8083/actuator/health"
  "wallet-service|http://localhost:8085/actuator/health"
  "wagering-service|http://localhost:8081/actuator/health"
  "pool-service|http://localhost:8082/actuator/health"
  "settlement-service|http://localhost:8084/actuator/health"
  "orchestrator-service|http://localhost:8087/actuator/health"
  "notification-service|http://localhost:8089/actuator/health"
  "event-info-service|http://localhost:8090/actuator/health"
  "online-sale-service|http://localhost:8091/actuator/health"
  "connect|http://localhost:18083/connectors"
)

for item in "${endpoints[@]}"; do
  IFS='|' read -r name url <<<"$item"
  curl -fsS "$url" >"$OUT_DIR/health/${name}.json" 2>"$OUT_DIR/health/${name}.err" || true
done

if curl -fsS "http://localhost:18083/connectors" >"$OUT_DIR/connectors/connectors.json" 2>/dev/null; then
  python3 - "$OUT_DIR/connectors/connectors.json" "$OUT_DIR/connectors" <<'PY'
import json
import pathlib
import subprocess
import sys

connectors_path = pathlib.Path(sys.argv[1])
out_dir = pathlib.Path(sys.argv[2])
try:
    connectors = json.loads(connectors_path.read_text(encoding='utf-8'))
except Exception:
    connectors = []

for name in connectors:
    status_path = out_dir / f"{name}-status.json"
    try:
      data = subprocess.check_output([
          "curl", "-fsS", f"http://localhost:18083/connectors/{name}/status"
      ], text=True)
      status_path.write_text(data, encoding='utf-8')
    except Exception:
      pass
PY
fi

cp -f /tmp/mvp2-readiness-summary.json "$OUT_DIR/reports/" 2>/dev/null || true
cp -f /tmp/mvp2-readiness-phases-*.tsv "$OUT_DIR/reports/" 2>/dev/null || true
cp -f /tmp/mvp2-readiness-artifacts-*.tsv "$OUT_DIR/reports/" 2>/dev/null || true
cp -f /tmp/openapi-smoke-*.log "$OUT_DIR/reports/" 2>/dev/null || true
cp -f /tmp/openapi-smoke-summary.json "$OUT_DIR/reports/" 2>/dev/null || true
cp -f /tmp/dup-proof.log "$OUT_DIR/reports/" 2>/dev/null || true

python3 - "$OUT_DIR" "$RUN_LABEL" <<'PY'
import json
import os
import sys
from datetime import datetime, timezone
from pathlib import Path

out_dir = Path(sys.argv[1])
run_label = sys.argv[2]

manifest = {
    "generatedAt": datetime.now(timezone.utc).isoformat().replace('+00:00', 'Z'),
    "runLabel": run_label,
    "root": str(out_dir),
    "files": [],
}

for path in sorted(out_dir.rglob('*')):
    if path.is_file():
        rel = path.relative_to(out_dir)
        manifest["files"].append({
            "path": rel.as_posix(),
            "sizeBytes": path.stat().st_size,
        })

meta = out_dir / 'meta'
meta.mkdir(parents=True, exist_ok=True)
(meta / 'manifest.json').write_text(json.dumps(manifest, indent=2), encoding='utf-8')
(meta / 'index.txt').write_text('\n'.join(item['path'] for item in manifest['files']) + '\n', encoding='utf-8')
PY

echo "[ci-diagnostics] bundle-ready: $OUT_DIR"
echo "[ci-diagnostics] manifest: $OUT_DIR/meta/manifest.json"
