#!/usr/bin/env python3
"""Lightweight OpenAPI linter for repository specs.

Validates all docs/specs/openapi/*.openapi.yaml files with deterministic checks.
"""

from __future__ import annotations

from pathlib import Path
import re
import sys
import yaml

OPENAPI_DIR = Path(__file__).resolve().parent.parent / "docs" / "specs" / "openapi"
FILE_GLOB = "*.openapi.yaml"
HTTP_METHODS = {"get", "post", "put", "patch", "delete", "head", "options", "trace"}
OPENAPI_VERSION_RE = re.compile(r"^3\.\d+\.\d+$")


def load_yaml(path: Path) -> dict:
    with path.open("r", encoding="utf-8") as handle:
        data = yaml.safe_load(handle)
    if not isinstance(data, dict):
        raise ValueError("document is not a YAML object")
    return data


def lint_file(path: Path) -> list[str]:
    errors: list[str] = []
    try:
        spec = load_yaml(path)
    except Exception as exc:  # pylint: disable=broad-except
        return [f"{path}: failed to parse YAML: {exc}"]

    openapi_version = spec.get("openapi")
    if not isinstance(openapi_version, str) or not OPENAPI_VERSION_RE.match(openapi_version):
        errors.append(f"{path}: missing/invalid 'openapi' version (expected 3.x.y)")

    info = spec.get("info")
    if not isinstance(info, dict):
        errors.append(f"{path}: missing 'info' object")
    else:
        title = info.get("title")
        version = info.get("version")
        if not isinstance(title, str) or not title.strip():
            errors.append(f"{path}: missing 'info.title'")
        if not isinstance(version, str) or not version.strip():
            errors.append(f"{path}: missing 'info.version'")

    paths = spec.get("paths")
    if not isinstance(paths, dict):
        errors.append(f"{path}: missing/invalid 'paths' object")
        return errors

    operation_ids: set[str] = set()
    for route, path_item in paths.items():
        if not isinstance(route, str) or not route.startswith("/"):
            errors.append(f"{path}: invalid path key '{route}' (must start with '/')")
            continue
        if not isinstance(path_item, dict):
            errors.append(f"{path}: path item for '{route}' must be an object")
            continue
        for method, operation in path_item.items():
            if method not in HTTP_METHODS:
                continue
            if not isinstance(operation, dict):
                errors.append(f"{path}: operation {method.upper()} {route} must be an object")
                continue
            operation_id = operation.get("operationId")
            if not isinstance(operation_id, str) or not operation_id.strip():
                errors.append(f"{path}: operationId missing for {method.upper()} {route}")
            elif operation_id in operation_ids:
                errors.append(f"{path}: duplicate operationId '{operation_id}'")
            else:
                operation_ids.add(operation_id)

            responses = operation.get("responses")
            if not isinstance(responses, dict) or not responses:
                errors.append(f"{path}: responses missing for {method.upper()} {route}")
                continue
            valid_status = any(
                isinstance(code, str)
                and (code.isdigit() or code == "default" or (len(code) == 3 and code.endswith("XX")))
                for code in responses.keys()
            )
            if not valid_status:
                errors.append(
                    f"{path}: responses for {method.upper()} {route} has no valid status/default key"
                )

    return errors


def main() -> int:
    files = sorted(OPENAPI_DIR.glob(FILE_GLOB))
    if not files:
        print(f"No OpenAPI files found in {OPENAPI_DIR}", file=sys.stderr)
        return 1

    failures: list[str] = []
    for file_path in files:
        failures.extend(lint_file(file_path))

    if failures:
        print("OpenAPI lint failed:", file=sys.stderr)
        for failure in failures:
            print(f"  - {failure}", file=sys.stderr)
        return 1

    print(f"OpenAPI lint passed for {len(files)} files.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

