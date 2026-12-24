"""Merge the word list of riti (MPL-2.0) with frequencies of wordfreq (CC BY-SA 4.0).
usage: words.py riti/data/dictionary.json large_bn.msgpack.gz > words.tsv"""
import gzip, json, re, sys, unicodedata
import msgpack

norm = lambda w: unicodedata.normalize("NFC", w).strip()
bengali = re.compile("[\u0985-\u0994\u0995-\u09b9\u09bc\u09be-\u09cd\u09ce\u0981-\u0983\u200d\u200c]+$")
frequency = {}
for i, bucket in enumerate(msgpack.load(gzip.open(sys.argv[2]), raw=False)[1:]):
    for w in bucket:
        frequency[norm(w)] = max(0, 9 - i / 100)  # bucket number is centibels below 1, this is the zipf value
known = {norm(w) for l in json.load(open(sys.argv[1], encoding="utf8")).values() for w in l}
words = {w: max(frequency.get(w, 0), 1) for w in known}
for w, f in frequency.items():  # words missing in the list, only if common enough to be no typo
    if w not in words and f >= 3.5:
        words[w] = f - 0.5
for w, f in words.items():
    if bengali.match(w) and w[0] not in "\u09bc\u09be\u09bf\u09c0\u09c1\u09c2\u09c7\u09cb\u09cd":
        print(f"{w}\t{min(99, round(f * 10)):02d}")
