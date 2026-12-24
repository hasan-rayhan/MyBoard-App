# SPDX-License-Identifier: GPL-3.0-only
"""Creates app/src/main/assets/next_words_bn.txt: common words after other Bengali words, for everything the user has not written yet.
Sources: phrases.txt (written for this app), https://github.com/Ay-on-Roy/Informal-bn-en-dataset (CC0),
https://github.com/OpenCR-lab/bangla-sgp (MIT). Usage: make.py <folder with both clones> <main_bn.dict words, one per line>"""
import csv, glob, json, re, sys, unicodedata
from collections import Counter, defaultdict
from pathlib import Path
here = Path(__file__).parent; nfc = lambda s: unicodedata.normalize("NFC", s)
known = {nfc(w) for w in open(sys.argv[2], encoding="utf-8").read().split("\n")}
blocked = {nfc(w) for w in (here / "blocked.txt").read_text("utf-8").split()}
sentences = set()
for f in glob.glob(sys.argv[1] + "/**/*Informal*.csv", recursive=True):
    sentences |= {nfc(r[0]) for r in list(csv.reader(open(f, encoding="utf-8-sig")))[1:] if r}
for f in glob.glob(sys.argv[1] + "/**/bangla-sgp/data/**/*.json", recursive=True):
    sentences |= {nfc(o["sentence"]) for o in json.load(open(f, encoding="utf-8"))}
phrases = [nfc(s) for s in (here / "phrases.txt").read_text("utf-8").split("\n") if s]
after = defaultdict(Counter)
seen = set()  # many sentences are variants of others, so count a pair only once with the same neighbors
def add(text, weight, phrase=False):
    for part in re.split(r"[।?!.,;:\n\"“”()—-]+", text):
        w = re.findall("[\u0980-\u09e5]+", part)
        for i, word in enumerate(w):
            if not phrase and word not in known or word in blocked: continue
            around = (*([""] * 2 + w)[i:i + 3], (w + [""])[i + 1])
            if not phrase and around in seen: continue
            seen.add(around)
            if i: after[w[i - 1]][word] += weight
            else: after["<S>"][word] += weight
            if i > 1: after[w[i - 2] + " " + w[i - 1]][word] += weight
            if i == 1: after["<S> " + w[0]][word] += weight
for s in sentences: add(s, 1)
for p in phrases: add(p, 25, True)
lines = []
for key, words in after.items():
    if any(k in blocked for k in key.split(" ")): continue
    least = 4 if " " in key else 3
    best = [w for w, n in words.most_common(5) if n >= least and w != key.split(" ")[-1]]
    if best: lines.append((-sum(words.values()), key + "=" + " ".join(best)))
lines.sort()
out = here / "../../app/src/main/assets/next_words_bn.txt"
out.write_text("\n".join(l for _, l in lines) + "\n", "utf-8"); print(len(lines), out.stat().st_size, "bytes")
