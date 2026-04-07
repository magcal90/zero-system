#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "=== Status Portal Smoke ==="
echo "[status-portal] compiling orchestrator api"
mvn -q -B -ntp -pl orchestrator-service/orchestrator-api -am -DskipTests test-compile

echo "[status-portal] running focused portal tests"
mvn -q -B -ntp -pl orchestrator-service/orchestrator-api -am -DskipITs \
  -Dsurefire.failIfNoSpecifiedTests=false \
  -Dtest=StatusPortalControllerTest,StatusPortalBasicAuthFilterTest,StatusPortalServiceTest test

echo "[status-portal][PASS] endpoint/auth/aggregation smoke checks passed"
