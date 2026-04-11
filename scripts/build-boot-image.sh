#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

usage() {
  cat <<'EOF'
Usage: ./scripts/build-boot-image.sh [--runtime standard|jlink] <boot-module-path> [image-tag]

Examples:
  ./scripts/build-boot-image.sh wagering-service/wagering-boot
  ./scripts/build-boot-image.sh wallet-service/wallet-boot zero-system-wallet-service:latest
  ./scripts/build-boot-image.sh --runtime jlink wallet-service/wallet-boot zero-system-wallet-service:latest
EOF
}

RUNTIME_VARIANT="standard"

if [[ "${1:-}" == "--runtime" ]]; then
  if [[ $# -lt 3 ]]; then
    usage >&2
    exit 1
  fi
  RUNTIME_VARIANT="$2"
  shift 2
fi

if [[ $# -lt 1 || $# -gt 2 ]]; then
  usage >&2
  exit 1
fi

if [[ "${RUNTIME_VARIANT}" != "standard" && "${RUNTIME_VARIANT}" != "jlink" ]]; then
  echo "[build-boot-image][FAIL] unsupported runtime variant: ${RUNTIME_VARIANT}" >&2
  exit 1
fi

BOOT_MODULE="$1"
if [[ ! -f "${BOOT_MODULE}/pom.xml" ]]; then
  echo "[build-boot-image][FAIL] module pom not found: ${BOOT_MODULE}/pom.xml" >&2
  exit 1
fi

MODULE_BASENAME="$(basename "${BOOT_MODULE}")"
if [[ "${MODULE_BASENAME}" != *-boot ]]; then
  echo "[build-boot-image][FAIL] module must end with -boot: ${BOOT_MODULE}" >&2
  exit 1
fi

PARENT_BASENAME="$(basename "$(dirname "${BOOT_MODULE}")")"
if [[ "${PARENT_BASENAME}" == *-service ]]; then
  DEFAULT_TAG="zero-system-${PARENT_BASENAME}:latest"
else
  DEFAULT_TAG="zero/${MODULE_BASENAME}:local"
fi
IMAGE_TAG="${2:-${DEFAULT_TAG}}"

DOCKERFILE_PATH="docker/Dockerfile.spring-boot-module"
if [[ "${RUNTIME_VARIANT}" == "jlink" ]]; then
  DOCKERFILE_PATH="docker/Dockerfile.spring-boot-module.jlink"
fi

DOCKER_CMD=(
  docker build
  -f "${DOCKERFILE_PATH}"
  --build-arg "BOOT_MODULE=${BOOT_MODULE}"
  -t "${IMAGE_TAG}"
  .
)

echo "[build-boot-image] module=${BOOT_MODULE}"
echo "[build-boot-image] image=${IMAGE_TAG}"
echo "[build-boot-image] runtime=${RUNTIME_VARIANT}"
echo "[build-boot-image] command: ${DOCKER_CMD[*]}"

DOCKER_BUILDKIT=1 "${DOCKER_CMD[@]}"

echo "[build-boot-image][PASS] built ${IMAGE_TAG}"
