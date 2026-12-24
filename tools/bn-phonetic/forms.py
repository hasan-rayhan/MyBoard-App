"""Adds everyday verb forms that are missing in the word list, e.g. নিয়েছো and করতেছি, and removes some junk.
usage: forms.py words.tsv > all_words.tsv"""
import sys
words = {}
for line in open(sys.argv[1], encoding="utf-8"):
    w, f = line.rstrip("\n").split("\t")
    if not w.endswith("\u0983"): words[w] = int(f)  # with visarga at the end it's a typo for a colon
known = dict(words)
def add(word, frequency): words[word] = max(words.get(word, 0), max(10, min(99, frequency)))
for w, f in known.items():
    stem = w[:-2]
    if w.endswith("ছে") and f >= 25 and (stem + "ছি" in known or stem + "ছেন" in known) and len(stem) > 1:
        best = max(f, known.get(stem + "ছি", 0))
        for ending, less in {"ছি": 8, "ছেন": 8, "ছ": 14, "ছো": 13, "ছিস": 20, "ছিল": 10, "ছিলো": 16, "ছিলাম": 12, "ছিলেন": 12, "ছিলে": 18}.items():
            if stem + ending not in known or ending == "ছো": add(stem + ending, best - less)
        if stem + "তে" in known and not stem.endswith("তে"):
            for ending, less in {"তেছে": 18, "তেছি": 18, "তেছেন": 22, "তেছো": 21, "তেছিলাম": 26}.items(): add(stem + ending, best - less)
    if w.endswith("ছ") and len(w) > 3 and w[:-1] + "ছি" in known: add(w + "ো", f - 1)
    if w.endswith("বে") and f >= 25 and stem + "বেন" in known and len(stem) > 0:
        add(stem + "ব", known.get(stem + "ব", f - 8)); add(stem + "বো", known.get(stem + "ব", f - 8) - 3)
    if w.endswith("লে") and f >= 25 and stem + "লাম" in known and stem + "ল" in known: add(stem + "লো", known[stem + "ল"] - 5)
    if w.endswith("তে") and f >= 25 and stem + "তাম" in known and stem + "ত" in known: add(stem + "তো", known[stem + "ত"] - 5)
print(len(words) - len(known), "words added", file=sys.stderr)
for w, f in words.items(): print(f"{w}\t{f:02d}")
