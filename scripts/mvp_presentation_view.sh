#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

INTERVAL_SECONDS="${INTERVAL_SECONDS:-8}"
ONCE_MODE=0
INT001_MODE=0
CYCLES=0
CAPTURE_DIR=""
NO_CLEAR=0

usage() {
  cat <<'EOF'
Usage: scripts/mvp_presentation_view.sh [--once] [--int001] [--interval <seconds>] [--cycles N] [--capture-dir PATH] [--no-clear]

Options:
  --once              Run one snapshot and exit.
  --int001            Use INT-001 focused checks.
  --interval <sec>    Refresh interval (default: 8).
  --cycles <count>    Run bounded refresh cycles then exit (0 = unbounded).
  --capture-dir PATH  Save snapshot outputs for evidence.
  --no-clear          Do not clear terminal between refreshes.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --once)
      ONCE_MODE=1
      shift
      ;;
    --int001)
      INT001_MODE=1
      shift
      ;;
    --interval)
      [[ $# -lt 2 ]] && { usage; exit 1; }
      INTERVAL_SECONDS="$2"
      shift 2
      ;;
    --cycles)
      [[ $# -lt 2 ]] && { usage; exit 1; }
      CYCLES="$2"
      shift 2
      ;;
    --capture-dir)
      [[ $# -lt 2 ]] && { usage; exit 1; }
      CAPTURE_DIR="$2"
      shift 2
      ;;
    --no-clear)
      NO_CLEAR=1
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      usage
      exit 1
      ;;
  esac
done

if ! [[ "$INTERVAL_SECONDS" =~ ^[0-9]+$ ]] || [[ "$INTERVAL_SECONDS" -le 0 ]]; then
  printf 'Invalid interval: %s\n' "$INTERVAL_SECONDS" >&2
  exit 1
fi
if ! [[ "$CYCLES" =~ ^[0-9]+$ ]]; then
  printf 'Invalid cycles: %s\n' "$CYCLES" >&2
  exit 1
fi

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  printf 'Missing required command: docker compose or docker-compose\n' >&2
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

section() {
  printf '\n%s\n' "============================================================"
  printf '%s\n' "$1"
  printf '%s\n' "============================================================"
}

render_snapshot() {
  local index="${1:-1}"
  if [[ "$NO_CLEAR" -eq 0 ]]; then
    clear || true
  fi
  printf 'Zero MVP Presentation View  |  %s\n' "$(date -u '+%Y-%m-%d %H:%M:%S UTC')"
  printf 'Endpoints: Kafka UI http://localhost:8088 | Connect http://localhost:18083/connectors\n'
  printf 'Hint: keep this terminal visible while running MVP scripts in another terminal.\n'

  section "Container Status"
  compose ps || true

  section "Kafka / Connector Snapshot"
  if [[ "$INT001_MODE" -eq 1 ]]; then
    MAX_MESSAGES=1 ./scripts/check_event_pipeline.sh --int001 || true
  else
    MAX_MESSAGES=1 ./scripts/check_event_pipeline.sh || true
  fi

  section "Database Snapshot"
  if [[ "$INT001_MODE" -eq 1 ]]; then
    ./scripts/db_debugger.sh --int001 || true
  else
    ./scripts/db_debugger.sh || true
  fi

  if [[ -n "$CAPTURE_DIR" ]]; then
    mkdir -p "$CAPTURE_DIR"
    local suffix
    suffix="$(printf '%03d' "$index")"
    compose ps >"$CAPTURE_DIR/container-status-${suffix}.txt" 2>&1 || true
    if [[ "$INT001_MODE" -eq 1 ]]; then
      MAX_MESSAGES=1 ./scripts/check_event_pipeline.sh --int001 >"$CAPTURE_DIR/event-pipeline-${suffix}.txt" 2>&1 || true
      ./scripts/db_debugger.sh --int001 >"$CAPTURE_DIR/db-snapshot-${suffix}.txt" 2>&1 || true
    else
      MAX_MESSAGES=1 ./scripts/check_event_pipeline.sh >"$CAPTURE_DIR/event-pipeline-${suffix}.txt" 2>&1 || true
      ./scripts/db_debugger.sh >"$CAPTURE_DIR/db-snapshot-${suffix}.txt" 2>&1 || true
    fi
  fi
}

if [[ "$ONCE_MODE" -eq 1 ]]; then
  render_snapshot 1
  exit 0
fi

cycle=1
while true; do
  render_snapshot "$cycle"
  if [[ "$CYCLES" -gt 0 && "$cycle" -ge "$CYCLES" ]]; then
    break
  fi
  cycle=$((cycle + 1))
  sleep "$INTERVAL_SECONDS"
done
