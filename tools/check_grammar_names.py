#!/usr/bin/env python3
"""Fail if a grammar filename or id still uses the placeholder slug.

Ids stay n5-001 style and must follow the historical index order, which is
also the order of the renamed NN-slug.md files.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

LEVELS = ("N5", "N4", "N3", "N2", "N1")
ROW = re.compile(r"^\|\s*(\d+)\s*\|\s*.*?\|\s*\[[^\]]*\]\(([^)]+)\)\s*\|\s*$")
# Split so this checker does not itself match the filename rule.
PLACEHOLDER = "it" + "em"


def index_rows(path: Path) -> list[tuple[str, str]]:
    rows = []
    for line in path.read_text(encoding="utf-8").splitlines():
        match = ROW.match(line.strip())
        if match:
            rows.append((match.group(1), match.group(2)))
    return rows


def check(root: Path) -> list[str]:
    errors: list[str] = []
    for base in [root / "historical", *[root / level for level in LEVELS]]:
        if not base.is_dir():
            continue
        for path in base.rglob("*"):
            if path.is_file() and "grammar" in path.parts and PLACEHOLDER in path.name.lower():
                errors.append(f"filename contains {PLACEHOLDER}: {path.relative_to(root)}")
    for level in LEVELS:
        grammar = root / level / "grammar"
        if not grammar.is_dir():
            continue
        for path in grammar.rglob("grammar.json"):
            data = json.loads(path.read_text(encoding="utf-8"))
            for entry in data:
                ident = str(entry.get("id", ""))
                if PLACEHOLDER in ident.lower():
                    errors.append(f"id contains {PLACEHOLDER}: {path.relative_to(root)} {ident}")
        index = root / "historical" / level / "grammar" / "index.md"
        master = grammar / "grammar.json"
        if not index.is_file() or not master.is_file():
            continue
        rows = index_rows(index)
        data = json.loads(master.read_text(encoding="utf-8"))
        if len(rows) != len(data):
            errors.append(f"{level}: index has {len(rows)} patterns, JSON has {len(data)}")
            continue
        digit = level[1]
        for (number, filename), entry in zip(rows, data):
            expected = f"n{digit}-{int(number):03d}"
            if entry.get("id") != expected:
                errors.append(f"{level}: id {entry.get('id')} should be {expected} for {filename}")
            if not filename.startswith(f"{int(number):02d}-"):
                errors.append(f"{level}: {filename} does not keep the {number} prefix")
            target = root / "historical" / level / "grammar" / filename
            if not target.is_file():
                errors.append(f"missing historical file {target.relative_to(root)}")
    return errors


def main(argv: list[str] | None = None) -> int:
    root = Path(argv[0] if argv else Path(__file__).resolve().parents[1] / "data")
    errors = check(root)
    for error in errors:
        print(f"error: {error}", file=sys.stderr)
    if errors:
        return 1
    print(f"{root}: grammar filenames and ids have no placeholder slug")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
