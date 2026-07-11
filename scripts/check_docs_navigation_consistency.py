#!/usr/bin/env python3
from __future__ import annotations

import pathlib
import sys


ROOT = pathlib.Path(__file__).resolve().parent.parent
DOCS = ROOT / "docs"
SERVICES_README = DOCS / "services" / "README.md"
WIKI_INDEX = DOCS / "llm-wiki" / "index.md"
GENERATED_README = DOCS / "generated" / "README.md"


def main() -> int:
    errors: list[str] = []

    services_text = SERVICES_README.read_text(encoding="utf-8")
    for overview in sorted((DOCS / "services").glob("*/overview.md")):
        rel = overview.relative_to(DOCS / "services").as_posix()
        if rel not in services_text:
            errors.append(f"{SERVICES_README}: missing service overview link `{rel}`")

    wiki_text = WIKI_INDEX.read_text(encoding="utf-8")
    wiki_dir = DOCS / "llm-wiki"
    exempt = {"README.md", "index.md", "log.md"}
    for page in sorted(wiki_dir.glob("*.md")):
        if page.name in exempt:
            continue
        if page.name not in wiki_text:
            errors.append(f"{WIKI_INDEX}: missing wiki page link `{page.name}`")

    if not GENERATED_README.exists():
        errors.append(f"{GENERATED_README}: generated docs overview is required")

    if errors:
        print("Documentation navigation consistency failures:")
        for error in errors:
            print(f" - {error}")
        return 1

    print("Documentation navigation consistency passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
