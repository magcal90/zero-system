#!/usr/bin/env python3
import argparse
import pathlib
import sys
import xml.etree.ElementTree as ET

NS = {"m": "http://maven.apache.org/POM/4.0.0"}

# (group_id, artifact_prefix, exact_match)
BANNED = [
    ("org.junit.jupiter", "", False),
    ("org.junit.vintage", "", False),
    ("junit", "junit", True),
    ("org.mockito", "", False),
    ("org.assertj", "assertj-core", True),
    ("org.hamcrest", "hamcrest", False),
    ("org.springframework.boot", "spring-boot-starter-test", True),
    ("org.springframework.kafka", "spring-kafka-test", True),
    ("org.springframework.batch", "spring-batch-test", True),
    ("org.springframework.restdocs", "", False),
    ("org.springframework.cloud", "spring-cloud-stream-test-binder", True),
    ("com.zero", "zero-test-starter", True),
]


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(
        description="Fail when test libraries are declared outside test scope in direct Maven dependencies."
    )
    p.add_argument(
        "--roots",
        required=True,
        help="Comma-separated module roots to scan for pom.xml files",
    )
    return p.parse_args()


def matches_banned(group_id: str, artifact_id: str) -> bool:
    for banned_group, banned_artifact, exact in BANNED:
        if group_id != banned_group:
            continue
        if exact:
            if artifact_id == banned_artifact:
                return True
        else:
            if not banned_artifact or artifact_id.startswith(banned_artifact):
                return True
    return False


def get_text(node: ET.Element | None) -> str:
    return "" if node is None or node.text is None else node.text.strip()


def scan_pom(path: pathlib.Path) -> list[tuple[str, str, str]]:
    issues = []
    try:
        tree = ET.parse(path)
    except ET.ParseError as exc:
        return [("<parse-error>", str(exc), "")]

    root = tree.getroot()
    deps_parent = root.find("m:dependencies", NS)
    if deps_parent is None:
        return issues

    for dep in deps_parent.findall("m:dependency", NS):
        group_id = get_text(dep.find("m:groupId", NS))
        artifact_id = get_text(dep.find("m:artifactId", NS))
        scope = get_text(dep.find("m:scope", NS)) or "compile"

        if not group_id or not artifact_id:
            continue
        if not matches_banned(group_id, artifact_id):
            continue
        if scope != "test":
            issues.append((group_id, artifact_id, scope))
    return issues


def main() -> int:
    args = parse_args()
    repo_root = pathlib.Path.cwd()
    roots = [r.strip() for r in args.roots.split(",") if r.strip()]

    pom_paths: list[pathlib.Path] = []
    for root in roots:
        root_path = repo_root / root
        if not root_path.exists():
            continue
        pom_paths.extend(sorted(root_path.rglob("pom.xml")))

    all_issues: list[tuple[pathlib.Path, str, str, str]] = []
    for pom in pom_paths:
        for group_id, artifact_id, scope in scan_pom(pom):
            all_issues.append((pom, group_id, artifact_id, scope))

    if not all_issues:
        print("[arch-gate] test-lib-scope check PASS")
        return 0

    print("[arch-gate] test-lib-scope check FAIL")
    print("Found test libraries outside <scope>test</scope>:")
    for pom, group_id, artifact_id, scope in all_issues:
        rel = pom.relative_to(repo_root)
        print(f"- {rel}: {group_id}:{artifact_id} (scope={scope})")
    return 1


if __name__ == "__main__":
    sys.exit(main())
