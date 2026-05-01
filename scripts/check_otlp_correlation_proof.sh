#!/usr/bin/env bash
set -euo pipefail

MODE="warn"
OUT_FILE="${OTLP_CORRELATION_OUT:-/tmp/otlp-correlation-proof.json}"
SMOKE_FILE="${OTLP_CORRELATION_SMOKE_FILE:-/tmp/online-sale-trace-smoke.json}"
TIMEOUT_SEC="${OTLP_CORRELATION_TIMEOUT_SEC:-180}"
SLEEP_SEC="${OTLP_CORRELATION_SLEEP_SEC:-5}"
GRAFANA_URL="${OTLP_CORRELATION_GRAFANA_URL:-http://localhost:3000}"
GRAFANA_USER="${OTLP_CORRELATION_GRAFANA_USER:-admin}"
GRAFANA_PASS="${OTLP_CORRELATION_GRAFANA_PASS:-admin}"

usage() {
  cat <<'USAGE'
Usage: ./scripts/check_otlp_correlation_proof.sh [--strict|--warn-only]

Checks (bounded retry):
  1) requestId from online-sale trace smoke appears in Loki logs
  2) extracted Loki trace_id exists in Tempo

Artifacts:
  - /tmp/otlp-correlation-proof.json (or OTLP_CORRELATION_OUT)
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --strict)
      MODE="strict"
      shift
      ;;
    --warn-only)
      MODE="warn"
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

python3 - "$MODE" "$OUT_FILE" "$SMOKE_FILE" "$TIMEOUT_SEC" "$SLEEP_SEC" "$GRAFANA_URL" "$GRAFANA_USER" "$GRAFANA_PASS" <<'PY'
import base64
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone

mode, out_file, smoke_file, timeout_sec, sleep_sec, grafana_url, grafana_user, grafana_pass = sys.argv[1:9]
timeout_sec = int(timeout_sec)
sleep_sec = int(sleep_sec)

result = {
    "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
    "status": "FAIL",
    "mode": mode,
    "requestId": None,
    "traceId": None,
    "checks": {
        "lokiRequestId": "PENDING",
        "tempoTraceLookup": "PENDING",
    },
    "attempts": 0,
    "details": {},
}

def write_and_exit(code: int) -> None:
    with open(out_file, "w", encoding="utf-8") as f:
        json.dump(result, f, indent=2)
    raise SystemExit(code)

if not os.path.exists(smoke_file):
    result["details"]["reason"] = f"missing smoke file: {smoke_file}"
    if mode == "warn":
        result["status"] = "WARN"
        write_and_exit(0)
    write_and_exit(1)

try:
    smoke = json.loads(open(smoke_file, "r", encoding="utf-8").read())
except Exception as exc:
    result["details"]["reason"] = f"invalid smoke json: {exc}"
    if mode == "warn":
        result["status"] = "WARN"
        write_and_exit(0)
    write_and_exit(1)

request_id = smoke.get("requestId")
result["requestId"] = request_id
if not request_id:
    result["details"]["reason"] = "requestId missing in smoke result"
    if mode == "warn":
        result["status"] = "WARN"
        write_and_exit(0)
    write_and_exit(1)

basic = base64.b64encode(f"{grafana_user}:{grafana_pass}".encode("utf-8")).decode("ascii")
headers = {
    "Authorization": f"Basic {basic}",
}

health_url = f"{grafana_url}/api/health"
loki_url = f"{grafana_url}/api/datasources/proxy/uid/loki/loki/api/v1/query_range"
search_url = f"{grafana_url}/api/datasources/proxy/uid/tempo/api/search"

start = time.time()
last_error = None

while True:
    result["attempts"] += 1
    try:
        req = urllib.request.Request(health_url, headers=headers)
        with urllib.request.urlopen(req, timeout=5) as resp:
            if resp.status >= 400:
                raise RuntimeError(f"grafana health status {resp.status}")

        params = {
            "query": '{service_name="online-sale-service"} |= "%s"' % request_id,
            "limit": "20",
            "direction": "backward",
        }
        loki_req = urllib.request.Request(loki_url + "?" + urllib.parse.urlencode(params), headers=headers)
        with urllib.request.urlopen(loki_req, timeout=10) as resp:
            loki = json.loads(resp.read().decode("utf-8"))

        streams = (((loki or {}).get("data") or {}).get("result") or [])
        if not streams:
            raise RuntimeError("requestId not found in Loki yet")

        picked = None
        trace_id = None
        for stream in streams:
            vals = stream.get("values") or []
            if not vals:
                continue
            line = vals[0][1] if len(vals[0]) > 1 else ""
            if request_id not in line:
                continue
            labels = stream.get("stream") or {}
            trace_id = labels.get("trace_id") or labels.get("traceId")
            picked = {
                "line": line,
                "labels": labels,
            }
            if trace_id:
                break
        if not picked:
            raise RuntimeError("no matching Loki line for requestId")
        result["checks"]["lokiRequestId"] = "PASS"
        result["details"]["loki"] = picked
        if not trace_id:
            raise RuntimeError("trace_id missing from Loki labels")
        result["traceId"] = trace_id

        trace_candidates = [trace_id]
        if trace_id.startswith("0"):
            trimmed = trace_id.lstrip("0")
            if trimmed:
                trace_candidates.append(trimmed)

        tempo_ok = False
        tempo_detail = {}
        for candidate in trace_candidates:
            trace_url = f"{grafana_url}/api/datasources/proxy/uid/tempo/api/traces/{candidate}"
            tr_req = urllib.request.Request(trace_url, headers=headers)
            try:
                with urllib.request.urlopen(tr_req, timeout=10) as resp:
                    payload = json.loads(resp.read().decode("utf-8"))
                batches = payload.get("batches") if isinstance(payload, dict) else None
                if batches:
                    tempo_ok = True
                    tempo_detail = {
                        "traceIdMatched": candidate,
                        "batchCount": len(batches),
                    }
                    break
            except urllib.error.HTTPError as exc:
                if exc.code not in (404, 400):
                    raise

        if not tempo_ok:
            s_params = {
                "tags": "service.name=online-sale-service",
                "limit": "50",
            }
            s_req = urllib.request.Request(search_url + "?" + urllib.parse.urlencode(s_params), headers=headers)
            with urllib.request.urlopen(s_req, timeout=10) as resp:
                s_payload = json.loads(resp.read().decode("utf-8"))
            traces = (s_payload or {}).get("traces") or []
            normalized = {t.get("traceID", "").lower() for t in traces if isinstance(t, dict)}
            for candidate in trace_candidates:
                if candidate.lower() in normalized:
                    tempo_ok = True
                    tempo_detail = {
                        "traceIdMatched": candidate,
                        "matchedVia": "search",
                        "resultCount": len(traces),
                    }
                    break

        if not tempo_ok:
            raise RuntimeError(f"trace_id from Loki not found in Tempo: {trace_id}")

        result["checks"]["tempoTraceLookup"] = "PASS"
        result["details"]["tempo"] = tempo_detail
        result["status"] = "PASS"
        write_and_exit(0)

    except Exception as exc:  # noqa: BLE001
        last_error = str(exc)
        elapsed = time.time() - start
        if elapsed >= timeout_sec:
            break
        time.sleep(sleep_sec)

result["details"]["reason"] = last_error or "timed out"
if result["checks"]["lokiRequestId"] != "PASS":
    result["checks"]["lokiRequestId"] = "FAIL"
if result["checks"]["tempoTraceLookup"] != "PASS":
    result["checks"]["tempoTraceLookup"] = "FAIL"

if mode == "warn":
    result["status"] = "WARN"
    write_and_exit(0)

result["status"] = "FAIL"
write_and_exit(1)
PY

echo "[otlp-correlation] report=${OUT_FILE}"
