"""Build JLPT study PDFs and check language copies against the master CSVs.

Japanese content lives at the section root. Other languages live in
``english/``, ``chinese/``, ``korean/``, ``german/``, ``latin/``,
``russian/``, ``vietnamese/``, ``greek/``, ``hindi/``, ``arabic/``,
``kazakh/``, ``mongolian/``, and ``chinese-traditional/``.
Grammar is ``grammar.json``. Kanji and vocabulary are CSVs.
"""

from __future__ import annotations

# One cover sentence for every PDF. The disclaimer check allows this file
# to contain that sentence once.
PDF_INTRO = (
    "There is no official JLPT list. "
    "These pages use Jonathan Waller's non-cumulative lists from Tanos.co.uk (CC BY)."
)

# Attribution and licence wording (owner-approved). Used in ATTRIBUTION.txt; the same text is in
# LICENSE, README.md, data/README.md and docs/release-notes-template.md. PDF page 1 carries the
# short PDF_CREDIT below, not this long form.
SOURCE_CREDIT = (
    "Source lists: Jonathan Waller, https://www.tanos.co.uk/jlpt/ . "
    'Licensed by the author under Creative Commons "BY" ("Use my data!", '
    "http://www.tanos.co.uk/jlpt/sharing/, archived: "
    "https://web.archive.org/web/20111014034403/http://www.tanos.co.uk/jlpt/sharing/ ). "
    'The author states only "BY", without a version number; 3.0 was the current version '
    "when the page was last updated in October 2011."
)
GLOSS_NOTE = (
    "The English glosses are reproduced as published by Tanos; "
    "the source of those glosses is not stated by the author."
)
OUR_LICENCE = (
    "Our own additions (translations, errata, numbering, PDFs, layout) are licensed under "
    "Creative Commons Attribution 4.0 International (CC BY 4.0), "
    "https://creativecommons.org/licenses/by/4.0/ ."
)
# Page 1 of each PDF only (it sits under the project notice, which is PDF_INTRO).
PDF_CREDIT = (
    "Source lists: Jonathan Waller, https://www.tanos.co.uk/jlpt/ , licensed by the author "
    'under Creative Commons "BY". ' + GLOSS_NOTE + " Our additions: CC BY 4.0. Details: README."
)

import argparse
import csv
import re
import subprocess
import sys
import zipfile
from dataclasses import dataclass, field
from html import escape
from pathlib import Path

from errata_marks import FILLED, STAR, TRANSLATION, ErrataMarks

# The study material lives in data/; the tools default to it. Tests pass a fixture root instead.
REPO_ROOT = Path(__file__).resolve().parents[1]
DATA_ROOT = REPO_ROOT / "data"

LEVELS = ("N5", "N4", "N3", "N2", "N1")
LANG_FOLDERS = (
    "english",
    "chinese",
    "korean",
    "german",
    "latin",
    "russian",
    "vietnamese",
    "greek",
    "hindi",
    "arabic",
    "kazakh",
    "mongolian",
    "chinese-traditional",
)
RTL_LANGS = frozenset({"arabic"})
LANGUAGES = ("japanese",) + LANG_FOLDERS

LANG_LABEL = {
    "japanese": "Japanese",
    "english": "English",
    "chinese": "Chinese",
    "korean": "Korean",
    "german": "German",
    "latin": "Latin",
    "russian": "Russian",
    "vietnamese": "Vietnamese",
    "greek": "Greek",
    "hindi": "Hindi",
    "arabic": "Arabic",
    "kazakh": "Kazakh",
    "mongolian": "Mongolian",
    "chinese-traditional": "Traditional Chinese (Taiwan)",
}

# Language name written in that language, for a language picker (see data/manifest.json).
LANG_NATIVE = {
    "japanese": "日本語",
    "english": "English",
    "chinese": "中文（简体）",
    "korean": "한국어",
    "german": "Deutsch",
    "latin": "Latina",
    "russian": "Русский",
    "vietnamese": "Tiếng Việt",
    "greek": "Ελληνικά",
    "hindi": "हिन्दी",
    "arabic": "العربية",
    "kazakh": "Қазақша",
    "mongolian": "Монгол",
    "chinese-traditional": "繁體中文（台灣）",
}

LANG_HTML = {
    "japanese": "ja",
    "english": "en",
    "chinese": "zh-Hans",
    "korean": "ko",
    "german": "de",
    "latin": "la",
    "russian": "ru",
    "vietnamese": "vi",
    "greek": "el",
    "hindi": "hi",
    "arabic": "ar",
    "kazakh": "kk",
    "mongolian": "mn",
    "chinese-traditional": "zh-Hant-TW",
}

FONT_STACK = {
    "japanese": '"Noto Sans CJK JP", "Noto Sans", sans-serif',
    "english": '"Noto Sans", "Noto Sans CJK JP", sans-serif',
    "chinese": '"Noto Sans CJK SC", "Noto Sans CJK JP", "Noto Sans", sans-serif',
    "korean": '"Noto Sans CJK KR", "Noto Sans CJK JP", "Noto Sans", sans-serif',
    "german": '"Noto Sans", "Noto Sans CJK JP", sans-serif',
    "latin": '"Noto Sans", "Noto Sans CJK JP", sans-serif',
    "russian": '"Noto Sans", "Noto Sans CJK JP", sans-serif',
    "vietnamese": '"Noto Sans", "Noto Sans CJK JP", sans-serif',
    "greek": '"Noto Sans", "Noto Sans CJK JP", sans-serif',
    "hindi": '"Noto Sans Devanagari", "Noto Sans", "Noto Sans CJK JP", sans-serif',
    "arabic": '"Noto Sans Arabic", "Noto Sans", "Noto Sans CJK JP", sans-serif',
    "kazakh": '"Noto Sans", "Noto Sans CJK JP", sans-serif',
    "mongolian": '"Noto Sans", "Noto Sans CJK JP", sans-serif',
    # Same fonts-noto-cjk package as SC (SIL Open Font License). The font is not bundled.
    "chinese-traditional": '"Noto Sans CJK TC", "Noto Sans CJK JP", "Noto Sans", sans-serif',
}

# The number column (digits and the marks `*` `†` `‡`) is set in this font stack for every
# language, not in the script font, so the marks look the same everywhere. Noto Sans comes
# with fonts-noto-core (which CI installs); DejaVu Sans is a fallback with the same marks.
NUMBER_FONT = '"Noto Sans", "DejaVu Sans", sans-serif'

# Where the errata files are, for the reader of a PDF. (data/ is not on main yet.)
ERRATA_URL = "https://github.com/squirelworks/JLPT-study/tree/main/data/errata"

# Legend on the last page of the kanji and vocabulary PDFs, in each language.
LEGEND = {
    "japanese": {
        "title": "番号欄の記号",
        "star": "Tanos の元リストの誤り。リポジトリの errata フォルダーを参照してください。",
        "filled": "Tanos ではセルが空または使用不能。このプロジェクトが補った文なので、確認してください。",
        "translation": "Tanos の英語の訳が誤り。この訳は正しい日本語の意味に従っています。",
        "details": "詳細:",
    },
    "english": {
        "title": "Marks in the number column",
        "star": "Error in the Tanos source list; see the errata folder in the repository.",
        "filled": "Cell empty or unusable in Tanos; text supplied by this project, please check.",
        "translation": "The Tanos English gloss is wrong; this translation follows the correct Japanese meaning.",
        "details": "Details:",
    },
    "chinese": {
        "title": "编号栏中的符号",
        "star": "Tanos 原始词表中的错误；详见仓库中的 errata 文件夹。",
        "filled": "Tanos 中该单元格为空或无法使用；文字由本项目补充，请核对。",
        "translation": "Tanos 的英文释义有误；本译文依据正确的日语词义。",
        "details": "详情：",
    },
    "korean": {
        "title": "번호 열의 표시",
        "star": "Tanos 원본 목록의 오류입니다. 저장소의 errata 폴더를 참고하세요.",
        "filled": "Tanos에서 칸이 비어 있거나 쓸 수 없습니다. 이 프로젝트가 채운 내용이니 확인하세요.",
        "translation": "Tanos의 영어 뜻풀이가 틀렸습니다. 이 번역은 올바른 일본어 의미를 따랐습니다.",
        "details": "자세한 내용:",
    },
    "german": {
        "title": "Zeichen in der Nummernspalte",
        "star": "Fehler in der Tanos-Quellliste; siehe den Ordner „errata“ im Repository.",
        "filled": "Zelle in Tanos leer oder unbrauchbar; Text von diesem Projekt ergänzt, bitte prüfen.",
        "translation": "Die englische Glosse von Tanos ist falsch; diese Übersetzung folgt der richtigen japanischen Bedeutung.",
        "details": "Einzelheiten:",
    },
    "latin": {
        "title": "Notae in columna numerorum",
        "star": "Error in indice fontis Tanos; vide fasciculum «errata» in repositorio.",
        "filled": "Cella in Tanos vacua vel inutilis; textus ab hoc incepto suppletus, quaeso inspice.",
        "translation": "Glossa Anglica Tanos falsa est; haec translatio veram significationem Iaponicam sequitur.",
        "details": "Singula:",
    },
    "russian": {
        "title": "Пометки в столбце номеров",
        "star": "Ошибка в исходном списке Tanos; см. папку errata в репозитории.",
        "filled": "Ячейка в Tanos пуста или непригодна; текст добавлен проектом, пожалуйста, проверьте.",
        "translation": "Английское толкование в Tanos неверно; этот перевод следует правильному японскому значению.",
        "details": "Подробности:",
    },
    "vietnamese": {
        "title": "Ký hiệu trong cột số thứ tự",
        "star": "Lỗi trong danh sách gốc của Tanos; xem thư mục errata trong kho mã.",
        "filled": "Ô trống hoặc không dùng được trong Tanos; nội dung do dự án này bổ sung, vui lòng kiểm tra.",
        "translation": "Nghĩa tiếng Anh của Tanos bị sai; bản dịch này theo đúng nghĩa tiếng Nhật.",
        "details": "Chi tiết:",
    },
    "greek": {
        "title": "Σήματα στη στήλη αριθμών",
        "star": "Σφάλμα στην πηγαία λίστα του Tanos· δείτε τον φάκελο errata στο αποθετήριο.",
        "filled": "Κελί κενό ή άχρηστο στο Tanos· το κείμενο προστέθηκε από αυτό το έργο, παρακαλούμε ελέγξτε το.",
        "translation": "Η αγγλική απόδοση του Tanos είναι λανθασμένη· αυτή η μετάφραση ακολουθεί τη σωστή ιαπωνική σημασία.",
        "details": "Λεπτομέρειες:",
    },
    "hindi": {
        "title": "क्रम-संख्या स्तंभ में चिह्न",
        "star": "Tanos की मूल सूची में त्रुटि; रिपॉज़िटरी का errata फ़ोल्डर देखें।",
        "filled": "Tanos में यह खाना खाली या अनुपयोगी है; पाठ इस प्रोजेक्ट ने जोड़ा है, कृपया जाँच लें।",
        "translation": "Tanos का अंग्रेज़ी अर्थ गलत है; यह अनुवाद सही जापानी अर्थ के अनुसार है।",
        "details": "विवरण:",
    },
    "arabic": {
        "title": "الرموز في عمود الأرقام",
        "star": "خطأ في قائمة Tanos الأصلية؛ انظر مجلد errata في المستودع.",
        "filled": "الخلية فارغة أو غير صالحة في Tanos؛ النص من إضافة هذا المشروع، يرجى التحقق منه.",
        "translation": "المعنى الإنجليزي في Tanos خاطئ؛ هذه الترجمة تتبع المعنى الياباني الصحيح.",
        "details": "التفاصيل:",
    },
    "kazakh": {
        "title": "Нөмір бағанындағы белгілер",
        "star": "Tanos бастапқы тізіміндегі қате; репозиторийдегі errata қалтасын қараңыз.",
        "filled": "Tanos-та ұяшық бос немесе жарамсыз; мәтінді осы жоба толтырды, тексеріп алыңыз.",
        "translation": "Tanos-тағы ағылшынша мағына қате; бұл аударма жапон тіліндегі дұрыс мағынаға сәйкес.",
        "details": "Толығырақ:",
    },
    "mongolian": {
        "title": "Дугаарын баган дахь тэмдэг",
        "star": "Tanos эх жагсаалтын алдаа; репозиторийн errata хавтсыг үзнэ үү.",
        "filled": "Tanos-д нүд хоосон эсвэл ашиглах боломжгүй; текстийг энэ төсөл нөхсөн тул шалгана уу.",
        "translation": "Tanos-ын англи тайлбар буруу; энэ орчуулга япон хэлний зөв утгыг баримталсан.",
        "details": "Дэлгэрэнгүй:",
    },
    "chinese-traditional": {
        "title": "編號欄中的符號",
        "star": "Tanos 原始詞表中的錯誤；詳見儲存庫中的 errata 資料夾。",
        "filled": "Tanos 中該儲存格為空或無法使用；文字由本專案補充，請核對。",
        "translation": "Tanos 的英文釋義有誤；本譯文依據正確的日語詞義。",
        "details": "詳情：",
    },
}

# Japanese slug is the filename section, so one language's PDFs sort and bundle cleanly.
SECTION_SLUG = {
    "grammar": "ぶんぽう",
    "kanji": "かんじ",
    "vocabulary": "ごい",
}

SECTION_TITLE = {
    "grammar": {
        "japanese": "文法",
        "english": "Grammar",
        "chinese": "语法",
        "korean": "문법",
        "german": "Grammatik",
        "latin": "Grammatica",
        "russian": "Грамматика",
        "vietnamese": "Ngữ pháp",
        "greek": "Γραμματική",
        "hindi": "व्याकरण",
        "arabic": "قواعد",
        "kazakh": "Грамматика",
        "mongolian": "Дүрэм",
        "chinese-traditional": "文法",
    },
    "kanji": {
        "japanese": "漢字",
        "english": "Kanji",
        "chinese": "汉字",
        "korean": "한자",
        "german": "Kanji",
        "latin": "Kanji",
        "russian": "Кандзи",
        "vietnamese": "Hán tự",
        "greek": "Κάντζι",
        "hindi": "कांजी",
        "arabic": "كانجي",
        "kazakh": "Кандзи",
        "mongolian": "Ханз",
        "chinese-traditional": "漢字",
    },
    "vocabulary": {
        "japanese": "語彙",
        "english": "Vocabulary",
        "chinese": "词汇",
        "korean": "어휘",
        "german": "Wortschatz",
        "latin": "Vocabula",
        "russian": "Лексика",
        "vietnamese": "Từ vựng",
        "greek": "Λεξιλόγιο",
        "hindi": "शब्दावली",
        "arabic": "مفردات",
        "kazakh": "Лексика",
        "mongolian": "Үгийн сан",
        "chinese-traditional": "詞彙",
    },
}

TOC_HEADING = {
    "japanese": "目次",
    "english": "Contents",
    "chinese": "目录",
    "korean": "차례",
    "german": "Inhalt",
    "latin": "Index",
    "russian": "Содержание",
    "vietnamese": "Mục lục",
    "greek": "Περιεχόμενα",
    "hindi": "अनुक्रम",
    "arabic": "المحتويات",
    "kazakh": "Мазмұны",
    "mongolian": "Гарчиг",
    "chinese-traditional": "目錄",
}

# Heading of the number column in kanji and vocabulary tables (same as the grammar contents).
NUMBER_HEADER = "#"

KANJI_HEADERS = {
    "japanese": ("漢字", "音読み", "訓読み", "説明"),
    "english": ("Kanji", "On-yomi", "Kun-yomi", "Explainer"),
    "chinese": ("汉字", "音读", "训读", "释义"),
    "korean": ("한자", "음독", "훈독", "설명"),
    "german": ("Kanji", "On-Lesung", "Kun-Lesung", "Erklärung"),
    "latin": ("Kanji", "Lectio Sinica", "Lectio Iaponica", "Explicatio"),
    "russian": ("Кандзи", "Он", "Кун", "Значение"),
    "vietnamese": ("Hán tự", "Âm Hán", "Âm Nhật", "Nghĩa"),
    "greek": ("Κάντζι", "Ον", "Κουν", "Σημασία"),
    "hindi": ("कांजी", "ऑन", "कुन", "अर्थ"),
    "arabic": ("كانجي", "أون", "كون", "المعنى"),
    "kazakh": ("Кандзи", "Он", "Кун", "Мағына"),
    "mongolian": ("Ханз", "Он", "Кун", "Утга"),
    "chinese-traditional": ("漢字", "音讀", "訓讀", "釋義"),
}

VOCAB_HEADERS = {
    "japanese": ("語", "読み", "説明"),
    "english": ("Vocabulary", "Reading", "Explainer"),
    "chinese": ("词汇", "读音", "释义"),
    "korean": ("어휘", "읽기", "설명"),
    "german": ("Wort", "Lesung", "Erklärung"),
    "latin": ("Vocabulum", "Lectio", "Explicatio"),
    "russian": ("Слово", "Чтение", "Значение"),
    "vietnamese": ("Từ", "Cách đọc", "Nghĩa"),
    "greek": ("Λέξη", "Ανάγνωση", "Σημασία"),
    "hindi": ("शब्द", "पढ़ना", "अर्थ"),
    "arabic": ("الكلمة", "القراءة", "المعنى"),
    "kazakh": ("Сөз", "Оқу", "Мағына"),
    "mongolian": ("Үг", "Уншлага", "Утга"),
    "chinese-traditional": ("詞彙", "讀音", "釋義"),
}

CSV_SPECS = {
    "vocabulary": {
        "filename": "vocabulary.csv",
        "columns": ["no", "vocab", "reading", "explainer"],
        "keys": ["no", "vocab", "reading"],
    },
    "kanji": {
        "filename": "kanji.csv",
        "columns": ["no", "kanji", "on-yomi", "kun-yomi", "explainer"],
        "keys": ["no", "kanji", "on-yomi", "kun-yomi"],
    },
}

HEADING_RE = {
    "japanese": re.compile(r"\*\*意味[:：]"),
    "english": re.compile(r"\*\*Meaning:"),
    "chinese": re.compile(r"\*\*意思[:：]"),
    "korean": re.compile(r"\*\*의미[:：]"),
    "german": re.compile(r"\*\*Bedeutung:"),
    "latin": re.compile(r"\*\*Significatio:"),
    "russian": re.compile(r"\*\*Значение:"),
    "vietnamese": re.compile(r"\*\*Nghĩa:"),
    "greek": re.compile(r"\*\*Σημασία:"),
    "hindi": re.compile(r"\*\*अर्थ:"),
    "arabic": re.compile(r"\*\*المعنى:"),
    "kazakh": re.compile(r"\*\*Мағына:"),
    "mongolian": re.compile(r"\*\*Утга:"),
    "chinese-traditional": re.compile(r"\*\*意思[:：]"),
}

# Not a Tanos row. です is already item 01. Kept only in the English folder.
ALLOWED_EXTRA = {Path("N5/grammar/english/01-desu-da.md")}

LANG_INDEX_LINKS = (
    "english/index.md",
    "chinese/index.md",
    "korean/index.md",
    "german/index.md",
    "latin/index.md",
    "russian/index.md",
    "vietnamese/index.md",
    "greek/index.md",
    "hindi/index.md",
    "arabic/index.md",
    "kazakh/index.md",
    "mongolian/index.md",
    "chinese-traditional/index.md",
)

ROW_RE = re.compile(
    r"^\|\s*([^|]+?)\s*\|\s*([^|]+?)\s*\|\s*\[[^\]]*\]\(([^)]+)\)\s*\|\s*$"
)
LINK_RE = re.compile(r"\]\(([^)]+)\)")

REQUIRED_FONT = "Noto Sans CJK JP"


@dataclass
class BuildResult:
    pdfs: list[Path] = field(default_factory=list)
    zips: list[Path] = field(default_factory=list)
    warnings: list[str] = field(default_factory=list)
    errors: list[str] = field(default_factory=list)


def lang_dir(root: Path, level: str, lang: str, section: str) -> Path:
    base = root / level / section
    if lang == "japanese":
        return base
    return base / lang


def read_csv(path: Path) -> tuple[list[str], list[dict[str, str]]]:
    with path.open(newline="", encoding="utf-8-sig") as handle:
        reader = csv.DictReader(handle)
        if not reader.fieldnames:
            raise ValueError(f"{path}: missing header")
        fields = [name.strip() for name in reader.fieldnames]
        rows: list[dict[str, str]] = []
        for raw in reader:
            row = {key.strip(): (value or "").strip() for key, value in raw.items() if key}
            if all(not value for value in row.values()):
                continue
            rows.append(row)
    return fields, rows


def validate_tree(root: Path, strict: bool) -> tuple[list[str], list[str]]:
    """Compare language CSVs with the master at the section root.

    Non-strict mode (the repository during parallel work) fails on a bad copy
    and only warns when a language file is absent. Strict mode, used for the
    fixtures, requires every language copy.
    """
    errors: list[str] = []
    warnings: list[str] = []
    for level in LEVELS:
        for section, spec in CSV_SPECS.items():
            master_path = lang_dir(root, level, "japanese", section) / spec["filename"]
            copies = {
                lang: lang_dir(root, level, lang, section) / spec["filename"]
                for lang in LANG_FOLDERS
            }
            present = {lang: path for lang, path in copies.items() if path.is_file()}
            if not master_path.is_file():
                if present:
                    errors.append(
                        f"{level}/{section}: language CSV present without master {master_path}"
                    )
                continue
            try:
                master_fields, master_rows = read_csv(master_path)
            except ValueError as exc:
                errors.append(str(exc))
                continue
            if master_fields != spec["columns"]:
                errors.append(
                    f"{master_path}: columns {master_fields} != {spec['columns']}"
                )
                continue
            for index, master_row in enumerate(master_rows, start=1):
                if master_row.get("no", "") != str(index):
                    errors.append(
                        f"{master_path}:{index + 1}: no {master_row.get('no', '')!r}, expected {index}"
                    )
                    break
            missing = [lang for lang, path in copies.items() if not path.is_file()]
            if missing:
                message = f"{level}/{section}: no CSV for {', '.join(missing)}"
                if strict or present:
                    # A partial set is already wrong. Strict also rejects a master with no copies.
                    if strict or present:
                        errors.append(message)
                else:
                    warnings.append(message)
            for lang, path in present.items():
                try:
                    fields, rows = read_csv(path)
                except ValueError as exc:
                    errors.append(str(exc))
                    continue
                if fields != spec["columns"]:
                    errors.append(f"{path}: columns {fields} != {spec['columns']}")
                    continue
                if len(rows) != len(master_rows):
                    errors.append(
                        f"{path}: {len(rows)} rows, master has {len(master_rows)}"
                    )
                    continue
                for index, (master_row, copy_row) in enumerate(zip(master_rows, rows), start=2):
                    for key in spec["keys"]:
                        if master_row.get(key, "") != copy_row.get(key, ""):
                            errors.append(
                                f"{path}:{index}: {key} {copy_row.get(key, '')!r} "
                                f"!= master {master_row.get(key, '')!r}"
                            )
    return errors, warnings


def parse_index(text: str) -> list[tuple[str, str, str]]:
    rows: list[tuple[str, str, str]] = []
    for line in text.splitlines():
        match = ROW_RE.match(line.strip())
        if not match:
            continue
        number, pattern, href = match.groups()
        if not re.fullmatch(r"\d+", number.strip()):
            continue
        rows.append((number.strip(), pattern.strip(), href.strip()))
    return rows


def grammar_structural(entry: dict) -> dict:
    return {
        "id": entry.get("id"),
        "pattern": entry.get("pattern"),
        "reading": entry.get("reading"),
        "formation": entry.get("formation"),
        "examples": [
            {"ja": ex.get("ja"), "reading": ex.get("reading")} for ex in entry.get("examples") or []
        ],
        "related": entry.get("related"),
    }


def check_grammar_json(root: Path) -> list[str]:
    """Language grammar files match the master in ids, order, count and non-text fields."""
    import json

    errors: list[str] = []
    schema_candidates = [
        root / "schema" / "grammar.schema.json",
        DATA_ROOT / "schema" / "grammar.schema.json",
    ]
    schema_path = next((path for path in schema_candidates if path.is_file()), None)
    validator = None
    if schema_path is not None:
        import jsonschema

        schema = json.loads(schema_path.read_text(encoding="utf-8"))
        validator = jsonschema.Draft202012Validator(schema)
    levels = [level for level in LEVELS if (root / level / "grammar").is_dir()]
    if not levels:
        return ["no grammar directories found"]
    for level in levels:
        master_path = root / level / "grammar" / "grammar.json"
        if not master_path.is_file():
            errors.append(f"missing {master_path}")
            continue
        master = json.loads(master_path.read_text(encoding="utf-8"))
        if validator:
            for err in validator.iter_errors(master):
                errors.append(f"{master_path}: {err.message}")
        started = [
            lang
            for lang in LANG_FOLDERS
            if any((root / level / "grammar" / lang / "grammar.json").is_file() for level in levels)
        ]
        for lang in started:
            path = root / level / "grammar" / lang / "grammar.json"
            if not path.is_file():
                errors.append(f"missing {path}")
                continue
            data = json.loads(path.read_text(encoding="utf-8"))
            if validator:
                for err in validator.iter_errors(data):
                    errors.append(f"{path}: {err.message}")
            if len(data) != len(master):
                errors.append(f"{path}: {len(data)} entries, master has {len(master)}")
                continue
            for index, (left, right) in enumerate(zip(master, data), start=1):
                if grammar_structural(left) != grammar_structural(right):
                    errors.append(f"{path}: entry {index} ({left.get('id')}) differs from the master")
                    break
    return errors


def require_cjk_font() -> None:
    try:
        result = subprocess.run(
            ["fc-list", ":family"],
            check=False,
            capture_output=True,
            text=True,
        )
    except FileNotFoundError as exc:
        raise SystemExit(
            "fontconfig (fc-list) is not installed. Install fonts-noto-cjk."
        ) from exc
    families = result.stdout
    required = (REQUIRED_FONT, "Noto Sans CJK TC")
    missing = [name for name in required if name not in families]
    if missing:
        raise SystemExit(
            "Noto Sans CJK is required so Japanese, Chinese, and Korean render. "
            "Install it with: sudo apt-get install fonts-noto-cjk fonts-noto-core\n"
            "The PDF uses Noto Sans CJK JP/SC/TC/KR, Noto Sans for Latin, Vietnamese, "
            "Cyrillic and Greek, Noto Sans Devanagari for Hindi, and Noto Sans Arabic "
            "for Arabic. Traditional Chinese uses Noto Sans CJK TC. Those faces ship in "
            "fonts-noto-cjk and fonts-noto-core (SIL Open Font License); none is bundled. "
            f"Missing: {', '.join(missing)}."
        )


def pdf_filename(level: str, section: str, lang: str) -> str:
    return f"{level}-{SECTION_SLUG[section]}-{LANG_LABEL[lang]}.pdf"


def ltr(text: str) -> str:
    """Keep Japanese patterns, readings and example sentences left to right, and set them
    in the Japanese font (lang="ja"), so that the Chinese and Korean PDFs do not draw
    Japanese kanji with Chinese or Korean glyph forms."""
    return f'<bdi dir="ltr" lang="ja">{escape(text)}</bdi>'


def html_document(title: str, body: str, lang: str) -> str:
    stack = FONT_STACK[lang]
    direction = "rtl" if lang in RTL_LANGS else "ltr"
    return f"""<!DOCTYPE html>
<html lang="{LANG_HTML[lang]}" dir="{direction}">
<head>
<meta charset="utf-8">
<title>{escape(title)}</title>
<style>
@page {{
  size: A4; margin: 16mm 14mm 18mm;
  @top-center {{ content: string(doctitle); font-size: 8.5pt; color: #666; font-family: {stack}; }}
  @bottom-center {{ content: counter(page) " / " counter(pages); direction: ltr; font-size: 8.5pt; color: #666; font-family: {NUMBER_FONT}; }}
}}
@page :first {{ @top-center {{ content: none; }} }}
body {{ font-family: {stack}; font-size: 11pt; line-height: 1.45; color: #111; }}
h1 {{ font-size: 18pt; margin: 0 0 0.4em; string-set: doctitle content(); }}
h2 {{ font-size: 13pt; margin: 0.8em 0 0.3em; }}
table {{ width: 100%; border-collapse: collapse; margin: 0.4em 0 0.8em; }}
th, td {{ border: 1px solid #444; padding: 3px 6px; vertical-align: top; text-align: start; }}
th {{ background: #f0f0f0; }}
thead {{ display: table-header-group; }}
tr {{ page-break-inside: avoid; }}
.toc {{ page-break-after: always; }}
article {{ margin: 0 0 1em; border: 1px solid #888; border-radius: 4px; page-break-inside: avoid; }}
article header {{ background: #eef1f6; border-bottom: 1px solid #888; padding: 5px 8px; page-break-after: avoid; }}
.numbox {{ display: inline-block; min-width: 2.2em; text-align: center; border: 1.5px solid #222; border-radius: 3px; background: #fff; font-weight: bold; font-size: 11pt; padding: 1px 4px; margin-inline-end: 8px; }}
.pattern {{ font-size: 15pt; font-weight: bold; }}
.blk {{ display: flex; padding: 4px 8px; border-top: 1px solid #ddd; }}
.blk:first-of-type {{ border-top: none; }}
.lab {{ flex: 0 0 6.4em; font-weight: bold; color: #345; font-size: 10pt; padding-inline-end: 6px; }}
.val {{ flex: 1; }}
ul {{ margin: 0; padding-inline-start: 1.1em; }}
th.no, td.no {{ width: 3.4em; text-align: center; white-space: nowrap; color: #444; font-family: {NUMBER_FONT}; }}
.legend {{ margin-top: 1.2em; padding-top: 0.5em; border-top: 1px solid #444; font-size: 9.5pt; line-height: 1.4; page-break-inside: avoid; }}
.legend p {{ margin: 0.15em 0; }}
.legend .legendTitle {{ font-weight: bold; }}
.legend .mk {{ display: inline-block; min-width: 1.3em; text-align: center; font-weight: bold; font-family: {NUMBER_FONT}; }}
.tocTable td, .tocTable th {{ white-space: nowrap; overflow: hidden; padding: 2px 6px; font-size: 10pt; }}
.tocTable td.num, .tocTable th.num {{ width: 2.2em; text-align: center; }}
.tocTable td.pat, .tocTable th.pat {{ width: 30%; max-width: 30%; }}
.tocTable td.lbl {{ width: 55%; max-width: 0; text-overflow: ellipsis; }}
.tocTable td.pg, .tocTable th.pg {{ width: 3em; text-align: end; }}
.tocTable a {{ color: #111; text-decoration: none; }}
a.pgref::after {{ content: target-counter(attr(href), page); }}
bdi[dir="ltr"] {{ unicode-bidi: isolate; }}
bdi[lang="ja"] {{ font-family: {FONT_STACK["japanese"]}; word-break: keep-all; }}

</style>
</head>
<body>
{body}
</body>
</html>
"""


def write_pdf(html: str, path: Path) -> None:
    from weasyprint import HTML

    path.parent.mkdir(parents=True, exist_ok=True)
    HTML(string=html).write_pdf(str(path))


GRAMMAR_LABELS = {
    "japanese": ("意味", "接続", "注意", "例文", "関連"),
    "english": ("Meaning", "Formation", "Notes", "Examples", "Related"),
    "chinese": ("意思", "接续", "注意", "例句", "相关"),
    "korean": ("의미", "접속", "주의", "예문", "관련"),
    "german": ("Bedeutung", "Bildung", "Hinweise", "Beispiele", "Verwandtes"),
    "latin": ("Significatio", "Formatio", "Notae", "Exempla", "Cognata"),
    "russian": ("Значение", "Образование", "Примечания", "Примеры", "Связанное"),
    "vietnamese": ("Nghĩa", "Cấu tạo", "Lưu ý", "Ví dụ", "Liên quan"),
    "greek": ("Σημασία", "Σχηματισμός", "Σημειώσεις", "Παραδείγματα", "Σχετικά"),
    "hindi": ("अर्थ", "रचना", "टिप्पणी", "उदाहरण", "संबंधित"),
    "arabic": ("المعنى", "التكوين", "ملاحظات", "أمثلة", "مرتبط"),
    "kazakh": ("Мағына", "Құрылымы", "Ескертпе", "Мысалдар", "Байланысты"),
    "mongolian": ("Утга", "Бүтэц", "Тэмдэглэл", "Жишээ", "Холбоотой"),
    "chinese-traditional": ("意思", "接續", "注意", "例句", "相關"),
}


def load_grammar(path: Path) -> list[dict]:
    import json

    data = json.loads(path.read_text(encoding="utf-8"))
    if not isinstance(data, list):
        raise ValueError(f"{path}: grammar JSON must be an array")
    return data


def grammar_html(root: Path, level: str, lang: str) -> str | None:
    master_path = lang_dir(root, level, "japanese", "grammar") / "grammar.json"
    lang_path = lang_dir(root, level, lang, "grammar") / "grammar.json"
    if not master_path.is_file() or not lang_path.is_file():
        return None
    master = load_grammar(master_path)
    entries = load_grammar(lang_path)
    if [row.get("id") for row in master] != [row.get("id") for row in entries]:
        raise ValueError(f"{lang_path}: ids differ from the Japanese master")
    by_id = {row["id"]: row for row in master}
    title = f"{level} {SECTION_TITLE['grammar'][lang]}"
    pattern_heading = {
        "japanese": "文型",
        "english": "Pattern",
        "chinese": "句型",
        "korean": "문형",
        "german": "Muster",
        "latin": "Forma",
        "russian": "Модель",
        "vietnamese": "Mẫu",
        "greek": "Τύπος",
        "hindi": "रूप",
        "arabic": "النمط",
        "kazakh": "Үлгі",
        "mongolian": "Хэв",
        "chinese-traditional": "句型",
    }[lang]
    meaning_by_id = {row["id"]: row.get("meaning", "") for row in entries}
    page_heading = {
        "japanese": "ページ",
        "english": "Page",
        "chinese": "页码",
        "korean": "쪽",
        "german": "Seite",
        "latin": "Pagina",
        "russian": "Страница",
        "vietnamese": "Trang",
        "greek": "Σελίδα",
        "hindi": "पृष्ठ",
        "arabic": "الصفحة",
        "kazakh": "Бет",
        "mongolian": "Хуудас",
        "chinese-traditional": "頁碼",
    }[lang]
    toc_rows = "\n".join(
        f"<tr><td class=\"num\">{escape(row['id'].split('-')[1])}</td>"
        f'<td class="pat"><a href="#{escape(row["id"])}">{ltr(row["pattern"])}</a></td>'
        f'<td class="lbl">{escape(meaning_by_id.get(row["id"], ""))}</td>'
        f'<td class="pg"><a class="pgref" href="#{escape(row["id"])}"></a></td></tr>'
        for row in master
    )
    meaning_l, formation_l, notes_l, examples_l, related_l = GRAMMAR_LABELS[lang]
    articles: list[str] = []
    for entry in entries:
        notes = "".join(f"<li>{escape(note)}</li>" for note in entry.get("notes") or [])
        examples = []
        for example in entry.get("examples") or []:
            line = ltr(example.get("ja", ""))
            gloss = example.get("translation") or ""
            if gloss:
                line += " — " + escape(gloss)
            examples.append(f"<li>{line}</li>")
        related = []
        for rel_id in entry.get("related") or []:
            target = by_id.get(rel_id)
            label = target["pattern"] if target else rel_id
            related.append(ltr(label) if target else escape(rel_id))
        def block(label: str, inner: str) -> str:
            return f'<div class="blk"><div class="lab">{escape(label)}</div><div class="val">{inner}</div></div>'

        number = entry["id"].split("-")[-1]
        parts = [
            f'<article id="{escape(entry["id"])}">'
            f'<header><span class="numbox">{escape(number)}</span>'
            f'<span class="pattern">{ltr(entry["pattern"])}</span></header>',
            block(meaning_l, escape(entry.get("meaning", ""))),
            block(formation_l, ltr(entry.get("formation", ""))),
        ]
        if notes:
            parts.append(block(notes_l, f"<ul>{notes}</ul>"))
        if examples:
            parts.append(block(examples_l, f"<ul>{''.join(examples)}</ul>"))
        if related:
            parts.append(block(related_l, ", ".join(related)))
        parts.append("</article>")
        articles.append("".join(parts))
    body = (
        f'<p class="intro" dir="ltr" lang="en">{escape(PDF_INTRO)}</p>'
        f'<p class="intro" dir="ltr" lang="en">{escape(PDF_CREDIT)}</p>'
        f'<section class="toc"><h1>{escape(title)}</h1>'
        f"<h2>{escape(TOC_HEADING[lang])}</h2>"
        f'<table class="tocTable"><thead><tr><th class="num">#</th><th class="pat">{escape(pattern_heading)}</th>'
        f'<th class="lbl">{escape(GRAMMAR_LABELS[lang][0])}</th><th class="pg">{escape(page_heading)}</th></tr></thead>'
        f"<tbody>{toc_rows}</tbody></table></section>"
        + "\n".join(articles)
    )
    return html_document(title, body, lang)


def legend_html(lang: str, marks: str) -> str:
    """The legend for the marks in the number column, for the end of the last page."""
    labels = LEGEND[lang]
    texts = {STAR: labels["star"], FILLED: labels["filled"], TRANSLATION: labels["translation"]}
    lines = "".join(
        f'<p><bdi dir="ltr" class="mk">{escape(mark)}</bdi> {escape(texts[mark])}</p>' for mark in marks
    )
    return (
        '<div class="legend">'
        f'<p class="legendTitle">{escape(labels["title"])}</p>'
        f"{lines}"
        f'<p>{escape(labels["details"])} <bdi dir="ltr"><a href="{ERRATA_URL}">{escape(ERRATA_URL)}</a></bdi></p>'
        "</div>"
    )


def table_html(
    title: str,
    headers: tuple[str, ...],
    records: list[list[str]],
    lang: str,
    marks: dict[str, str] | None = None,
    legend: str = "",
) -> str:
    """A kanji or vocabulary table. `marks` maps an entry number to its mark string (see
    errata_marks); `legend` is the set of marks explained under the table."""
    marks = marks or {}
    # The first column is the Tanos list number (`no`), a narrow column of its own.
    head = "".join(
        f'<th class="no">{escape(header)}</th>' if index == 0 else f"<th>{escape(header)}</th>"
        for index, header in enumerate(headers)
    )
    # Column widths keep the readings from breaking inside a word; the explainer takes the rest.
    widths = {5: ("3.4em", "3.4em", "20%", "26%", ""), 4: ("3.4em", "20%", "24%", "")}.get(len(headers), ())
    columns = "".join(f'<col style="width: {width}">' if width else "<col>" for width in widths)
    # Number, headword and reading columns stay left to right; the explainer follows the page.
    ltr_cells = len(headers) - 1
    body_rows = []
    for record in records:
        cells = "".join(
            (
                f'<td class="no"><bdi dir="ltr">{escape(cell)}{escape(marks.get(cell, ""))}</bdi></td>'
                if index == 0
                else f"<td>{ltr(cell) if index < ltr_cells else escape(cell)}</td>"
            )
            for index, cell in enumerate(record)
        )
        body_rows.append(f"<tr>{cells}</tr>")
    body = (
        f'<p class="intro" dir="ltr" lang="en">{escape(PDF_INTRO)}</p>'
        f'<p class="intro" dir="ltr" lang="en">{escape(PDF_CREDIT)}</p>'
        f"<h1>{escape(title)}</h1>"
        f"<table><colgroup>{columns}</colgroup><thead><tr>{head}</tr></thead><tbody>"
        + "".join(body_rows)
        + "</tbody></table>"
        + (legend_html(lang, legend) if legend else "")
    )
    return html_document(title, body, lang)


def csv_html(
    root: Path, level: str, lang: str, section: str, errata: ErrataMarks | None = None
) -> str | None:
    spec = CSV_SPECS[section]
    path = lang_dir(root, level, lang, section) / spec["filename"]
    if not path.is_file():
        return None
    _fields, rows = read_csv(path)
    title = f"{level} {SECTION_TITLE[section][lang]}"
    if section == "kanji":
        headers = (NUMBER_HEADER, *KANJI_HEADERS[lang])
        records = [
            [row["no"], row["kanji"], row["on-yomi"], row["kun-yomi"], row["explainer"]]
            for row in rows
        ]
    else:
        headers = (NUMBER_HEADER, *VOCAB_HEADERS[lang])
        records = [[row["no"], row["vocab"], row["reading"], row["explainer"]] for row in rows]
    errata = errata or ErrataMarks(root)
    return table_html(
        title,
        headers,
        records,
        lang,
        marks=errata.marks(level, section, lang),
        legend=errata.legend_marks(lang),
    )


def attribution_text(lang: str, release: bool = False) -> str:
    """Text of ATTRIBUTION.txt in a language zip. `release` is for tools/make_release.py: no
    cover sentence (the PDFs carry it on page 1) and no "local build" remark."""
    label = LANG_LABEL[lang]
    intro = "" if release else f"{PDF_INTRO}\n\n"
    closing = "" if release else "This zip is a local build output. Continuous integration does not publish a release.\n"
    return (
        f"{intro}"
        f"JLPT-study {label} bundle\n"
        "Levels N5 to N1. Sections: ぶんぽう (grammar), かんじ (kanji), ごい (vocabulary).\n"
        f"{SOURCE_CREDIT}\n"
        f"{GLOSS_NOTE}\n"
        f"{OUR_LICENCE}\n"
        "Credit Jonathan Waller for the source lists and this project for our additions.\n"
        f"{closing}"
    )


def build_tree(
    root: Path, output: Path, bundle: bool, strict: bool, languages: tuple[str, ...] | None = None
) -> BuildResult:
    """Build the PDFs (and zips) of `languages` (default: all) for every level under `root`."""
    require_cjk_font()
    result = BuildResult()
    written: dict[str, list[tuple[str, str, Path]]] = {lang: [] for lang in (languages or LANGUAGES)}
    errata = ErrataMarks(root)
    levels = [level for level in LEVELS if (root / level).is_dir()]
    if not levels:
        result.errors.append(f"no level directories under {root}")
        return result
    for level in levels:
        for lang in languages or LANGUAGES:
            for section in ("grammar", "kanji", "vocabulary"):
                label = f"{level}/{section}/{lang}"
                try:
                    if section == "grammar":
                        html = grammar_html(root, level, lang)
                    else:
                        html = csv_html(root, level, lang, section, errata)
                except (FileNotFoundError, ValueError, KeyError) as exc:
                    result.errors.append(f"{label}: {exc}")
                    continue
                if html is None:
                    message = f"{label}: source missing, skipped"
                    if strict:
                        result.errors.append(message)
                    else:
                        result.warnings.append(message)
                    continue
                destination = output / lang / pdf_filename(level, section, lang)
                try:
                    write_pdf(html, destination)
                except Exception as exc:  # weasyprint raises several backend errors
                    result.errors.append(f"{label}: {exc}")
                    continue
                result.pdfs.append(destination)
                written[lang].append((level, section, destination))
    if bundle:
        order = {level: index for index, level in enumerate(LEVELS)}
        section_order = {"grammar": 0, "kanji": 1, "vocabulary": 2}
        for lang, items in written.items():
            if not items:
                continue
            items.sort(key=lambda item: (order[item[0]], section_order[item[1]]))
            zip_path = output / f"{lang}.zip"
            with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED) as archive:
                for _level, _section, pdf in items:
                    archive.write(pdf, pdf.name)
                archive.writestr("ATTRIBUTION.txt", attribution_text(lang))
            result.zips.append(zip_path)
    return result


def _print_result(result: BuildResult) -> int:
    for warning in result.warnings:
        print(f"warning: {warning}", file=sys.stderr)
    for error in result.errors:
        print(f"error: {error}", file=sys.stderr)
    for pdf in result.pdfs:
        print(pdf)
    for zip_path in result.zips:
        print(zip_path)
    return 1 if result.errors else 0


def main_generate(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Generate per-language JLPT PDFs and zip bundles.")
    parser.add_argument("--root", type=Path, default=DATA_ROOT, help="data root (default data/) or a fixture root")
    parser.add_argument("--output", type=Path, default=Path("dist"), help="gitignored build directory")
    parser.add_argument("--no-bundle", action="store_true", help="do not write one zip per language")
    parser.add_argument(
        "--strict",
        action="store_true",
        help="fail when a level is present but a language or section source is missing",
    )
    args = parser.parse_args(argv)
    result = build_tree(args.root, args.output, bundle=not args.no_bundle, strict=args.strict)
    return _print_result(result)


def main_validate(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Check language kanji and vocabulary CSVs against the master files."
    )
    parser.add_argument("--root", type=Path, default=DATA_ROOT, help="data root (default data/)")
    parser.add_argument(
        "--strict",
        action="store_true",
        help="require english/chinese/korean/german/latin copies for every master that exists",
    )
    args = parser.parse_args(argv)
    errors, warnings = validate_tree(args.root, strict=args.strict)
    for warning in warnings:
        print(f"warning: {warning}", file=sys.stderr)
    for error in errors:
        print(f"error: {error}", file=sys.stderr)
    if not errors and not warnings:
        print(f"{args.root}: CSV language copies match their masters")
    elif not errors:
        print(f"{args.root}: no CSV mismatches")
    return 1 if errors else 0


def main_grammar(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Check grammar JSON against the schema and the Japanese master."
    )
    parser.add_argument("--root", type=Path, default=DATA_ROOT, help="data root (default data/)")
    args = parser.parse_args(argv)
    errors = check_grammar_json(args.root)
    for error in errors:
        print(f"error: {error}", file=sys.stderr)
    if errors:
        return 1
    print(f"{args.root}: grammar language folders match")
    return 0
