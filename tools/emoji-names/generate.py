#!/usr/bin/env python3
"""Creates assets/emoji_names.txt from the npm packages cldr-annotations-full and cldr-annotations-derived-full (Unicode License v3).
Lines are in the order of the emoji view: emoji, name and keywords in English, name and keywords in Bengali. Tabs between the parts,
| between keywords, the name is first. usage: generate.py CLDR_DIR (contains the unpacked packages)"""
import glob, json, os, sys
root = os.path.dirname(os.path.abspath(__file__)) + "/../../app/src/main/assets/"
# common words that are missing in CLDR
EXTRA = {"❤️": "ভালোবাসা|প্রেম|লাভ", "😍": "ভালোবাসা|প্রেম", "🥰": "ভালোবাসা|আদর", "😘": "চুমু|আদর", "😢": "কষ্ট|মন খারাপ|কান্না", "😭": "কষ্ট|কান্না", "💔": "কষ্ট|ব্রেকআপ",
    "😔": "মন খারাপ|কষ্ট", "😞": "মন খারাপ", "😡": "রাগ", "😠": "রাগ", "🤲": "দোয়া|মোনাজাত|আমিন", "🙏": "দোয়া|অনুরোধ|প্লিজ|দুঃখিত", "🕌": "মসজিদ|নামাজ|ঈদ", "🌙": "চাঁদ|ঈদ|রমজান|রাত",
    "🕋": "কাবা|হজ|মক্কা", "📿": "তসবিহ", "🎉": "অভিনন্দন|পার্টি", "👍": "ঠিক আছে|সাবাশ|লাইক|হ্যাঁ", "👎": "না|ডিসলাইক", "👏": "সাবাশ|তালি", "👋": "সালাম|হাই|বিদায়", "🤝": "সালাম|হ্যান্ডশেক",
    "🍚": "ভাত", "🍛": "ভাত|তরকারি|বিরিয়ানি", "☕": "চা|কফি", "🍵": "চা", "🐟": "মাছ|ইলিশ", "🐅": "বাঘ", "🐯": "বাঘ", "🥭": "আম", "🌧️": "বৃষ্টি", "🏏": "ক্রিকেট", "⚽": "ফুটবল|খেলা", "😴": "ঘুম",
    "🤒": "জ্বর|অসুস্থ", "🎂": "হ্যাপি বার্থডে", "🇧🇩": "বাংলাদেশ|লাল সবুজ", "💯": "একশো", "🔥": "আগুন", "📚": "বই|পড়াশোনা", "🏫": "স্কুল|বিদ্যালয়", "🛺": "রিকশা|অটো", "🚌": "বাস", "💰": "টাকা", "💵": "টাকা", "🤣": "হাসি"}
names = {}
for lang in ("en", "bn"):
    names[lang] = {}
    for f in glob.glob(sys.argv[1] + f"/**/{lang}/annotations.json", recursive=True):
        d = json.load(open(f, encoding="utf-8")); d = d.get("annotations") or d["annotationsDerived"]
        for e, v in d["annotations"].items(): names[lang].setdefault(e.replace("\ufe0f", ""), v)
order = "SMILEYS_AND_EMOTION PEOPLE_AND_BODY ANIMALS_AND_NATURE FOOD_AND_DRINK ACTIVITIES TRAVEL_AND_PLACES OBJECTS SYMBOLS FLAGS".split()
out, missing, seen = [], [], set()
for c in order:
    for line in open(root + f"emoji/{c}.txt", encoding="utf-8"):
        emoji = line.split()[0] if line.split() else ""
        key = emoji.replace("\ufe0f", "")
        if not emoji or key in seen: continue
        seen.add(key); parts = []
        for lang in ("en", "bn"):
            v = names[lang].get(key) or {}
            words = v.get("tts", []) + (EXTRA.get(emoji, "").split("|") if lang == "bn" and emoji in EXTRA else []) + v.get("default", [])
            parts.append("|".join(dict.fromkeys(w.strip().lower().replace("\u200c", "") for w in words)))
        if not any(parts): missing.append(emoji); continue
        out.append("\t".join([emoji] + parts))
open(root + "emoji_names.txt", "w", encoding="utf-8").write("\n".join(out) + "\n")
print(len(out), "emojis, without names:", missing)
