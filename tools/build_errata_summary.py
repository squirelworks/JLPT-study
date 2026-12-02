#!/usr/bin/env python3
"""Write data/errata/summary.tsv from the `N<level>-<section>.tsv` errata files.

The summary has one line per level, section, category and status with the number of
rows, then one `TOTAL` line per file. `--check` fails when the committed summary differs
from what the files give, so the summary cannot drift.

usage: build_errata_summary.py [--check] [DATA_ROOT]   (default: data/)
"""
from __future__ import annotations

import csv
import sys
from collections import Counter
from pathlib import Path

LEVELS = ("N1", "N2", "N3", "N4", "N5")
SECTIONS = ("kanji", "vocabulary")
HEADER = "level\tsection\tcategory\tstatus\tcount"


def read_tsv(path: Path) -> list[dict[str, str]]:
    with path.open(encoding="utf-8", newline="") as handle:
        return list(csv.DictReader(handle, delimiter="\t", quoting=csv.QUOTE_NONE))


def build(root: Path) -> str:
    counts: Counter = Counter()
    totals: Counter = Counter()
    for level in LEVELS:
        for section in SECTIONS:
            path = root / "errata" / f"{level}-{section}.tsv"
            if not path.is_file():
                continue
            for row in read_tsv(path):
                counts[(level, section, row["category"], row["status"])] += 1
                totals[(level, section)] += 1
    lines = [HEADER]
    for (level, section, category, status), count in sorted(counts.items()):
        lines.append(f"{level}\t{section}\t{category}\t{status}\t{count}")
    for level in LEVELS:
        for section in ("vocabulary", "kanji"):
            if (level, section) in totals:
                lines.append(f"{level}\t{section}\tTOTAL\t-\t{totals[(level, section)]}")
    return "\n".join(lines) + "\n"


def main(argv: list[str]) -> int:
    check = "--check" in argv
    args = [a for a in argv if not a.startswith("--")]
    root = Path(args[0]) if args else Path(__file__).resolve().parents[1] / "data"
    text = build(root)
    target = root / "errata" / "summary.tsv"
    if check:
        if not target.is_file() or target.read_text(encoding="utf-8") != text:
            print(f"{target} is out of date: run python tools/build_errata_summary.py", file=sys.stderr)
            return 1
        print(f"{target} is up to date")
        return 0
    target.write_text(text, encoding="utf-8")
    print(f"wrote {target}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
