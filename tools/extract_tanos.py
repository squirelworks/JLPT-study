#!/usr/bin/env python3
"""Extract the Tanos.co.uk JLPT kanji/vocab PDF tables into master CSV rows.

Reads the PDFs with poppler `pdftotext -bbox` (word coordinates) because the
tables use vertically centred, wrapped cells that plain -layout text mangles.

usage: extract_tanos.py PDF_DIR OUT_DIR
Writes OUT_DIR/{kanji,vocab}.N#.tsv with Tanos fields (including the English
gloss, which is kept out of the master CSVs and used only as a reference).
"""
import re, sys, subprocess, collections, html, os

WORD = re.compile(r'<word xMin="([\d.]+)" yMin="([\d.]+)" xMax="([\d.]+)" yMax="([\d.]+)">(.*?)</word>')

def pages(pdf):
    out = subprocess.run(['pdftotext', '-bbox', pdf, '-'], capture_output=True, text=True, check=True).stdout
    for p in out.split('<page ')[1:]:
        ws = [(float(x), float(y), float(X), float(Y), html.unescape(w)) for x, y, X, Y, w in WORD.findall(p)]
        ws = [w for w in ws if w[1] > 60 and not (re.fullmatch(r'\d+', w[4]) and w[1] > 700)]
        hdr = [w for w in ws if w[4] in ('Onyomi', 'Hiragana')]
        if hdr:  # first page: drop title/intro text and the header row
            ws = [w for w in ws if w[1] > hdr[0][1] + 5]
        yield ws

def peak(xs, lo, hi):
    c = collections.Counter(round(x) for x in xs if lo <= x < hi)
    return c.most_common(1)[0][0]

def lines_of(ws):
    """group words (already one column) into lines by y; returns [(y, text)]"""
    ws = sorted(ws, key=lambda w: (w[1], w[0]))
    lines = []
    for w in ws:
        if lines and abs(lines[-1][0] - w[1]) < 4:
            lines[-1][1].append(w)
        else:
            lines.append([w[1], [w]])
    return [(l[0], ' '.join(t[4] for t in sorted(l[1], key=lambda t: t[0]))) for l in lines]

def groups(lines, thr=22, sep=' '):
    g = []
    for y, t in lines:
        if g and y - g[-1][-1][0] <= thr:
            g[-1].append((y, t))
        else:
            g.append([(y, t)])
    return [(sum(y for y, _ in x) / len(x), sep.join(t for _, t in x)) for x in g]

def assign(anchors, grps, what, flags, page, tails=None):
    """anchors: list of y; grps: [(y,text)] -> list of text per anchor (nearest).
    A group that lands on the first anchor of a page together with another one
    and sits above it is the tail of a row that started on the previous page;
    it goes to tails[what] when `tails` is given."""
    res = [None] * len(anchors)
    for y, t in sorted(grps):
        i = min(range(len(anchors)), key=lambda i: abs(anchors[i] - y))
        if res[i] is not None:
            if i == 0 and tails is not None and what not in tails:
                tails[what] = res[i]
                res[i] = t
                continue
            flags.append(f'page {page}: two {what} groups for anchor {i}: {res[i]!r} / {t!r}')
            res[i] += ' ' + t
        else:
            res[i] = t
    return [r or '' for r in res]

def kanji(pdf, flags):
    pg = list(pages(pdf))
    allx = [w[0] for p in pg for w in p]
    k_on = peak(allx, 100, 120)
    k_kun = peak(allx, 150, 260)
    k_en = peak(allx, 300, 450)
    rows = []
    for pi, ws in enumerate(pg, 1):
        kan = [w for w in ws if w[0] < 100 and re.fullmatch(r'[\u3400-\u9fff\uf900-\ufaff]', w[4])]
        if not kan:
            continue
        kan.sort(key=lambda w: w[1])
        anchors = [w[1] for w in kan]
        cols = {}
        tails = {}
        for name, lo, hi in (('on', k_on - 5, k_kun - 5), ('kun', k_kun - 5, k_en - 5), ('en', k_en - 5, 9999)):
            cw = [w for w in ws if lo <= w[0] < hi and w[0] >= 100 - 1]
            cols[name] = assign(anchors, groups(lines_of(cw)), name, flags, pi, tails)
        for name, t in tails.items():
            if not rows:
                flags.append(f'page {pi}: tail {name} {t!r} with no previous row')
                continue
            r = list(rows[-1])
            r[{'on': 1, 'kun': 2, 'en': 3}[name]] += ' ' + t
            rows[-1] = tuple(x.strip() for x in r)
        stray = [w for w in ws if w[0] < 100 and w not in kan and not re.fullmatch(r'Kanji', w[4])]
        if stray:
            flags.append(f'page {pi}: stray words in kanji column: {[w[4] for w in stray]}')
        for i, w in enumerate(kan):
            rows.append((w[4], cols['on'][i], cols['kun'][i], cols['en'][i]))
    return rows

def vocab(pdf, flags):
    pg = list(pages(pdf))
    allx = [w[0] for p in pg for w in p]
    k_kana = peak(allx, 140, 200)
    k_en = peak(allx, 240, 340)
    rows = []
    for pi, ws in enumerate(pg, 1):
        kana = [w for w in ws if k_kana - 5 <= w[0] < k_en - 5]
        kl = groups(lines_of(kana), thr=17, sep='')
        kjg = groups(lines_of([w for w in ws if w[0] < k_kana - 5]), thr=17, sep='')
        # a long all-kana headword can sit in the kanji column with an empty
        # hiragana cell: give it an anchor of its own so the row isn't lost
        for y, t in kjg:
            if not any(abs(y - ky) < 10 for ky, _ in kl):
                kl.append((y, ''))
                flags.append(f'page {pi}: row {t!r} has text only in the kanji column (empty hiragana cell)')
        kl.sort()
        if not kl:
            continue
        anchors = [y for y, _ in kl]
        tails = {}
        kjs = assign(anchors, kjg, 'kanji', flags, pi, tails)
        en = assign(anchors, groups(lines_of([w for w in ws if w[0] >= k_en - 5])), 'english', flags, pi, tails)
        for name, t in tails.items():
            if name != 'english' or not rows:
                flags.append(f'page {pi}: unexpected tail {name} {t!r}')
                continue
            r = list(rows[-1]); r[2] = (r[2] + ' ' + t).strip(); rows[-1] = tuple(r)
        for (y, t), k, e in zip(kl, kjs, en):
            rows.append((k, t, e))
    return rows

if __name__ == '__main__':
    src, out = sys.argv[1:3]
    os.makedirs(out, exist_ok=True)
    for lv in '54321':
        for kind, fn in (('kanji', kanji), ('vocab', vocab)):
            flags = []
            name = ('KanjiList' if kind == 'kanji' else 'VocabList') + f'.N{lv}.pdf'
            rows = fn(os.path.join(src, name), flags)
            with open(os.path.join(out, f'{kind}.N{lv}.tsv'), 'w') as f:
                for r in rows:
                    f.write('\t'.join(r) + '\n')
            print(kind, f'N{lv}', len(rows), 'flags:', len(flags))
            for fl in flags[:15]:
                print('   ', fl)
