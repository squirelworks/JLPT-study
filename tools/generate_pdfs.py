#!/usr/bin/env python3
"""Generate one PDF per language, level and section, plus a zip per language."""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from jlptbuild import main_generate

if __name__ == "__main__":
    sys.exit(main_generate())
