#!/usr/bin/env python3
"""Check that the relative links in the Markdown files resolve.

For every `[text](target)` in a `.md` file (outside code blocks and code spans) that is not an
http(s) or mailto link, the target file or folder must exist, and a `#anchor` must match a
heading of the target Markdown file (GitHub's heading slugs). `data/historical/` (the old
archive) is skipped.

usage: check_links.py [REPO_ROOT]
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

SKIP_DIRS = {".git", "dist", "__pycache__", ".venv", "historical", "node_modules"}
LINK = re.compile(r"(?<!\!)\[[^\]]*\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")


def slug(heading: str) -> str:
    text = re.sub(r"`", "", heading.strip().lower())
    text = re.sub(r"[^\w\- ]", "", text, flags=re.UNICODE)
    return text.replace(" ", "-")


def strip_code(text: str) -> str:
    text = re.sub(r"^```.*?^```", "", text, flags=re.S | re.M)
    return re.sub(r"`[^`\n]*`", "", text)


def anchors(path: Path) -> set[str]:
    found: set[str] = set()
    counts: dict[str, int] = {}
    for line in strip_code(path.read_text(encoding="utf-8")).splitlines():
        match = re.match(r"#{1,6}\s+(.*)", line)
        if match:
            base = slug(match.group(1))
            number = counts.get(base, 0)
            counts[base] = number + 1
            found.add(base if number == 0 else f"{base}-{number}")
    return found


def check(root: Path) -> list[str]:
    errors: list[str] = []
    for path in sorted(root.rglob("*.md")):
        if any(part in SKIP_DIRS for part in path.relative_to(root).parts):
            continue
        for target in LINK.findall(strip_code(path.read_text(encoding="utf-8"))):
            if re.match(r"[a-z][a-z0-9+.-]*:", target):
                continue
            name, _, anchor = target.partition("#")
            destination = path if not name else (path.parent / name).resolve()
            where = path.relative_to(root).as_posix()
            if not destination.exists():
                errors.append(f"{where}: link {target!r} does not resolve")
            elif anchor and destination.is_file() and destination.suffix == ".md":
                if anchor.lower() not in anchors(destination):
                    errors.append(f"{where}: link {target!r}: no heading #{anchor}")
    return errors


def main(argv: list[str] | None = None) -> int:
    root = Path(argv[0] if argv else Path(__file__).resolve().parents[1]).resolve()
    errors = check(root)
    for error in errors:
        print(f"error: {error}", file=sys.stderr)
    if errors:
        return 1
    print(f"{root}: all relative Markdown links resolve")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
