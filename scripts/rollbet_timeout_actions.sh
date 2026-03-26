#!/usr/bin/env bash
set -euo pipefail

ACTION="${1:-list}"
EXECUTE=0

if [[ "${3:-}" == "--execute" || "${2:-}" == "--execute" ]]; then
  EXECUTE=1
fi

run_sql() {
  local sql="$1"
  docker compose exec -T postgres psql -U postgres -d orchestrator -At -F $'\t' -c "$sql"
}

case "$ACTION" in
  list)
    echo "Available timeout remediation actions:"
    echo "  - retry-workflow <workflowId>"
    echo "  - abort-workflow <workflowId>"
    echo "  - mark-manual-forward <workflowId>"
    ;;
  retry-workflow|abort-workflow|mark-manual-forward)
    workflow_id="${2:-}"
    [[ -n "$workflow_id" ]] || { echo "workflowId required"; exit 1; }
    if [[ "$EXECUTE" -eq 0 ]]; then
      echo "[DRY-RUN] ${ACTION} ${workflow_id} (append --execute to apply)"
      exit 0
    fi

    case "$ACTION" in
      retry-workflow)
        run_sql "UPDATE workflow SET status='WAITING_NEXT_LEG', failure_reason=NULL, updated_at=NOW() WHERE workflow_id='${workflow_id}'::uuid;"
        ;;
      abort-workflow)
        run_sql "UPDATE workflow SET status='FAILED', failure_reason='MANUAL_ABORT', updated_at=NOW() WHERE workflow_id='${workflow_id}'::uuid;"
        ;;
      mark-manual-forward)
        run_sql "UPDATE workflow SET status='WAITING_NEXT_LEG', failure_reason='MANUAL_FORWARD', updated_at=NOW() WHERE workflow_id='${workflow_id}'::uuid;"
        ;;
    esac
    echo "[EXECUTE] ${ACTION} applied to ${workflow_id}"
    ;;
  *)
    echo "Unknown action: $ACTION" >&2
    exit 1
    ;;
esac
