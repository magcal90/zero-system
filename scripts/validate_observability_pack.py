#!/usr/bin/env python3
from __future__ import annotations

from pathlib import Path
import json
import sys

import yaml


ROOT = Path(__file__).resolve().parent.parent

REQUIRED_FILES = [
    ROOT / "ops/observability/promql/log-006-mvp2-observability.promql",
    ROOT / "ops/observability/logql/log-006-mvp2-observability.logql",
    ROOT / "ops/observability/alerts/log-007-mvp2-alert-rules.yaml",
    ROOT / "ops/observability/grafana/log-008-mvp2-ops-portal-dashboard.json",
    ROOT / "scripts/check_observability_metrics_smoke.sh",
    ROOT / "scripts/run_demo_observability_stack.sh",
]

REQUIRED_SCRIPT_SNIPPETS = [
    "log-006-mvp2-observability.promql",
    "log-006-mvp2-observability.logql",
    "log-007-mvp2-alert-rules.yaml",
    "log-008-mvp2-ops-portal-dashboard.json",
    "check_observability_metrics_smoke.sh",
]


def fail(message: str) -> None:
    print(f"[FAIL] {message}", file=sys.stderr)
    raise SystemExit(1)


def main() -> None:
    for path in REQUIRED_FILES:
        if not path.exists():
            fail(f"missing required file: {path.relative_to(ROOT)}")
        if path.stat().st_size == 0:
            fail(f"empty required file: {path.relative_to(ROOT)}")

    alert_file = ROOT / "ops/observability/alerts/log-007-mvp2-alert-rules.yaml"
    with alert_file.open("r", encoding="utf-8") as handle:
        parsed = yaml.safe_load(handle)
    if not isinstance(parsed, dict) or "groups" not in parsed:
        fail("alert rules YAML must contain top-level 'groups'")

    dashboard_file = ROOT / "ops/observability/grafana/log-008-mvp2-ops-portal-dashboard.json"
    with dashboard_file.open("r", encoding="utf-8") as handle:
        dashboard = json.load(handle)
    if dashboard.get("title") != "LOG-008 MVP2 Ops Portal":
        fail("grafana dashboard title mismatch for log-008 portal")
    panels = dashboard.get("panels", [])
    if not isinstance(panels, list) or len(panels) == 0:
        fail("grafana dashboard must contain panels")

    script_file = ROOT / "scripts/run_demo_observability_stack.sh"
    script_text = script_file.read_text(encoding="utf-8")
    for token in REQUIRED_SCRIPT_SNIPPETS:
        if token not in script_text:
            fail(f"snapshot script does not reference required artifact: {token}")

    print("[PASS] observability pack validation passed")


if __name__ == "__main__":
    main()
