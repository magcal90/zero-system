#!/usr/bin/env python3
from __future__ import annotations

import argparse
import re
import sys
from collections import Counter
from dataclasses import dataclass
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[1]
INV_PATH = REPO_ROOT / "docs/generated/annotations-inventory.md"
DICT_PATH = REPO_ROOT / "docs/generated/annotations-data-dictionary.md"

JAVA_EXCLUDE_DIRS = {
    ".git",
    ".idea",
    ".mvn",
    "target",
    "node_modules",
    "build",
    ".codex",
    ".agents",
}

LANG_CORE = {
    "Override": "java.lang.Override",
    "Deprecated": "java.lang.Deprecated",
    "SuppressWarnings": "java.lang.SuppressWarnings",
    "FunctionalInterface": "java.lang.FunctionalInterface",
    "SafeVarargs": "java.lang.SafeVarargs",
}

CATEGORY_RULES = [
    ("org.springframework.web.bind.annotation", "Spring Web MVC", "HTTP endpoint mapping and request/response binding."),
    ("org.springframework.stereotype", "Spring Stereotype", "Component role declaration for classpath scanning."),
    ("org.springframework.context.annotation", "Spring Configuration", "Bean factory methods and explicit configuration classes."),
    ("org.springframework.boot.autoconfigure", "Spring Boot Auto-Config", "Boot application bootstrap and conditional auto-configuration."),
    ("org.springframework.boot.context.properties", "Spring Boot Configuration Properties", "Typed configuration properties binding and scanning."),
    ("org.springframework.boot.test", "Spring Boot Test", "Boot test slice/bootstrap and test infrastructure wiring."),
    ("org.springframework.test.context", "Spring Test", "Spring test context and extension integration."),
    ("org.springframework.data.jpa.repository", "Spring Data JPA", "Repository scanning and query declarations."),
    ("org.springframework.transaction.annotation", "Spring Transaction", "Transactional boundaries and propagation semantics."),
    ("org.springframework.validation.annotation", "Spring Framework", "General Spring framework integration annotations."),
    ("org.springframework", "Spring Framework", "General Spring framework integration annotations."),
    ("org.junit.jupiter", "JUnit 5", "Unit/integration test declaration and lifecycle hooks."),
    ("org.mockito", "Mockito", "Mocking/stubbing setup for tests."),
    ("jakarta.persistence", "Jakarta Persistence (JPA)", "Entity mapping, keys, table/column metadata, converters, and relations."),
    ("jakarta.validation", "Jakarta Validation", "Request/model validation constraints for input correctness."),
    ("com.fasterxml.jackson.annotation", "Jackson", "JSON serialization/deserialization mapping customization."),
    ("tools.jackson.annotation", "Jackson", "JSON serialization/deserialization mapping customization."),
    ("org.springframework.scheduling.annotation", "Spring Scheduling", "Scheduled task execution and enablement."),
    ("java.lang", "Java Core", "Language-level override/deprecation/suppression semantics."),
]


@dataclass(frozen=True)
class AnnotationStat:
    name: str
    count: int
    fqn: str
    example: str


def _is_excluded(path: Path) -> bool:
    return any(part in JAVA_EXCLUDE_DIRS for part in path.parts)


def _java_files() -> list[Path]:
    files: list[Path] = []
    for p in REPO_ROOT.rglob("*.java"):
        rel = p.relative_to(REPO_ROOT)
        if _is_excluded(rel):
            continue
        files.append(p)
    return sorted(files)


def _import_map(content: str) -> dict[str, str]:
    mapping: dict[str, str] = {}
    for match in re.finditer(r"^\s*import\s+(?:static\s+)?([a-zA-Z_][\w.]*)(?:\.\*)?\s*;", content, flags=re.MULTILINE):
        imp = match.group(1)
        if imp.endswith(".*"):
            continue
        simple = imp.rsplit(".", 1)[-1]
        mapping[simple] = imp
    return mapping


def _strip_comments(content: str) -> str:
    # Remove block and line comments to avoid counting Javadoc tags as annotations.
    no_block = re.sub(r"/\*.*?\*/", "", content, flags=re.DOTALL)
    return re.sub(r"//.*?$", "", no_block, flags=re.MULTILINE)


def _extract_annotation_tokens(content: str) -> list[tuple[str, str | None]]:
    tokens: list[tuple[str, str | None]] = []
    for match in re.finditer(r"(?<![\w.])@([A-Za-z_][\w.]*)", content):
        raw = match.group(1)
        if raw == "interface":
            continue
        if "." in raw:
            name = raw.rsplit(".", 1)[-1]
            fqn_hint = raw
        else:
            name = raw
            fqn_hint = None
        if not name[:1].isupper():
            continue
        tokens.append((name, fqn_hint))
    return tokens


def _resolve_fqn(annotation: str, imports: dict[str, str], fqn_hint: str | None) -> str:
    if fqn_hint:
        return fqn_hint
    if annotation in imports:
        return imports[annotation]
    if annotation in LANG_CORE:
        return LANG_CORE[annotation]
    return "unknown"


def collect_stats() -> list[AnnotationStat]:
    counts: Counter[str] = Counter()
    fqns: dict[str, Counter[str]] = {}
    examples: dict[str, str] = {}

    for jf in _java_files():
        content = _strip_comments(jf.read_text(encoding="utf-8"))
        imports = _import_map(content)
        anns = _extract_annotation_tokens(content)
        rel = str(jf.relative_to(REPO_ROOT))

        for ann, fqn_hint in anns:
            counts[ann] += 1
            fqn = _resolve_fqn(ann, imports, fqn_hint)
            fqns.setdefault(ann, Counter())[fqn] += 1
            examples.setdefault(ann, rel)

    stats: list[AnnotationStat] = []
    for ann, count in counts.items():
        fqn_counts = fqns[ann]
        fqn = sorted(fqn_counts.items(), key=lambda kv: (-kv[1], kv[0]))[0][0]
        stats.append(AnnotationStat(name=ann, count=count, fqn=fqn, example=examples[ann]))
    stats.sort(key=lambda s: (-s.count, s.name.lower()))
    return stats


def _category_and_purpose(fqn: str) -> tuple[str, str]:
    for prefix, category, purpose in CATEGORY_RULES:
        if fqn.startswith(prefix):
            return category, purpose
    return "Other / Unknown", "Project-specific or less common framework annotation usage."


def render_inventory(stats: list[AnnotationStat]) -> str:
    lines = [
        "# Annotation Inventory",
        "",
        "Generated from `*.java` sources (excluding `target/`).",
        "",
        f"- Unique annotations: **{len(stats)}**",
        f"- Total annotation occurrences: **{sum(s.count for s in stats)}**",
        "",
        "| Annotation | Count | Likely FQN | Example File |",
        "|---|---:|---|---|",
    ]
    for s in stats:
        lines.append(f"| `@{s.name}` | {s.count} | `{s.fqn}` | `{s.example}` |")
    lines.append("")
    return "\n".join(lines)


def render_dictionary(stats: list[AnnotationStat]) -> str:
    lines = [
        "# Annotation Data Dictionary",
        "",
        "Generated from `*.java` sources (excluding `target/`).",
        "",
        "| Annotation | Category | Likely FQN | Purpose | Example File |",
        "|---|---|---|---|---|",
    ]
    for s in stats:
        category, purpose = _category_and_purpose(s.fqn)
        lines.append(
            f"| `@{s.name}` | {category} | `{s.fqn}` | {purpose} | `{s.example}` |"
        )
    lines.append("")
    return "\n".join(lines)


def write_or_check(path: Path, content: str, check: bool) -> bool:
    if check:
        existing = path.read_text(encoding="utf-8") if path.exists() else ""
        if existing != content:
            print(f"[FAIL] stale generated file: {path}")
            return False
        print(f"[PASS] up-to-date: {path}")
        return True

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")
    print(f"[PASS] wrote: {path}")
    return True


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate/check annotation inventory and data dictionary docs.")
    parser.add_argument("--check", action="store_true", help="Verify docs are up-to-date; do not write files.")
    args = parser.parse_args()

    stats = collect_stats()
    inventory = render_inventory(stats)
    dictionary = render_dictionary(stats)

    ok = True
    ok &= write_or_check(INV_PATH, inventory, args.check)
    ok &= write_or_check(DICT_PATH, dictionary, args.check)
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
