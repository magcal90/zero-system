#!/usr/bin/env python3
import pathlib
import sys

DOCS_DIR = pathlib.Path(__file__).resolve().parent.parent / "docs"

errors = []

for md_file in DOCS_DIR.rglob("*.md"):
    content = md_file.read_text(encoding="utf-8").splitlines()
    if not content:
        errors.append(f"{md_file}: file is empty")
        continue
    if not content[0].lstrip().startswith("#"):
        errors.append(f"{md_file}: first line should be a Markdown heading")
    for idx, line in enumerate(content, start=1):
        if line.rstrip() != line:
            errors.append(f"{md_file}:{idx}: trailing whitespace")

if errors:
    print("Doc lint failures:")
    for err in errors:
        print(f" - {err}")
    sys.exit(1)

print("Documentation lint passed for", DOCS_DIR)
