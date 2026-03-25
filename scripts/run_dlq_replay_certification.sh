#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

TOPIC="${1:-zero.wallet.cmd.v1.devtest.dlq}"
MATCH_TEXT="${2:-manual-corr-seed-1}"
SUMMARY_FILE="${DLQ_CERT_SUMMARY:-/tmp/dlq-cert-summary.json}"

echo "[DLQ-CERT] Purging devtest topic ${TOPIC}"
./scripts/dlq_replay.sh purge-devtest "${TOPIC}" >/tmp/dlq-cert.log 2>&1 || true

echo "[DLQ-CERT] Seeding test message"
./scripts/dlq_replay.sh seed-test "${TOPIC}" >/tmp/dlq-cert.log 2>&1

echo "[DLQ-CERT] Sampling seed"
./scripts/dlq_replay.sh sample "${TOPIC}" --match "${MATCH_TEXT}" --max-messages 5 >/tmp/dlq-cert-sample-before.log 2>&1

echo "[DLQ-CERT] Replaying to quarantine"
./scripts/dlq_replay.sh replay "${TOPIC}" --to quarantine --match "${MATCH_TEXT}" --max-messages 5 --execute >/tmp/dlq-cert-replay.log 2>&1

echo "[DLQ-CERT] Sampling quarantine"
./scripts/dlq_replay.sh sample "${TOPIC}.quarantine" --match "${MATCH_TEXT}" --max-messages 5 >/tmp/dlq-cert-sample-after.log 2>&1

python3 - <<PY
import json
from pathlib import Path

summary = {
  "topic": "${TOPIC}",
  "matchText": "${MATCH_TEXT}",
  "artifacts": {
    "beforeSample": "/tmp/dlq-cert-sample-before.log",
    "replayLog": "/tmp/dlq-cert-replay.log",
    "afterSample": "/tmp/dlq-cert-sample-after.log"
  }
}
Path("${SUMMARY_FILE}").write_text(json.dumps(summary, indent=2), encoding="utf-8")
PY

echo "[DLQ-CERT] PASS summary=${SUMMARY_FILE}"
