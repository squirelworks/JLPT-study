#!/usr/bin/env python3
"""The list disclaimer may appear only in the root README, the PDF intro, and data/historical/.

Scans the repository (default: the repo root), so data/README.md, app/README.md and the
errata files must not repeat it. The app source under app/native/ is skipped; the About
screen is allowed to show the same notice."""

from __future__ import annotations

import sys
from pathlib import Path

NEEDLE = "no " + "official " + "jlpt"
ALLOWED = {
    "README.md": 1,
    "tools/jlptbuild.py": 1,
}
SKIP_DIRS = {".git", "dist", "__pycache__", ".venv", "historical"}
# App UI copy may include the notice for the About screen.
SKIP_PREFIXES = ("app/native/",)


def scan(root: Path) -> list[str]:
    errors: list[str] = []
    seen = {name: 0 for name in ALLOWED}
    for path in root.rglob("*"):
        if not path.is_file():
            continue
        if any(part in SKIP_DIRS for part in path.parts):
            continue
        if path.suffix.lower() in {".pdf", ".png", ".zip"}:
            continue
        relative = path.relative_to(root).as_posix()
        if relative.startswith(SKIP_PREFIXES):
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except UnicodeError:
            continue
        count = text.lower().count(NEEDLE)
        if relative in ALLOWED:
            seen[relative] = count
            continue
        if count:
            errors.append(f"{relative}: disclaimer appears {count} time(s)")
    for name, expected in ALLOWED.items():
        if seen.get(name, 0) != expected:
            errors.append(f"{name}: disclaimer appears {seen.get(name, 0)} time(s), expected {expected}")
    return errors


def main(argv: list[str] | None = None) -> int:
    root = Path(argv[0] if argv else Path(__file__).resolve().parents[1])
    errors = scan(root)
    for error in errors:
        print(f"error: {error}", file=sys.stderr)
    if errors:
        return 1
    print(f"{root}: disclaimer appears only in the README and the PDF intro")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
