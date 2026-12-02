#!/usr/bin/env python3
"""Build the Japanese master CSVs from the extracted Tanos tables.

usage: build_masters.py SRC_DIR [--explainers DIR] [--lang english]

With --lang, writes the language copy data/N#/<section>/<lang>/<section>.csv instead
of the master: same rows and non-explainer columns, explainers from DIR.  A
section is only written when DIR has an explainer for every row.

Every CSV starts with a `no` column: the row's 1-based position in the Tanos
list for its level (restarting at 1 per level).  It is the same in every
language copy and is what the errata files call `row`.

SRC_DIR holds vocab.N#.tsv (tools/extract_tanos.py output: vocab, kana, English)
and kanji.N#.tsv (kanji, onyomi, kunyomi, English).  The Tanos English gloss is
NOT written to the repo; it is only a reference for writing the Japanese
explainers.  Explainers are read from DIR/{kanji,vocab}.N#.txt, one
"<row number><TAB><text>" per line (1-based); rows without one stay empty.
"""
import csv, os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'data')
KANA = re.compile(r'^[\u3041-\u309f\u30a0-\u30ffー・/ ]+$')
# Tanos' own PDF text for this reading is corrupt ("U..[い"); the page image shows the same garbage.
READING_FIX = {('賛成', 'Uӣ[い'): 'さんせい'}

def clean_vocab(rows):
    out = []
    for kj, kana, en in rows:
        kj = re.sub(r'\s*/\s*', '/', kj.strip())
        kana = re.sub(r'\s*/\s*', '/', kana.strip())
        kana = READING_FIX.get((kj, kana), kana)
        if not kana or kana.startswith('（'):
            # headword is all kana and sits in the first column; the second column
            # only holds an annotation such as （感） (or is empty)
            kana = kj
            vocab = kj
        else:
            vocab = kj or kana
        out.append((vocab, kana, en))
    return out

def read_expl(d, kind, lv):
    p = os.path.join(d, f'{kind}.N{lv}.txt') if d else None
    m = {}
    if p and os.path.exists(p):
        for line in open(p, encoding='utf-8'):
            line = line.rstrip('\n')
            if line:
                i, t = line.split('\t', 1)
                m[int(i)] = t
    return m

def main():
    src = sys.argv[1]
    expl = sys.argv[sys.argv.index('--explainers') + 1] if '--explainers' in sys.argv else None
    lang = sys.argv[sys.argv.index('--lang') + 1] if '--lang' in sys.argv else None
    for lv in '54321':
        for kind in ('kanji', 'vocab'):
            rows = [l.split('\t') for l in open(os.path.join(src, f'{kind}.N{lv}.tsv'), encoding='utf-8').read().split('\n') if l]
            ex = read_expl(expl, kind, lv)
            if kind == 'vocab':
                rows = clean_vocab(rows)
                header, name, sec = ['no', 'vocab', 'reading', 'explainer'], 'vocabulary', 'vocabulary'
                data = [[str(i), v, r, ex.get(i, '')] for i, (v, r, _) in enumerate(rows, 1)]
            else:
                header, name, sec = ['no', 'kanji', 'on-yomi', 'kun-yomi', 'explainer'], 'kanji', 'kanji'
                data = [[str(i), k, on, kun, ex.get(i, '')] for i, (k, on, kun, _) in enumerate(rows, 1)]
            if lang and any(not r[-1] for r in data):
                continue
            d = os.path.join(ROOT, f'N{lv}', sec, lang) if lang else os.path.join(ROOT, f'N{lv}', sec)
            os.makedirs(d, exist_ok=True)
            with open(os.path.join(d, f'{name}.csv'), 'w', encoding='utf-8', newline='') as f:
                w = csv.writer(f, lineterminator='\n')
                w.writerow(header)
                w.writerows(data)

if __name__ == '__main__':
    main()
