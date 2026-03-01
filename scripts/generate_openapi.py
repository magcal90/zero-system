#!/usr/bin/env python3
"""Generate consolidated OpenAPI spec from per-service specs.

Source specs: docs/specs/openapi/*-service.openapi.yaml
Output: docs/specs/openapi/zero-system.openapi.yaml
"""

from __future__ import annotations

from collections import OrderedDict
from pathlib import Path
import sys
import yaml

OPENAPI_DIR = Path(__file__).resolve().parent.parent / "docs" / "specs" / "openapi"
OUTPUT_FILE = OPENAPI_DIR / "zero-system.openapi.yaml"


def load_yaml(path: Path) -> dict:
    with path.open("r", encoding="utf-8") as f:
        data = yaml.safe_load(f)
    if not isinstance(data, dict):
        raise ValueError(f"{path} does not contain a YAML mapping")
    return data


def merge_mapping(dst: OrderedDict, src: dict, kind: str, source_name: str) -> None:
    for key, value in src.items():
        if key in dst:
            if dst[key] != value:
                raise ValueError(
                    f"Conflict in {kind} '{key}' from {source_name}: value differs from existing definition"
                )
            continue
        dst[key] = value


def merge_paths(dst: OrderedDict, src: dict, source_name: str, warnings: list[str]) -> None:
    for path_key, path_item in src.items():
        if path_key not in dst:
            dst[path_key] = path_item
            continue
        existing_item = dst[path_key]
        if not isinstance(existing_item, dict) or not isinstance(path_item, dict):
            raise ValueError(f"Invalid path item for '{path_key}' in {source_name}")
        for method, operation in path_item.items():
            if method in existing_item:
                if existing_item[method] != operation:
                    warnings.append(
                        f"Skipped duplicate operation {method.upper()} {path_key} from {source_name}"
                    )
                    continue
            else:
                existing_item[method] = operation


def to_builtin(value):
    if isinstance(value, OrderedDict):
        return {k: to_builtin(v) for k, v in value.items()}
    if isinstance(value, dict):
        return {k: to_builtin(v) for k, v in value.items()}
    if isinstance(value, list):
        return [to_builtin(v) for v in value]
    return value


def main() -> int:
    service_files = sorted(
        p for p in OPENAPI_DIR.glob("*-service.openapi.yaml") if p.name != OUTPUT_FILE.name
    )
    if not service_files:
        print("No per-service OpenAPI files found.", file=sys.stderr)
        return 1

    merged_paths: OrderedDict[str, dict] = OrderedDict()
    merged_components: OrderedDict[str, OrderedDict[str, dict]] = OrderedDict()
    merged_tags: OrderedDict[str, dict] = OrderedDict()
    warnings: list[str] = []

    for spec_path in service_files:
        spec = load_yaml(spec_path)
        paths = spec.get("paths", {}) or {}
        components = spec.get("components", {}) or {}
        tags = spec.get("tags", []) or []

        if not isinstance(paths, dict):
            raise ValueError(f"{spec_path}: 'paths' must be a mapping")
        if not isinstance(components, dict):
            raise ValueError(f"{spec_path}: 'components' must be a mapping")
        if not isinstance(tags, list):
            raise ValueError(f"{spec_path}: 'tags' must be a list")

        merge_paths(merged_paths, paths, spec_path.name, warnings)

        for component_kind, component_map in components.items():
            if not isinstance(component_map, dict):
                raise ValueError(
                    f"{spec_path}: components.{component_kind} must be a mapping"
                )
            bucket = merged_components.setdefault(component_kind, OrderedDict())
            merge_mapping(bucket, component_map, f"components.{component_kind}", spec_path.name)

        for tag in tags:
            if not isinstance(tag, dict) or "name" not in tag:
                raise ValueError(f"{spec_path}: tag entries must be objects with a 'name'")
            name = str(tag["name"])
            if name in merged_tags and merged_tags[name] != tag:
                raise ValueError(f"Conflicting tag definition '{name}' in {spec_path.name}")
            merged_tags[name] = tag

    merged = OrderedDict(
        [
            ("openapi", "3.1.0"),
            (
                "info",
                {
                    "title": "Zero System API",
                    "version": "1.0.0",
                    "description": "Consolidated HTTP API contract generated from per-service specs.",
                },
            ),
            ("servers", [{"url": "/"}]),
            ("paths", merged_paths),
        ]
    )

    if merged_tags:
        merged["tags"] = list(merged_tags.values())

    if merged_components:
        merged["components"] = OrderedDict(
            (k, v) for k, v in merged_components.items() if v
        )

    with OUTPUT_FILE.open("w", encoding="utf-8") as f:
        yaml.safe_dump(to_builtin(merged), f, sort_keys=False)

    for warning in warnings:
        print(f"WARNING: {warning}", file=sys.stderr)
    print(f"Generated {OUTPUT_FILE} from {len(service_files)} service spec files")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
