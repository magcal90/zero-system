#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR"

errors=0
warnings=0
SCOPE_FILE="docs/BASELINE-SCOPE.yaml"

fail() {
  echo "[FAIL] $1"
  errors=$((errors + 1))
}

pass() {
  echo "[PASS] $1"
}

warn() {
  echo "[WARN] $1"
  warnings=$((warnings + 1))
}

if [[ ! -f "$SCOPE_FILE" ]]; then
  echo "Missing $SCOPE_FILE"
  exit 1
fi

echo "Running docs verification..."

# Parse BASELINE-SCOPE.yaml (minimal parser for this file structure)
scope_json="$(python3 - <<'PY'
import json
import re
from pathlib import Path

p = Path('docs/BASELINE-SCOPE.yaml')
lines = p.read_text(encoding='utf-8', errors='ignore').splitlines()

data = {
    'baselineMarkdownRoots': [],
    'strictMarkdownRoots': [],
    'canonicalArtifacts': {},
    'todoBaselineCount': 0,
    'strictBrokenLinkBaselineCount': 0,
}
current = None
for raw in lines:
    line = raw.rstrip()
    if not line.strip() or line.lstrip().startswith('#'):
        continue

    m_top_kv = re.match(r'^([A-Za-z0-9_-]+):\s*(.+)$', line)
    if m_top_kv and not line.startswith('  '):
        k, v = m_top_kv.group(1), m_top_kv.group(2).strip()
        if k == 'todoBaselineCount' and re.match(r'^\d+$', v):
            data['todoBaselineCount'] = int(v)
            current = None
            continue
        if k == 'strictBrokenLinkBaselineCount' and re.match(r'^\d+$', v):
            data['strictBrokenLinkBaselineCount'] = int(v)
            current = None
            continue

    m_top = re.match(r'^([A-Za-z0-9_-]+):\s*$', line)
    if m_top and not line.startswith('  '):
        current = m_top.group(1)
        continue

    if current in ('baselineMarkdownRoots', 'strictMarkdownRoots'):
        m_item = re.match(r'^\s*-\s*(.+)$', line)
        if m_item:
            data[current].append(m_item.group(1).strip())
    elif current == 'canonicalArtifacts':
        m_map = re.match(r'^\s*([A-Za-z0-9_.-]+):\s*(.+)$', line)
        if m_map:
            data['canonicalArtifacts'][m_map.group(1)] = m_map.group(2).strip()

print(json.dumps(data))
PY
)"

scope_mode="baseline"
if [[ "${VERIFY_DOCS_STRICT:-0}" == "1" ]]; then
  scope_mode="strict"
fi

scope_roots="$(python3 - <<'PY' "$scope_json" "$scope_mode"
import json
import sys
j = json.loads(sys.argv[1])
mode = sys.argv[2]
roots = j['strictMarkdownRoots'] if mode == 'strict' else j['baselineMarkdownRoots']
print('\n'.join(roots))
PY
)"

echo "Scope mode: $scope_mode"
echo "Markdown roots:"
echo "$scope_roots" | sed 's/^/  - /'

# 1) Markdown relative link check with scoped roots
link_tmp="$(mktemp)"
python3 - <<'PY' "$scope_roots" > "$link_tmp"
import re
import sys
from pathlib import Path

roots = [r.strip() for r in sys.argv[1].splitlines() if r.strip()]
link_re = re.compile(r'\[[^\]]+\]\(([^)\s]+)')

files = set()
for r in roots:
    p = Path(r)
    if not p.exists():
        continue
    if p.is_file() and p.suffix == '.md':
        files.add(p)
    elif p.is_dir():
        for md in p.rglob('*.md'):
            files.add(md)

for md in sorted(files):
    text = md.read_text(encoding='utf-8', errors='ignore')
    for target in link_re.findall(text):
        if target.startswith(('http://', 'https://', 'mailto:', '#')):
            continue
        target = target.split('#', 1)[0].split('?', 1)[0]
        if not target:
            continue
        t = Path(target)
        if t.is_absolute():
            continue
        resolved = (md.parent / t).resolve()
        if not resolved.exists():
            print(f"{md.as_posix()} -> {target}")
PY

broken_link_count="$(wc -l < "$link_tmp" | tr -d ' ')"
strict_baseline_count="$(python3 - <<'PY' "$scope_json"
import json
import sys
cfg = json.loads(sys.argv[1])
print(int(cfg.get('strictBrokenLinkBaselineCount', 0)))
PY
)"

if [[ -s "$link_tmp" ]]; then
  if [[ "$scope_mode" == "strict" ]]; then
    warn "Broken markdown links detected in strict mode (count=$broken_link_count, baseline=$strict_baseline_count)"
    sed -n '1,200p' "$link_tmp"
    if [[ "$broken_link_count" -gt "$strict_baseline_count" ]]; then
      warn "Strict broken-link count increased above baseline"
    else
      pass "Strict broken-link count did not increase"
    fi
  else
    fail "Broken markdown links detected"
    sed -n '1,200p' "$link_tmp"
  fi
else
  pass "Markdown link check"
fi

# 2) Canonical artifact duplicate checks from baseline scope file
canon_tmp="$(mktemp)"
python3 - <<'PY' "$scope_json" > "$canon_tmp"
import json
import sys
from pathlib import Path

cfg = json.loads(sys.argv[1])
errors = []
for key, rel in cfg.get('canonicalArtifacts', {}).items():
    p = Path(rel)
    if not p.exists():
        errors.append(f'{key}: canonical path missing: {rel}')
        continue
    same = sorted(Path('docs').rglob(p.name))
    if len(same) != 1 or same[0] != p:
        errors.append(f'{key}: expected unique {rel}, found {[x.as_posix() for x in same]}')

print('\n'.join(errors))
PY

if [[ -s "$canon_tmp" && -n "$(tr -d '[:space:]' < "$canon_tmp")" ]]; then
  fail "Canonical artifact duplicate checks"
  cat "$canon_tmp"
else
  pass "Canonical artifact duplicate checks"
fi

# 3) ADR checks
adr_tmp="$(mktemp)"
python3 - <<'PY' > "$adr_tmp"
import re
from pathlib import Path

adr_dir = Path('docs/adr')
idx = adr_dir / 'ADR-index.md'
if not idx.exists():
    print('Missing docs/adr/ADR-index.md')
    raise SystemExit(0)

errors = []

# live ADR files: ADR-*.md directly in docs/adr/, excluding index
live = [p for p in adr_dir.glob('ADR-*.md') if p.name != 'ADR-index.md']
strict_pat = re.compile(r'^ADR-(\d{3})-.*\.md$')

live_ids = {}
for p in sorted(live):
    if not strict_pat.match(p.name):
        errors.append(f'Live ADR filename must match ADR-###-*.md: {p.name}')
        continue
    adr_id = strict_pat.match(p.name).group(1)
    lines = p.read_text(encoding='utf-8', errors='ignore').splitlines()
    title = ''
    for line in lines:
        if line.startswith('# '):
            title = line[2:].strip()
            break
    if not title:
        errors.append(f'Missing title line in {p.name}')
    else:
        t = title.lower()
        if 'tbd' in t or 'placeholder' in t or 'wip' in t:
            errors.append(f'Invalid ADR title marker in {p.name}: {title}')
    live_ids[adr_id] = p.name

index_text = idx.read_text(encoding='utf-8', errors='ignore')
index_ids = set(re.findall(r'^\|\s*(\d{3})\s*\|', index_text, re.M))

for adr_id, name in sorted(live_ids.items()):
    if adr_id not in index_ids:
        errors.append(f'Missing ADR-{adr_id} in ADR-index.md (file: {name})')

for adr_id in sorted(index_ids):
    if adr_id not in live_ids:
        errors.append(f'ADR-index.md references ADR-{adr_id} but live file is missing')

print('\n'.join(errors))
PY

if [[ -s "$adr_tmp" && -n "$(tr -d '[:space:]' < "$adr_tmp")" ]]; then
  fail "ADR governance checks"
  cat "$adr_tmp"
else
  pass "ADR governance checks"
fi

# 4) Event catalog checks
cat_tmp="$(mktemp)"
python3 - <<'PY' > "$cat_tmp"
import re
from pathlib import Path

catalog = Path('docs/contracts/events/event-catalog.yaml')
if not catalog.exists():
    print('Missing docs/contracts/events/event-catalog.yaml')
    raise SystemExit(0)

lines = catalog.read_text(encoding='utf-8', errors='ignore').splitlines()
entries = []
cur = None
for line in lines:
    if re.match(r'^\s*-\s+eventName:\s+', line):
        if cur:
            entries.append(cur)
        cur = {'eventName': line.split(':', 1)[1].strip()}
    elif cur is not None:
        m = re.match(r'^\s+([A-Za-z][A-Za-z0-9_]*)\s*:\s*(.+)$', line)
        if m:
            cur[m.group(1)] = m.group(2).strip()
if cur:
    entries.append(cur)

errors = []
if not entries:
    errors.append('No contracts parsed (entries must start with - eventName:)')

topic_re = re.compile(r'^zero\.([a-z0-9-]+)\.(cmd|evt|pub)\.v([0-9]+)$')
seen_event = set()
for i, e in enumerate(entries, start=1):
    event_name = e.get('eventName', '')
    schema_version = e.get('schemaVersion', '')
    proto_path = e.get('protoPath', '')
    proto_message = e.get('protoMessage', '')
    topic = e.get('topic', '')

    if not event_name:
        errors.append(f'Entry {i}: missing eventName')
    elif event_name in seen_event:
        errors.append(f'Entry {i}: duplicate eventName: {event_name}')
    else:
        seen_event.add(event_name)

    if not re.match(r'^\d+$', str(schema_version)):
        errors.append(f'Entry {i}: schemaVersion missing/invalid for eventName {event_name}')

    if not proto_path:
        errors.append(f'Entry {i}: missing protoPath for eventName {event_name}')
    else:
        if not proto_path.endswith('.proto'):
            errors.append(f'Entry {i}: protoPath must end with .proto for eventName {event_name}: {proto_path}')
        p = (catalog.parent / Path(proto_path)).resolve()
        if not p.exists():
            errors.append(f'Entry {i}: protoPath file not found: {proto_path}')
        else:
            proto_text = p.read_text(encoding='utf-8', errors='ignore')
            if proto_message:
                msg_simple = proto_message.split('.')[-1]
                if not re.search(rf'^\s*message\s+{re.escape(msg_simple)}\b', proto_text, re.MULTILINE):
                    errors.append(
                        f'Entry {i}: protoMessage {proto_message} not found in {proto_path}'
                    )

    if not proto_message:
        errors.append(f'Entry {i}: missing protoMessage for eventName {event_name}')
    elif not re.match(r'^[A-Za-z_][A-Za-z0-9_.]*$', proto_message):
        errors.append(f'Entry {i}: invalid protoMessage format for eventName {event_name}: {proto_message}')

    m = topic_re.match(topic)
    if not m:
        errors.append(f'Entry {i}: topic does not match standard: {topic}')
    else:
        topic_version = m.group(3)
        if str(schema_version) != topic_version:
            errors.append(
                f'Entry {i}: topic version v{topic_version} does not match schemaVersion {schema_version} for {topic}'
            )

# duplicate topics are allowed when using service-level typed topics (cmd|evt|pub)

print('\n'.join(errors))
PY

if [[ -s "$cat_tmp" && -n "$(tr -d '[:space:]' < "$cat_tmp")" ]]; then
  fail "Event catalog governance checks"
  cat "$cat_tmp"
else
  pass "Event catalog governance checks"
fi

# 5) Module/service overview parity and section checks
parity_tmp="$(mktemp)"
python3 - <<'PY' > "$parity_tmp"
import re
from pathlib import Path

pom = Path('pom.xml').read_text(encoding='utf-8', errors='ignore')
modules = sorted(set(re.findall(r'<module>([^<]+-service)</module>', pom)))
errors = []
for mod in modules:
    target = Path('docs/services') / mod / 'overview.md'
    if not target.exists():
        errors.append(f'Missing service overview: {target.as_posix()}')
        continue
    text = target.read_text(encoding='utf-8', errors='ignore')
    for required in ('## Responsibilities', '## Events Produced', '## Events Consumed'):
        if required not in text:
            errors.append(f'{target.as_posix()}: missing heading {required}')

print('\n'.join(errors))
PY

if [[ -s "$parity_tmp" && -n "$(tr -d '[:space:]' < "$parity_tmp")" ]]; then
  fail "Module/service overview checks"
  cat "$parity_tmp"
else
  pass "Module/service overview checks"
fi

# 6) Rulebook and bet-type header checks
rulebook_path="docs/external/rulebooks/horse-race-betting-game-rules.pdf"
if [[ ! -f "$rulebook_path" ]]; then
  fail "Missing canonical rulebook PDF at $rulebook_path"
else
  pass "Canonical rulebook PDF present"
fi

header_tmp="$(mktemp)"
python3 - <<'PY' > "$header_tmp"
import re
from pathlib import Path

readme = Path('docs/rules/horse-race/README.md')
pending = set()
if readme.exists():
    in_pending = False
    for line in readme.read_text(encoding='utf-8', errors='ignore').splitlines():
        if line.strip().lower().startswith('pending header rollout'):
            in_pending = True
            continue
        if in_pending:
            m = re.search(r'`([^`]+\.md)`', line)
            if m:
                pending.add(m.group(1).strip())
            elif line.strip().startswith('## '):
                break

errors = []
warnings = []
for p in sorted(Path('docs/rules/horse-race/10-bet-types').glob('*.md')):
    text = p.read_text(encoding='utf-8', errors='ignore')
    has_source = 'Source:' in text
    has_version = 'RuleSetVersion:' in text
    has_status = 'Status:' in text
    if has_source and has_version and has_status:
        continue
    if p.name in pending:
        warnings.append(f'Header pending (tracked): {p.as_posix()}')
    else:
        errors.append(f'Missing required header fields in {p.as_posix()}')

for w in warnings:
    print(f'WARN::{w}')
for e in errors:
    print(f'ERR::{e}')
PY

if [[ -s "$header_tmp" ]]; then
  while IFS= read -r line; do
    [[ -z "$line" ]] && continue
    if [[ "$line" == WARN::* ]]; then
      warn "${line#WARN::}"
    elif [[ "$line" == ERR::* ]]; then
      fail "${line#ERR::}"
    fi
  done < "$header_tmp"
fi
pass "Bet-type header governance check completed"

# 7) TODO tracker baseline warning
python3 - <<'PY' "$scope_json" > /tmp/verify_docs_todo_count.$$
import json
from pathlib import Path
import sys

cfg = json.loads(sys.argv[1])
baseline = int(cfg.get('todoBaselineCount', 0))
todo = Path('docs/TODO-SDD.md')
count = 0
if todo.exists():
    for line in todo.read_text(encoding='utf-8', errors='ignore').splitlines():
        if line.startswith('| SDD-'):
            count += 1

print(f'{count}|{baseline}')
PY

todo_count="$(cut -d'|' -f1 /tmp/verify_docs_todo_count.$$)"
todo_baseline="$(cut -d'|' -f2 /tmp/verify_docs_todo_count.$$)"
rm -f /tmp/verify_docs_todo_count.$$

if [[ "$todo_count" -gt "$todo_baseline" ]]; then
  warn "TODO count increased: current=$todo_count baseline=$todo_baseline"
else
  pass "TODO baseline check (current=$todo_count baseline=$todo_baseline)"
fi

# 8) AI-assisted engineering workspace checks
ai_tmp="$(mktemp)"
python3 - <<'PY' > "$ai_tmp"
from pathlib import Path
import re

required_files = [
    Path('README_AI.md'),
    Path('.codex/README.md'),
    Path('.codex/bootstrap.md'),
    Path('.codex/autonomous-runner.md'),
    Path('docs/ai/AI_ASSISTED_DEVELOPER_WORKFLOW.md'),
    Path('scripts/start_codex.sh'),
    Path('scripts/run_tasks.sh'),
    Path('scripts/check_event_pipeline.sh'),
    Path('scripts/db_debugger.sh'),
    Path('scripts/bet_trace.sh'),
    Path('scripts/bet_timeline.sh'),
    Path('scripts/debug_system.sh'),
    Path('scripts/generate_event_topology.py'),
    Path('tasks/README.md'),
    Path('tasks/001-int001-happy-path.md'),
    Path('tasks/002-int002-runtime-stability.md'),
    Path('docs/architecture/kafka-topology.puml'),
]

errors = []
for path in required_files:
    if not path.exists():
        errors.append(f'Missing AI workspace file: {path.as_posix()}')

for md in [
    Path('README_AI.md'),
    Path('.codex/README.md'),
    Path('.codex/bootstrap.md'),
    Path('.codex/autonomous-runner.md'),
    Path('docs/ai/AI_ASSISTED_DEVELOPER_WORKFLOW.md'),
    Path('docs/ai/ZERO_AI_ENGINEERING_GUIDE.md'),
    Path('docs/PROMPTS.md'),
]:
    if not md.exists():
        continue
    text = md.read_text(encoding='utf-8', errors='ignore')
    for rel in re.findall(r'`([^`]+)`', text):
        rel = rel.strip()
        if '\n' in rel:
            continue
        if rel in {'bash', 'text'}:
            continue
        if rel.startswith(('http://', 'https://')):
            continue
        if ' ' in rel:
            continue
        if '/' not in rel:
            continue
        target = Path(rel.rstrip('/'))
        if rel.endswith('/') and not target.is_dir():
            errors.append(f'{md.as_posix()}: referenced directory missing: {rel}')
        elif not rel.endswith('/') and '.' in target.name and not target.exists():
            errors.append(f'{md.as_posix()}: referenced file missing: {rel}')

print('\n'.join(errors))
PY

if [[ -s "$ai_tmp" && -n "$(tr -d '[:space:]' < "$ai_tmp")" ]]; then
  fail "AI-assisted engineering workspace checks"
  cat "$ai_tmp"
else
  pass "AI-assisted engineering workspace checks"
fi

if [[ "$errors" -ne 0 ]]; then
  echo
  echo "Docs verification failed with $errors issue(s) and $warnings warning(s)."
  exit 1
fi

echo
echo "Docs verification completed successfully with $warnings warning(s)."
