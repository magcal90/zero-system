#!/usr/bin/env bash
set -euo pipefail

ACTION="${1:-list}"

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
    echo "[DRY-RUN] ${ACTION} ${workflow_id}"
    ;;
  *)
    echo "Unknown action: $ACTION" >&2
    exit 1
    ;;
esac

