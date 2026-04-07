#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "=== Race Portal Smoke ==="
echo "[race-portal] compile orchestrator api"
mvn -q -B -ntp -pl orchestrator-service/orchestrator-api -am -DskipTests test-compile

echo "[race-portal] run focused race portal test"
mvn -q -B -ntp -pl orchestrator-service/orchestrator-api -am -DskipITs \
  -Dsurefire.failIfNoSpecifiedTests=false \
  -Dtest=RacePortalControllerTest test

echo "[race-portal][PASS] endpoint contract smoke passed"
