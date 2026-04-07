#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

python3 - "$ROOT_DIR" <<'PY'
import re
import sys
from pathlib import Path

repo = Path(sys.argv[1])
module = repo / "orchestrator-service" / "orchestrator-api" / "src" / "main" / "java"
spec_path = repo / "docs" / "specs" / "openapi" / "orchestrator-service.openapi.yaml"

class_request_mapping = re.compile(r'@RequestMapping\s*\(([^)]*)\)\s*(?:public\s+)?class\s+')
method_mapping = re.compile(r'@(Get|Post|Put|Patch|Delete|Request)Mapping\s*(?:\(([^)]*)\))?')
http_method_in_request_mapping = re.compile(r'RequestMethod\.(GET|POST|PUT|PATCH|DELETE)')
string_literal = re.compile(r'"([^"]+)"')

def extract_path(args: str | None) -> str:
    if not args:
        return ""
    named = re.search(r'(?:value|path)\s*=\s*"([^"]*)"', args)
    if named:
        return named.group(1)
    plain = string_literal.search(args)
    return plain.group(1) if plain else ""

def normalize(path: str) -> str:
    path = (path or "").strip()
    if not path:
        return "/"
    if not path.startswith("/"):
        path = "/" + path
    path = re.sub(r"/+", "/", path)
    if len(path) > 1 and path.endswith("/"):
        path = path[:-1]
    return path

def method_signature(line: str) -> bool:
    return (
        (line.startswith("public ")
         or line.startswith("protected ")
         or line.startswith("private ")
         or line.startswith("default ")
         or line.startswith("ResponseEntity")
         or line.startswith("List<")
         or line.startswith("Page<"))
        and "(" in line and ")" in line and " class " not in line
    )

implemented = set()
for file in module.rglob("*.java"):
    if "/src/main/java/" not in str(file):
        continue
    content = file.read_text(encoding="utf-8")
    if "@RestController" not in content:
        continue
    class_match = class_request_mapping.search(content)
    class_base = extract_path(class_match.group(1) if class_match else None)
    if not normalize(class_base).startswith("/internal"):
        continue

    pending = []
    for line in content.splitlines():
        trimmed = line.strip()
        if not trimmed:
            continue
        m = method_mapping.search(trimmed)
        if m:
            kind, args = m.group(1), m.group(2)
            upper = kind.upper()
            if upper == "REQUEST":
                methods = http_method_in_request_mapping.findall(args or "") or ["GET", "POST", "PUT", "PATCH", "DELETE"]
                pending.append((extract_path(args), [m.upper() for m in methods]))
            else:
                pending.append((extract_path(args), [upper]))
            continue
        if method_signature(trimmed):
            for p, methods in pending:
                full = normalize(f"{class_base}/{p}")
                for method in methods:
                    implemented.add(f"{method} {full}")
            pending = []
            continue
        if not trimmed.startswith("@"):
            pending = []

spec_content = spec_path.read_text(encoding="utf-8")
documented = set()
for path_match in re.finditer(r"^  (/internal/[^\n:]+):\n((?:    .*\n)+)", spec_content, flags=re.MULTILINE):
    route = normalize(path_match.group(1))
    ops = path_match.group(2)
    for method in ["get", "post", "put", "patch", "delete"]:
        if re.search(rf"^\s{{4}}{method}:\s*$", ops, flags=re.MULTILINE):
            documented.add(f"{method.upper()} {route}")

missing = sorted(implemented - documented)
if missing:
    print("[internal-openapi-parity][FAIL] implemented internal endpoints missing from orchestrator OpenAPI:")
    for item in missing:
        print(f"  - {item}")
    raise SystemExit(1)

print("[internal-openapi-parity][PASS] orchestrator internal endpoint parity is up to date")
PY
