#!/usr/bin/env python3
"""Validate the master and language CSVs.

For every level N5..N1 and section (kanji, vocabulary):
  * the Japanese master (data/N#/<section>/<section>.csv) has the right header, a
    `no` column numbering the rows 1..N in order (the Tanos position in the
    level), no empty key columns (kanji / vocab and, for vocabulary, reading)
    and no ragged rows;
  * every language copy (data/N#/<section>/<lang>/<section>.csv) has the same header,
    the same number of rows, the same `no` on every row, and identical
    non-explainer columns, in order.
Prints explainer completion (non-empty explainers / rows) per file.
Exit status 1 on any structural problem; incomplete explainers are only
reported, unless --strict is given.

usage: validate_csv.py [--strict] [DATA_ROOT]   (default: data/)
"""
import csv, os, sys

LEVELS = ['N5', 'N4', 'N3', 'N2', 'N1']
LANGS = [
    'english', 'chinese', 'korean', 'german', 'latin',
    'russian', 'vietnamese', 'greek', 'hindi', 'arabic', 'kazakh', 'mongolian',
    'chinese-traditional',
]
SECTIONS = {
    'kanji': ['no', 'kanji', 'on-yomi', 'kun-yomi', 'explainer'],
    'vocabulary': ['no', 'vocab', 'reading', 'explainer'],
}

def load(path):
    with open(path, encoding='utf-8', newline='') as f:
        return list(csv.reader(f))

def main():
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    strict = '--strict' in sys.argv
    root = args[0] if args else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'data')
    errors, incomplete, missing = [], 0, []

    def check(rows, header, path):
        if not rows or rows[0] != header:
            errors.append(f'{path}: header is {rows[0] if rows else None}, expected {header}')
            return None
        body = rows[1:]
        for n, r in enumerate(body, 2):
            if len(r) != len(header):
                errors.append(f'{path}:{n}: {len(r)} columns, expected {len(header)}')
        for n, r in enumerate(body, 2):
            if len(r) == len(header) and r[0] != str(n - 1):
                errors.append(f'{path}:{n}: no is {r[0]!r}, expected {n - 1} (numbers run 1..N in order)')
        return body

    for lv in LEVELS:
        for sec, header in SECTIONS.items():
            mpath = os.path.join(root, lv, sec, f'{sec}.csv')
            if not os.path.exists(mpath):
                errors.append(f'{mpath}: missing master')
                continue
            master = check(load(mpath), header, mpath)
            if master is None:
                continue
            keycols = 2 if sec == 'kanji' else 3  # no + kanji / no + vocab + reading
            for n, r in enumerate(master, 2):
                if len(r) == len(header) and any(not r[c].strip() for c in range(keycols)):
                    errors.append(f'{mpath}:{n}: empty key column in {r}')
            done = sum(1 for r in master if r[-1].strip())
            incomplete += len(master) - done
            print(f'{lv} {sec:10} master            rows={len(master):5} explainers={done:5}/{len(master)}')
            for lang in LANGS:
                lpath = os.path.join(root, lv, sec, lang, f'{sec}.csv')
                if not os.path.exists(lpath):
                    missing.append(f'{lv}/{sec}/{lang}')
                    continue
                body = check(load(lpath), header, lpath)
                if body is None:
                    continue
                if len(body) != len(master):
                    errors.append(f'{lpath}: {len(body)} rows, master has {len(master)}')
                for n, (a, b) in enumerate(zip(master, body), 2):
                    if a[:-1] != b[:-1]:
                        errors.append(f'{lpath}:{n}: non-explainer columns differ from master: {a[:-1]} vs {b[:-1]}')
                done = sum(1 for r in body if r[-1].strip())
                incomplete += len(body) - done
                print(f'{lv} {sec:10} {lang:17} rows={len(body):5} explainers={done:5}/{len(body)}')
    if missing:
        print(f'language copies not created yet: {len(missing)}')
    for e in errors[:50]:
        print('ERROR', e)
    if len(errors) > 50:
        print(f'... {len(errors) - 50} more errors')
    if errors or (strict and incomplete):
        print(f'FAILED: {len(errors)} errors, {incomplete} empty explainers')
        return 1
    print(f'OK (structure valid; {incomplete} explainers still empty)')
    return 0

if __name__ == '__main__':
    sys.exit(main())
