#!/usr/bin/env bash
set -euo pipefail

PORT="${PORT:-18091}"
LOG_FILE="${LOG_FILE:-/tmp/webhook-simulator.log}"

python3 - <<'PY' "$PORT" "$LOG_FILE"
import json
import sys
from http.server import BaseHTTPRequestHandler, HTTPServer

port = int(sys.argv[1])
log_file = sys.argv[2]

class Handler(BaseHTTPRequestHandler):
    def do_POST(self):
        n = int(self.headers.get("Content-Length", "0"))
        body = self.rfile.read(n).decode("utf-8", errors="replace")
        with open(log_file, "a", encoding="utf-8") as f:
            f.write(json.dumps({"path": self.path, "body": body}) + "\n")
        self.send_response(200)
        self.end_headers()
        self.wfile.write(b'{"ok":true}')
    def log_message(self, format, *args):
        return

print(f"[SIM] webhook simulator on :{port} log={log_file}")
HTTPServer(("0.0.0.0", port), Handler).serve_forever()
PY

