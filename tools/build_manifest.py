#!/usr/bin/env python3
"""Write (or check) data/manifest.json, the machine-readable index of the study data.

The manifest lists the levels and sections, how many entries each master has, and
for every language its folder, BCP 47 code, English and native name, text direction,
and per section and level the number of entries and whether the copy is complete.
It is generated from the files under data/; never edit it by hand.

  * Languages are ordered with Japanese (the master, at each section root) first,
    then the translations in the project order.
  * `entries` of a language is the number of entries in its file for that section
    and level (0 if the file does not exist).
  * `complete` is true when the file exists, has as many entries as the Japanese
    master, and every entry has its text: a non-empty `explainer` for kanji and
    vocabulary rows, a non-empty `meaning` for grammar entries.
  * A language's own `complete` is true when all fifteen of its section/level
    files are complete.

usage: build_manifest.py [--check] [DATA_ROOT]     (default root: data/)
  --check   do not write; exit 1 if data/manifest.json is missing or out of date
"""

from __future__ import annotations

import csv
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from jlptbuild import (  # noqa: E402
    DATA_ROOT,
    LANG_FOLDERS,
    LANG_HTML,
    LANG_LABEL,
    LANG_NATIVE,
    LANGUAGES,
    LEVELS,
    RTL_LANGS,
    lang_dir,
)

SCHEMA_VERSION = 1
SECTIONS = ("grammar", "kanji", "vocabulary")
FILENAMES = {"grammar": "grammar.json", "kanji": "kanji.csv", "vocabulary": "vocabulary.csv"}
SCHEMA_PATH = Path("schema") / "manifest.schema.json"
MANIFEST_NAME = "manifest.json"


def read_entries(path: Path, section: str) -> tuple[int, bool]:
    """Return (entry count, every entry has its explainer/meaning) for one file."""
    if not path.is_file():
        return 0, False
    if section == "grammar":
        entries = json.loads(path.read_text(encoding="utf-8"))
        text = [str(entry.get("meaning", "")).strip() for entry in entries]
    else:
        with path.open(encoding="utf-8", newline="") as handle:
            rows = list(csv.DictReader(handle))
        text = [(row.get("explainer") or "").strip() for row in rows]
    return len(text), bool(text) and all(text)


def build_manifest(root: Path) -> dict:
    master_counts: dict[str, dict[str, int]] = {section: {} for section in SECTIONS}
    languages = []
    for lang in LANGUAGES:
        sections: dict[str, dict[str, dict]] = {section: {} for section in SECTIONS}
        for section in SECTIONS:
            for level in LEVELS:
                path = lang_dir(root, level, lang, section) / FILENAMES[section]
                entries, filled = read_entries(path, section)
                if lang == "japanese":
                    master_counts[section][level] = entries
                complete = filled and entries == master_counts[section][level]
                sections[section][level] = {"entries": entries, "complete": complete}
        languages.append(
            {
                "code": LANG_HTML[lang],
                "folder": None if lang == "japanese" else lang,
                "name": LANG_LABEL[lang],
                "native_name": LANG_NATIVE[lang],
                "direction": "rtl" if lang in RTL_LANGS else "ltr",
                "complete": all(
                    cell["complete"] for by_level in sections.values() for cell in by_level.values()
                ),
                "sections": sections,
            }
        )
    return {
        "schema_version": SCHEMA_VERSION,
        "levels": list(LEVELS),
        "sections": list(SECTIONS),
        "entries": master_counts,
        "languages": languages,
    }


def render(manifest: dict) -> str:
    return json.dumps(manifest, ensure_ascii=False, indent=2) + "\n"


def validate_manifest(manifest: dict, root: Path) -> list[str]:
    """Validate against data/schema/manifest.schema.json."""
    import jsonschema

    schema_file = root / SCHEMA_PATH
    if not schema_file.is_file():
        schema_file = DATA_ROOT / SCHEMA_PATH
    schema = json.loads(schema_file.read_text(encoding="utf-8"))
    validator = jsonschema.Draft202012Validator(schema)
    return [f"{'/'.join(map(str, err.absolute_path))}: {err.message}" for err in validator.iter_errors(manifest)]


def main(argv: list[str] | None = None) -> int:
    args = list(sys.argv[1:] if argv is None else argv)
    check = "--check" in args
    positional = [arg for arg in args if not arg.startswith("--")]
    root = Path(positional[0]) if positional else DATA_ROOT
    manifest = build_manifest(root)
    problems = validate_manifest(manifest, root)
    for problem in problems:
        print(f"error: manifest does not match its schema: {problem}", file=sys.stderr)
    if problems:
        return 1
    text = render(manifest)
    target = root / MANIFEST_NAME
    if check:
        if not target.is_file() or target.read_text(encoding="utf-8") != text:
            print(
                f"error: {target} is missing or out of date; run python tools/build_manifest.py",
                file=sys.stderr,
            )
            return 1
        print(f"{target}: up to date")
        return 0
    target.write_text(text, encoding="utf-8", newline="\n")
    print(f"wrote {target}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
