#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

usage() {
  cat <<'EOF'
Usage: ./scripts/run_lgtm_stack.sh [up|down|restart|ps]

Commands:
  up       Start core stack + LGTM overlay
  down     Stop stack and remove containers
  restart  Restart stack with LGTM overlay
  ps       Show compose service status

Notes:
  - Grafana: http://localhost:3000 (admin/admin)
  - OTLP endpoint for services: http://lgtm:4318
  - Uses: docker-compose.yml + docker-compose.lgtm.yml
EOF
}

cmd="${1:-up}"

case "$cmd" in
  up)
    docker compose -f docker-compose.yml -f docker-compose.lgtm.yml up -d
    ;;
  down)
    docker compose -f docker-compose.yml -f docker-compose.lgtm.yml down
    ;;
  restart)
    docker compose -f docker-compose.yml -f docker-compose.lgtm.yml down
    docker compose -f docker-compose.yml -f docker-compose.lgtm.yml up -d
    ;;
  ps)
    docker compose -f docker-compose.yml -f docker-compose.lgtm.yml ps
    ;;
  -h|--help|help)
    usage
    ;;
  *)
    echo "Unknown command: $cmd" >&2
    usage >&2
    exit 1
    ;;
esac
