#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="snapshot"
INT001=1
OUT_DIR="${OBSERVABILITY_OUTPUT_DIR:-/tmp/mvp-observability}"

usage() {
  cat <<'EOF'
Usage: ./scripts/run_demo_observability_stack.sh [--snapshot|--live] [--int001|--all] [--out-dir PATH]

One-click observability view for MVP demo:
  - container status
  - connector/topic pipeline snapshot
  - DB snapshot
  - bet timeline
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --snapshot)
      MODE="snapshot"
      shift
      ;;
    --live)
      MODE="live"
      shift
      ;;
    --int001)
      INT001=1
      shift
      ;;
    --all)
      INT001=0
      shift
      ;;
    --out-dir)
      OUT_DIR="$2"
      shift 2
      ;;
    -h|--help)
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

mkdir -p "$OUT_DIR"

if [[ "$MODE" == "live" ]]; then
  if [[ "$INT001" == "1" ]]; then
    ./scripts/mvp_presentation_view.sh --int001
  else
    ./scripts/mvp_presentation_view.sh
  fi
  exit 0
fi

if [[ "$INT001" == "1" ]]; then
  ./scripts/mvp_presentation_view.sh --once --int001 >"$OUT_DIR/presentation-view.log" 2>&1 || true
  ./scripts/check_event_pipeline.sh --int001 >"$OUT_DIR/event-pipeline.log" 2>&1 || true
  ./scripts/db_debugger.sh --int001 >"$OUT_DIR/db-debugger.log" 2>&1 || true
  ./scripts/bet_timeline.sh --int001 >"$OUT_DIR/bet-timeline.log" 2>&1 || true
  ./scripts/check_observability_metrics_smoke.sh "$OUT_DIR/metrics-smoke.log" "$OUT_DIR/metrics-smoke.json"
else
  ./scripts/mvp_presentation_view.sh --once >"$OUT_DIR/presentation-view.log" 2>&1 || true
  ./scripts/check_event_pipeline.sh >"$OUT_DIR/event-pipeline.log" 2>&1 || true
  ./scripts/db_debugger.sh >"$OUT_DIR/db-debugger.log" 2>&1 || true
  ./scripts/bet_timeline.sh >"$OUT_DIR/bet-timeline.log" 2>&1 || true
  ./scripts/check_observability_metrics_smoke.sh "$OUT_DIR/metrics-smoke.log" "$OUT_DIR/metrics-smoke.json"
fi

mkdir -p "$OUT_DIR/query-pack"
cp -f ops/observability/promql/log-006-mvp2-observability.promql "$OUT_DIR/query-pack/" 2>/dev/null || true
cp -f ops/observability/logql/log-006-mvp2-observability.logql "$OUT_DIR/query-pack/" 2>/dev/null || true
cp -f ops/observability/alerts/log-007-mvp2-alert-rules.yaml "$OUT_DIR/query-pack/" 2>/dev/null || true
cp -f ops/observability/grafana/log-008-mvp2-ops-portal-dashboard.json "$OUT_DIR/query-pack/" 2>/dev/null || true

cat <<EOF
[PASS] demo observability snapshot generated
  outputDir: $OUT_DIR
  files:
    - $OUT_DIR/presentation-view.log
    - $OUT_DIR/event-pipeline.log
    - $OUT_DIR/db-debugger.log
    - $OUT_DIR/bet-timeline.log
    - $OUT_DIR/metrics-smoke.log
    - $OUT_DIR/metrics-smoke.json
    - $OUT_DIR/query-pack/log-006-mvp2-observability.promql
    - $OUT_DIR/query-pack/log-006-mvp2-observability.logql
    - $OUT_DIR/query-pack/log-007-mvp2-alert-rules.yaml
    - $OUT_DIR/query-pack/log-008-mvp2-ops-portal-dashboard.json
EOF
