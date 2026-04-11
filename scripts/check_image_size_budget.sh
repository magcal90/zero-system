#!/usr/bin/env bash
set -euo pipefail

MODE="warn"
TAG_SUFFIX="ms-v3-all"

usage() {
  cat <<USAGE
Usage: $0 [--mode warn|strict] [--tag-suffix <suffix>]

Examples:
  $0 --mode warn --tag-suffix ms-v3-all
  $0 --mode strict --tag-suffix latest
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --mode)
      MODE="${2:-}"
      shift 2
      ;;
    --tag-suffix)
      TAG_SUFFIX="${2:-}"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "[image-size-budget][FAIL] unknown argument: $1" >&2
      usage >&2
      exit 2
      ;;
  esac
done

if [[ "$MODE" != "warn" && "$MODE" != "strict" ]]; then
  echo "[image-size-budget][FAIL] mode must be warn or strict" >&2
  exit 2
fi

declare -A BUDGET_BYTES=(
  [zero/dividend-boot]=324000000
  [zero/event-info-boot]=326000000
  [zero/event-boot]=329000000
  [zero/notification-boot]=352000000
  [zero/orchestrator-boot]=329000000
  [zero/pool-boot]=336500000
  [zero/settlement-boot]=325000000
  [zero/wagering-boot]=341000000
  [zero/wallet-boot]=327000000
)

fail_count=0
warn_count=0
pass_count=0

echo "=== Image Size Budget Check ==="
echo "mode=${MODE} tagSuffix=${TAG_SUFFIX}"

for repo in "${!BUDGET_BYTES[@]}"; do
  image="${repo}:${TAG_SUFFIX}"
  budget="${BUDGET_BYTES[$repo]}"

  inspect_out=""
  if ! inspect_out=$(docker image inspect "$image" --format '{{.Size}}' 2>&1); then
    if echo "$inspect_out" | rg -qi "permission denied|cannot connect to the docker daemon|is the docker daemon running"; then
      echo "[FAIL] docker not available: ${inspect_out}" >&2
      exit 2
    fi
    echo "[WARN] missing image: ${image}"
    warn_count=$((warn_count+1))
    continue
  fi
  size="$inspect_out"

  if (( size > budget )); then
    over=$((size - budget))
    if [[ "$MODE" == "strict" ]]; then
      echo "[FAIL] ${image} size=${size} budget=${budget} over=${over}"
      fail_count=$((fail_count+1))
    else
      echo "[WARN] ${image} size=${size} budget=${budget} over=${over}"
      warn_count=$((warn_count+1))
    fi
  else
    echo "[PASS] ${image} size=${size} budget=${budget}"
    pass_count=$((pass_count+1))
  fi
done

echo "summary: pass=${pass_count} warn=${warn_count} fail=${fail_count}"
if (( fail_count > 0 )); then
  exit 1
fi
