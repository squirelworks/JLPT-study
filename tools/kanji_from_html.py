#!/usr/bin/env python3
"""Parse the Tanos kanji list pages (Wayback captures of
https://www.tanos.co.uk/jlpt/jlpt<N>/kanji/, saved as kanji<N>.html) into
kanji.N#.tsv.  The HTML is the same table as KanjiList.N#.pdf but has real
row boundaries; tools/extract_tanos.py's PDF extraction is used to check it.

usage: kanji_from_html.py HTML_DIR OUT_DIR
"""
import re, html, sys, os

def rows(path):
    t = open(path, encoding='utf-8').read()
    out = []
    for tr in re.findall(r'<tr>(.*?)</tr>', t, re.S):
        tds = re.findall(r'<td>(.*?)</td>', tr, re.S)
        if len(tds) == 4:
            out.append([' '.join(html.unescape(re.sub(r'<[^>]+>', '', x)).split()) for x in tds])
    return out

if __name__ == '__main__':
    src, out = sys.argv[1:3]
    for lv in '54321':
        with open(os.path.join(out, f'kanji.N{lv}.tsv'), 'w', encoding='utf-8') as f:
            for r in rows(os.path.join(src, f'kanji{lv}.html')):
                f.write('\t'.join(r) + '\n')
