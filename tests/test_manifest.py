#!/usr/bin/env python3
"""Checks for tools/build_manifest.py and data/manifest.json."""

from __future__ import annotations

import json
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "data"
sys.path.insert(0, str(ROOT / "tools"))

import jsonschema

from build_manifest import build_manifest, main as manifest_main, render, validate_manifest
from jlptbuild import LANG_FOLDERS, LEVELS


def small_tree(root: Path) -> None:
    """A copy of the N5 fixtures under every level, with the grammar from N5."""
    fixture = ROOT / "tests" / "fixtures" / "N5"
    for level in LEVELS:
        shutil.copytree(fixture, root / level)


class ManifestTests(unittest.TestCase):
    def test_committed_manifest_is_up_to_date_and_valid(self):
        manifest = build_manifest(DATA)
        self.assertEqual(validate_manifest(manifest, DATA), [])
        self.assertEqual((DATA / "manifest.json").read_text(encoding="utf-8"), render(manifest))

    def test_languages_japanese_first_with_codes_and_directions(self):
        languages = build_manifest(DATA)["languages"]
        self.assertEqual(languages[0]["code"], "ja")
        self.assertIsNone(languages[0]["folder"])
        self.assertEqual([lang["folder"] for lang in languages[1:]], list(LANG_FOLDERS))
        self.assertEqual(len({lang["code"] for lang in languages}), len(languages))
        directions = {lang["folder"]: lang["direction"] for lang in languages}
        self.assertEqual(directions["arabic"], "rtl")
        self.assertEqual({d for f, d in directions.items() if f != "arabic"}, {"ltr"})
        for lang in languages:
            self.assertTrue(lang["name"] and lang["native_name"])

    def test_counts_match_the_master_and_every_language_is_complete(self):
        manifest = build_manifest(DATA)
        self.assertEqual(manifest["levels"], list(LEVELS))
        for lang in manifest["languages"]:
            self.assertTrue(lang["complete"], lang["code"])
            for section, by_level in lang["sections"].items():
                for level, cell in by_level.items():
                    self.assertEqual(cell["entries"], manifest["entries"][section][level])
        self.assertEqual(manifest["entries"]["grammar"]["N5"], 40)

    def test_an_empty_explainer_makes_the_copy_and_language_incomplete(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            small_tree(root)
            manifest = build_manifest(root)
            self.assertEqual(validate_manifest(manifest, root), [])
            greek = next(lang for lang in manifest["languages"] if lang["folder"] == "greek")
            self.assertTrue(greek["complete"])
            path = root / "N4" / "vocabulary" / "greek" / "vocabulary.csv"
            lines = path.read_text(encoding="utf-8").splitlines()
            number, vocab, reading, _ = lines[1].split(",", 3)
            lines[1] = ",".join([number, vocab, reading, ""])
            path.write_text("\n".join(lines) + "\n", encoding="utf-8")
            greek = next(lang for lang in build_manifest(root)["languages"] if lang["folder"] == "greek")
            self.assertFalse(greek["sections"]["vocabulary"]["N4"]["complete"])
            self.assertEqual(greek["sections"]["vocabulary"]["N4"]["entries"], 2)
            self.assertTrue(greek["sections"]["vocabulary"]["N5"]["complete"])
            self.assertFalse(greek["complete"])

    def test_empty_grammar_meaning_and_missing_file_are_incomplete(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            small_tree(root)
            grammar = root / "N3" / "grammar" / "korean" / "grammar.json"
            data = json.loads(grammar.read_text(encoding="utf-8"))
            data[0]["meaning"] = " "
            grammar.write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")
            (root / "N2" / "kanji" / "latin" / "kanji.csv").unlink()
            languages = {lang["folder"]: lang for lang in build_manifest(root)["languages"]}
            self.assertFalse(languages["korean"]["sections"]["grammar"]["N3"]["complete"])
            self.assertTrue(languages["korean"]["sections"]["grammar"]["N5"]["complete"])
            missing = languages["latin"]["sections"]["kanji"]["N2"]
            self.assertEqual(missing, {"entries": 0, "complete": False})

    def test_check_mode_flags_a_missing_or_stale_manifest(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            small_tree(root)
            self.assertEqual(manifest_main(["--check", str(root)]), 1)  # missing
            self.assertEqual(manifest_main([str(root)]), 0)  # write
            self.assertEqual(manifest_main(["--check", str(root)]), 0)
            stale = json.loads((root / "manifest.json").read_text(encoding="utf-8"))
            stale["entries"]["kanji"]["N5"] += 1
            (root / "manifest.json").write_text(json.dumps(stale), encoding="utf-8")
            self.assertEqual(manifest_main(["--check", str(root)]), 1)

    def test_schema_rejects_bad_manifests(self):
        schema = json.loads((DATA / "schema" / "manifest.schema.json").read_text(encoding="utf-8"))
        validator = jsonschema.Draft202012Validator(schema)
        good = build_manifest(DATA)
        self.assertEqual(list(validator.iter_errors(good)), [])
        bad = json.loads(json.dumps(good))
        bad["languages"][1]["direction"] = "up"
        self.assertTrue(list(validator.iter_errors(bad)))
        bad = json.loads(json.dumps(good))
        del bad["languages"][0]["sections"]["kanji"]["N3"]
        self.assertTrue(list(validator.iter_errors(bad)))
        bad = json.loads(json.dumps(good))
        bad["languages"][0]["extra"] = 1
        self.assertTrue(list(validator.iter_errors(bad)))


if __name__ == "__main__":
    unittest.main()
