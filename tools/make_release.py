#!/usr/bin/env python3
"""Build the release files of one language (or all): the PDFs, a zip and a checksum file.

    python tools/make_release.py japanese --output ~/jlpt-release
    python tools/make_release.py all --output ~/jlpt-release --edition v1

For each language this writes, under `<output>/<language>/`:

  * the 15 PDFs: `N#-grammar-<id>.pdf`, `N#-kanji-<id>.pdf`, `N#-vocabulary-<id>.pdf` for N5 to N1,
    where <id> is the language folder name (`japanese`, `chinese-traditional`, ...);
  * `JLPT-study-<id>.zip` with the 15 PDFs and an `ATTRIBUTION.txt`;
  * `SHA256SUMS.txt` (`sha256sum -c` format) for the PDFs and the zip;
  * `RELEASE-NOTES.md`, filled in from `docs/release-notes-template.md`.

Asset names are plain ASCII, with no spaces or parentheses (GitHub rewrites those): they use the
language id, not the display label ("Traditional Chinese (Taiwan)"), which stays in the release
title and notes.

It refuses to run when the data does not validate, when the language is not marked complete in
`data/manifest.json`, or when the output folder is inside the repository (PDFs are never
committed). It does not create a release or a tag: the `gh release create` command to run
afterwards is printed, and the plan is in `docs/releases.md`.

usage: make_release.py LANGUAGE|all --output DIR [--edition v1] [--root DATA_ROOT] [--date YYYY-MM-DD]
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys
import zipfile
from datetime import date
from pathlib import Path
from string import Template

sys.path.insert(0, str(Path(__file__).resolve().parent))

from jlptbuild import (  # noqa: E402
    DATA_ROOT,
    LANG_LABEL,
    LANG_NATIVE,
    LANGUAGES,
    LEVELS,
    REPO_ROOT,
    attribution_text,
    build_tree,
    pdf_filename,
    validate_tree,
)

TEMPLATE = REPO_ROOT / "docs" / "release-notes-template.md"
SECTIONS = ("grammar", "kanji", "vocabulary")
# Publication order: Japanese last, so that it is the newest release and GitHub's "latest".
PUBLISH_ORDER = tuple(lang for lang in LANGUAGES if lang != "japanese") + ("japanese",)


def release_pdf_name(level: str, section: str, lang: str) -> str:
    """ASCII asset name of one release PDF, e.g. N5-grammar-chinese-traditional.pdf."""
    return f"{level}-{section}-{lang}.pdf"


def release_zip_name(lang: str) -> str:
    return f"JLPT-study-{lang}.zip"


def git_commit(root: Path) -> str:
    try:
        out = subprocess.run(
            ["git", "-C", str(root), "rev-parse", "--short=12", "HEAD"], capture_output=True, text=True, check=True
        )
        return out.stdout.strip()
    except (OSError, subprocess.CalledProcessError):
        return "unknown"


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for block in iter(lambda: handle.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


def manifest_counts(root: Path, lang: str) -> tuple[dict[str, int], bool]:
    """Entries per section (all levels) of the Japanese master, and whether `lang` is complete."""
    manifest = json.loads((root / "manifest.json").read_text(encoding="utf-8"))
    totals = {section: sum(manifest["entries"][section].values()) for section in SECTIONS}
    entry = next(item for item in manifest["languages"] if item["name"] == LANG_LABEL[lang])
    return totals, bool(entry["complete"])


def tag_for(edition: str, lang: str) -> str:
    return f"{edition}-{lang}"


def notes_text(lang: str, edition: str, root: Path, when: str) -> str:
    totals, _ = manifest_counts(root, lang)
    values = {
        "language": LANG_LABEL[lang],
        "lang_id": lang,
        "native_name": LANG_NATIVE[lang],
        "tag": tag_for(edition, lang),
        "edition": edition,
        "commit": git_commit(root),
        "date": when,
        "grammar": totals["grammar"],
        "kanji": totals["kanji"],
        "vocabulary": totals["vocabulary"],
    }
    text = Template(TEMPLATE.read_text(encoding="utf-8")).substitute(values)
    return re.sub(r"\A<!--.*?-->\s*", "", text, flags=re.S)  # the template's own comment


def make_one(root: Path, output: Path, lang: str, edition: str, when: str) -> list[str]:
    """Build one language. Returns a list of problems (empty when it worked)."""
    _, complete = manifest_counts(root, lang)
    if not complete:
        return [f"{lang}: not complete in manifest.json"]
    folder = output / lang
    folder.mkdir(parents=True, exist_ok=True)
    for old in folder.glob("*"):
        if old.is_file():
            old.unlink()
    # The build names its PDFs with the display label and Japanese section names; build in a
    # scratch folder and copy to the plain ASCII release names.
    scratch = output / "_build"
    result = build_tree(root, scratch, bundle=False, strict=True, languages=(lang,))
    if result.errors:
        return [f"{lang}: {error}" for error in result.errors]
    pairs = [
        (scratch / lang / pdf_filename(level, section, lang), folder / release_pdf_name(level, section, lang))
        for level in LEVELS
        for section in SECTIONS
    ]
    missing = [source.name for source, _ in pairs if not source.is_file()]
    if missing:
        return [f"{lang}: missing {', '.join(missing)}"]
    expected = [target.name for _, target in pairs]
    for source, target in pairs:
        shutil.copyfile(source, target)
    shutil.rmtree(scratch, ignore_errors=True)
    zip_path = folder / release_zip_name(lang)
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        for name in expected:
            archive.write(folder / name, name)
        archive.writestr("ATTRIBUTION.txt", attribution_text(lang, release=True))
    sums = [f"{sha256(folder / name)}  {name}" for name in expected + [zip_path.name]]
    (folder / "SHA256SUMS.txt").write_text("\n".join(sums) + "\n", encoding="utf-8")
    (folder / "RELEASE-NOTES.md").write_text(notes_text(lang, edition, root, when), encoding="utf-8")
    return []


def release_command(lang: str, edition: str, folder: Path) -> str:
    latest = "--latest" if lang == "japanese" else "--latest=false"
    assets = f'"{folder}"/*.pdf "{folder}/{release_zip_name(lang)}" "{folder}/SHA256SUMS.txt"'
    return (
        f'gh release create {tag_for(edition, lang)} {assets} -R squirelworks/JLPT-study --target main '
        f'--title "JLPT study: {LANG_LABEL[lang]} ({edition})" --notes-file "{folder}/RELEASE-NOTES.md" {latest}'
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Build release PDFs, zip and checksums for one language or all.")
    parser.add_argument("language", help="a language folder name (japanese, english, ...) or 'all'")
    parser.add_argument("--output", type=Path, required=True, help="output folder, outside the repository")
    parser.add_argument("--edition", default="v1", help="edition prefix of the tag (default v1)")
    parser.add_argument("--root", type=Path, default=DATA_ROOT, help="data root (default data/)")
    parser.add_argument("--date", default=date.today().isoformat(), help="date written in the notes")
    args = parser.parse_args(argv)

    output = args.output.expanduser().resolve()
    if output == REPO_ROOT or REPO_ROOT in output.parents:
        print(f"error: --output {output} is inside the repository; PDFs are never committed", file=sys.stderr)
        return 2
    if args.language == "all":
        languages = PUBLISH_ORDER
    elif args.language in LANGUAGES:
        languages = (args.language,)
    else:
        print(f"error: unknown language {args.language!r}; choose one of {', '.join(LANGUAGES)} or all", file=sys.stderr)
        return 2

    errors, _warnings = validate_tree(args.root, strict=True)
    if errors:
        for error in errors[:20]:
            print(f"error: {error}", file=sys.stderr)
        print("error: the data does not validate; fix it before building a release", file=sys.stderr)
        return 1

    failed = False
    commands = []
    for lang in languages:
        print(f"== {lang}", flush=True)
        problems = make_one(args.root, output, lang, args.edition, args.date)
        for problem in problems:
            print(f"error: {problem}", file=sys.stderr)
        failed = failed or bool(problems)
        if not problems:
            folder = output / lang
            print(f"   {len(list(folder.glob('*.pdf')))} PDFs, zip and SHA256SUMS.txt in {folder}")
            commands.append(release_command(lang, args.edition, folder))
    if commands:
        print("\nTo publish after the merge to main (this tool does not run it; Japanese last so it is 'latest'):")
        for command in commands:
            print(f"  {command}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
