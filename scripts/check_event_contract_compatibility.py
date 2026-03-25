#!/usr/bin/env python3
"""Check backward compatibility for event contract YAML files.

Rule:
- If a contract's schemaVersion did not increase from base ref, breaking field changes fail.
- Breaking changes considered:
  1) field removed
  2) field type changed
  3) field required flag changed from false->true
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
from pathlib import Path
from typing import Any

import yaml


REPO_ROOT = Path(__file__).resolve().parent.parent
CATALOG_PATH = REPO_ROOT / "docs" / "contracts" / "events" / "event-catalog.yaml"
CONTRACT_DIR = CATALOG_PATH.parent


def run_git_show(ref_path: str) -> str | None:
    try:
        result = subprocess.run(
            ["git", "show", ref_path],
            cwd=REPO_ROOT,
            check=True,
            capture_output=True,
            text=True,
        )
        return result.stdout
    except subprocess.CalledProcessError:
        return None


def load_yaml_text(text: str, name: str) -> dict[str, Any]:
    data = yaml.safe_load(text)
    if not isinstance(data, dict):
        raise ValueError(f"{name}: expected YAML object")
    return data


def load_current_yaml(path: Path) -> dict[str, Any]:
    with path.open("r", encoding="utf-8") as handle:
        data = yaml.safe_load(handle)
    if not isinstance(data, dict):
        raise ValueError(f"{path}: expected YAML object")
    return data


def to_bool(value: Any) -> bool:
    return bool(value) if isinstance(value, bool) else str(value).lower() == "true"


def flatten_fields(node: Any, prefix: str = "") -> dict[str, dict[str, Any]]:
    out: dict[str, dict[str, Any]] = {}
    if not isinstance(node, dict):
        return out

    for field_name, spec in node.items():
        field_path = f"{prefix}.{field_name}" if prefix else str(field_name)
        if not isinstance(spec, dict):
            out[field_path] = {"type": "unknown", "required": False}
            continue

        field_type = str(spec.get("type", "object"))
        required = to_bool(spec.get("required", False))
        out[field_path] = {"type": field_type, "required": required}

        nested = spec.get("fields")
        if isinstance(nested, dict):
            out.update(flatten_fields(nested, field_path))
    return out


def get_schema_version(contract: dict[str, Any]) -> int:
    version = contract.get("schemaVersion") or contract.get("version")
    try:
        return int(version)
    except (TypeError, ValueError):
        return 1


def load_catalog_contract_files() -> list[str]:
    catalog = load_current_yaml(CATALOG_PATH)
    contracts = catalog.get("contracts", [])
    if not isinstance(contracts, list):
        raise ValueError("event-catalog.yaml: contracts must be a list")
    files: list[str] = []
    for item in contracts:
        if isinstance(item, dict) and "contractFile" in item:
            files.append(str(item["contractFile"]))
    return files


def check_contract(base_ref: str, contract_file: str) -> list[str]:
    issues: list[str] = []
    current_path = CONTRACT_DIR / contract_file
    if not current_path.exists():
        return issues

    current = load_current_yaml(current_path)
    base_text = run_git_show(f"{base_ref}:docs/contracts/events/{contract_file}")
    if base_text is None:
        return issues  # new file or unavailable in base

    base = load_yaml_text(base_text, f"{base_ref}:{contract_file}")

    current_version = get_schema_version(current)
    base_version = get_schema_version(base)
    version_bumped = current_version > base_version

    base_fields = flatten_fields(base.get("fields"))
    current_fields = flatten_fields(current.get("fields"))

    for field_path, base_spec in base_fields.items():
        cur = current_fields.get(field_path)
        if cur is None:
            if not version_bumped:
                issues.append(
                    f"{contract_file}: removed field '{field_path}' without schemaVersion bump "
                    f"({base_version} -> {current_version})"
                )
            continue

        if base_spec.get("type") != cur.get("type") and not version_bumped:
            issues.append(
                f"{contract_file}: changed field type '{field_path}' "
                f"{base_spec.get('type')} -> {cur.get('type')} without schemaVersion bump "
                f"({base_version} -> {current_version})"
            )

        base_req = bool(base_spec.get("required"))
        cur_req = bool(cur.get("required"))
        if (not base_req) and cur_req and not version_bumped:
            issues.append(
                f"{contract_file}: changed field required flag '{field_path}' false->true "
                f"without schemaVersion bump ({base_version} -> {current_version})"
            )

    return issues


def main() -> int:
    parser = argparse.ArgumentParser(description="Check event contract compatibility.")
    parser.add_argument(
        "--base-ref",
        default="HEAD~1",
        help="Git ref used as baseline for compatibility checks (default: HEAD~1)",
    )
    parser.add_argument("--json", action="store_true", help="Print JSON output")
    args = parser.parse_args()

    contract_files = load_catalog_contract_files()
    all_issues: list[str] = []
    for contract_file in contract_files:
        all_issues.extend(check_contract(args.base_ref, contract_file))

    if args.json:
        print(json.dumps({"baseRef": args.base_ref, "issues": all_issues}, indent=2))
    else:
        print(f"Event contract compatibility check against {args.base_ref}")
        if all_issues:
            print("FAIL")
            for issue in all_issues:
                print(f"  - {issue}")
        else:
            print("PASS")

    return 1 if all_issues else 0


if __name__ == "__main__":
    sys.exit(main())

