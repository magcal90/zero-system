#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BOOT_MODULES=(
  "wagering-service/wagering-boot"
  "pool-service/pool-boot"
  "dividend-service/dividend-boot"
  "settlement-service/settlement-boot"
  "wallet-service/wallet-boot"
  "event-service/event-boot"
  "event-info-service/event-info-boot"
  "orchestrator-service/orchestrator-boot"
  "notification-service/notification-boot"
)

usage() {
  cat <<USAGE
Usage: ./scripts/build_service_images.sh [--all | --module <module>] [--skip-tests]

Examples:
  ./scripts/build_service_images.sh --all
  ./scripts/build_service_images.sh --module wallet-service/wallet-boot
  ./scripts/build_service_images.sh --list-modules
USAGE
}

MODE=""
TARGET_MODULE=""
SKIP_TESTS="-DskipTests"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --all)
      MODE="all"
      shift
      ;;
    --module)
      MODE="module"
      TARGET_MODULE="$2"
      shift 2
      ;;
    --skip-tests)
      SKIP_TESTS="-DskipTests"
      shift
      ;;
    --list-modules)
      printf '%s\n' "${BOOT_MODULES[@]}"
      exit 0
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage
      exit 1
      ;;
  esac
done

if [[ -z "$MODE" ]]; then
  usage
  exit 1
fi

build_one() {
  local module="$1"
  echo "[build-image] module=${module}"
  mvn -q -B -ntp -Pbuildpack-images -pl "$module" -am ${SKIP_TESTS} package
}

case "$MODE" in
  all)
    for module in "${BOOT_MODULES[@]}"; do
      build_one "$module"
    done
    ;;
  module)
    found=0
    for module in "${BOOT_MODULES[@]}"; do
      if [[ "$module" == "$TARGET_MODULE" ]]; then
        found=1
        break
      fi
    done
    if [[ "$found" -ne 1 ]]; then
      echo "Unsupported module for buildpack image: $TARGET_MODULE" >&2
      echo "Allowed modules:" >&2
      printf '  - %s\n' "${BOOT_MODULES[@]}" >&2
      exit 1
    fi
    build_one "$TARGET_MODULE"
    ;;
esac
