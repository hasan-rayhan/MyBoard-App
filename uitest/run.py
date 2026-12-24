#!/usr/bin/env python3
"""Types on the keyboard in an emulator, takes screenshots and checks where the chat bar is. usage: run.py OUTDIR"""
import glob, os, re, subprocess, sys, time
OUT = sys.argv[1]; os.makedirs(OUT, exist_ok=True)
IME = "com.hasanrayhan.myboard/helium314.keyboard.latin.LatinIME"
def adb(*a, text=True): return subprocess.run(["adb", *a], capture_output=True, text=text, timeout=90).stdout
def sh(c): return adb("shell", c)
API = sh("getprop ro.build.version.sdk").strip()
n = 0; problems = []; geo = None; letters = []
def screen():
    w, h = map(int, re.findall(r"(\d+)x(\d+)", sh("wm size"))[-1]); return w, h, int(re.findall(r"\d+", sh("wm density"))[-1]) / 160
W, H, D = screen()
def shot(name):
    global n; n += 1; open(f"{OUT}/{API}-{n:02d}-{name}.png", "wb").write(adb("exec-out", "screencap", "-p", text=False))
def bars():
    for _ in range(8):
        b = [tuple(map(int, b)) for b in re.findall(r"BAR y=(-?\d+)\.\.(-?\d+)", adb("logcat", "-d", "-s", "TESTCHAT:I"))]
        if b: return b
        time.sleep(1)
    return []
def keyboard():
    """top of the keyboard from its touchable region, and what it tells the app"""
    d = sh("dumpsys window InputMethod"); r = re.findall(r"touchable region=SkRegion\(\((-?\d+),(-?\d+),(-?\d+),(-?\d+)\)", d); c = re.findall(r"mGivenContentInsets=\[\d+,(-?\d+)\]", d); f = re.findall(r"Frames:.*? frame=\[\d+,(-?\d+)\]", d)
    vis = "mHasSurface=true" in d and "isVisible=true" in d
    return (int(r[-1][1]) if r else -1), (int(c[-1]) + (int(f[-1]) if f else 0) if c else -1), vis
def field():
    sh("uiautomator dump /sdcard/u.xml"); m = re.search(r'text="([^"]*)"[^>]*class="android.widget.EditText"', sh("cat /sdcard/u.xml")); return m.group(1) if m else None
def check(name, expect=None, h=None, hidden=False):
    global geo
    time.sleep(1); shot(name); h = h or H; b = bars(); bar = b[-1] if b else (-1, -1); top, told, vis = keyboard(); geo = None
    if hidden: ok = bar[1] > h * .85
    else: ok = top > h * (.2 if h < 1500 and W > h else .4) and abs(bar[1] - top) < 14 * D and abs(told - top) < 30 * D
    highest = min([x[0] for x in b] or [-1]); jump = highest >= 0 and highest < h * .3 and h == H and H > W
    text = field() if expect is not None else None
    if expect is not None and text != expect: ok = False
    if jump: ok = False
    if name == "open": letters.append(top)
    if name in ("emoji", "clipboard") and letters and abs(top - letters[0]) > 3 * D: ok = False  # same height as the letters
    print(f"RESULT api{API} {name}: bar={bar} keyboard={top} told={told} highest={highest} screen={h} text={text!r} {'ok' if ok else 'PROBLEM'}" + (f" expected {expect!r}" if expect is not None and text != expect else ""), flush=True)
    if not ok: problems.append(name)
    adb("logcat", "-c") if False else None
STRIP = 44
def rowy(r):
    global geo
    if geo is None:
        top, _, _ = keyboard(); nav = max([int(x) for x in re.findall(r"type=navigationBars frame=\[\d+,(\d+)\]", sh("dumpsys window"))] or [0]); geo = (top + STRIP * D, H - NAVPAD * D)
    a, b = geo; return a + (b - a) * (r + .5) / 4
NAVPAD = 48
COLS = {"sym": (.07, 3), "comma": (.185, 3), "lang": (.275, 3), "emoji": (.365, 3), " ": (.59, 3), ".": (.815, 3), "enter": (.93, 3), "shift": (.075, 2), "del": (.925, 2)}
ROWS = ["qwertyuiop", "asdfghjkl", "zxcvbnm"]
def pos(c):
    if c in COLS: x, r = COLS[c]
    else:
        r = next(i for i, t in enumerate(ROWS) if c in t); i = ROWS[r].index(c); x = [i * .1 + .05, i * .1 + .1, i * .1 + .2][r]
    return int(x * W), int(rowy(r))
def key(c, ms=None):
    x, y = pos(c); sh(f"input tap {x} {y}" if not ms else f"input swipe {x} {y} {x} {y} {ms}"); time.sleep(.15)
def write(t): sh(" && ".join("input tap %d %d" % pos(c) for c in t)); time.sleep(.6)
def openchat(flavor, again=True):
    adb("logcat", "-c"); sh(f"am force-stop com.example.testchat.{flavor}"); sh(f"am start -W -n com.example.testchat.{flavor}/com.example.testchat.ChatActivity"); time.sleep(2)
    if not refocus() and again: print("RESULT note: chat did not ask for the keyboard, starting it again", flush=True); openchat(flavor, False)
def refocus():
    """open the keyboard by tapping the text field, unless the app opened it already (a tap would hit a key then)"""
    for i in range(4):
        time.sleep(1.5); top, _, _ = keyboard(); b = bars()
        if b and b[-1][1] < H * .85 and top > H * .3: return True
        if i: print(f"RESULT note: keyboard not open after tap {i}", b[-1] if b else None, flush=True); open(f"{OUT}/{API}-closed-{n}-{i}.txt", "w").write(adb("logcat", "-d")[-300000:])
        if b: sh(f"input tap {int(W * .59)} {(b[-1][0] + b[-1][1])//2}"); time.sleep(1.5)
def clear(): sh("input keyevent KEYCODE_MOVE_END"); sh("input keyevent" + " KEYCODE_DEL" * 40 + " KEYCODE_FORWARD_DEL" * 40); time.sleep(.5)
def toolbar(i): sh(f"input tap {int((66 + 42 * i) * D)} {int(keyboard()[0] + STRIP * D / 2)}"); time.sleep(1.5)
def expand(): sh(f"input tap {int(21 * D)} {int(keyboard()[0] + STRIP * D / 2)}"); time.sleep(1.5)
def lang(): key("lang"); time.sleep(1.5)
def taptext(label):
    sh("uiautomator dump /sdcard/u.xml"); m = re.search(rf'(?:text|content-desc)="(?:{label})"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', sh("cat /sdcard/u.xml"))
    if not m: print(f"RESULT api{API} PROBLEM: {label} not found", flush=True); return
    x1, y1, x2, y2 = map(int, m.groups()); sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}"); time.sleep(2)
def find(label, tries=9):
    """scrolls down until the text is visible and not behind the navigation bar, then taps it"""
    for _ in range(tries):
        sh("uiautomator dump /sdcard/u.xml")
        m = re.search(rf'(?:text|content-desc)="(?:{label})"[^>]*?bounds="\[\d+,\d+\]\[\d+,(\d+)\]"', sh("cat /sdcard/u.xml"))
        if m and int(m.group(1)) < H * .93: return taptext(label)
        sh(f"input swipe {W//2} {int(H * .75)} {W//2} {int(H * .45)} 500"); time.sleep(1)
    print(f"RESULT api{API} PROBLEM: {label} not found by scrolling", flush=True)
def app():
    """main settings page. Stopping the app would make Android switch to another keyboard."""
    c = sh("cmd package resolve-activity --brief -c android.intent.category.LAUNCHER com.hasanrayhan.myboard").split()[-1]
    sh(f"am start -W -f 0x10008000 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {c}"); time.sleep(3)
def hold(c): sh("input swipe %d %d %d %d 900" % (pos(c) * 2)); time.sleep(1)
def back(): sh("input keyevent KEYCODE_BACK"); time.sleep(1.5)
def new15():
    """what was added in version 1.5"""
    fresh(); write("hello"); sh("input swipe %d %d %d %d 900 & sleep 0.7; screencap -p /sdcard/lp.png; wait" % (pos("c") * 2)); adb("pull", "/sdcard/lp.png", f"{OUT}/{API}-hold-c.png")
    clear(); hold("v"); check("hold-v-paste", "Hello"); 
    if int(API) >= 31: sh("input keycombination 113 29"); time.sleep(1); hold("x"); check("hold-x-cut", "Message"); hold("v"); check("paste-after-cut", "Hello")
    lang(); clear(); hold("v"); check("hold-v-bangla", "Hello"); lang()
    def bar(x, y=68): sh(f"input tap {int(x * D if x > 0 else W + x * D)} {int(keyboard()[0] + y * D)}"); time.sleep(1)  # the keyboard is not in uiautomator dumps
    def trash(): sh(f"input tap {int(W - 231 * D)} {int(keyboard()[0] + STRIP * D / 2)}"); time.sleep(1)
    openchat("classic"); write("second"); hold("c"); clear(); fresh(); write("a"); clear(); openchat("classic"); shot("before-clips"); key("comma", 900); time.sleep(1)
    shot("clips"); trash(); shot("clips-select"); bar(-167); shot("clips-all"); bar(-38); shot("clips-confirm"); bar(-139); shot("clips-cancelled")
    trash(); bar(80, 120); shot("clips-one"); bar(-38); bar(-53); shot("clips-one-deleted"); trash(); bar(-167); bar(-38); bar(-53); shot("clips-empty")
    app(); shot("new-settings"); find("Arrange buttons|বাটন সাজান"); shot("buttons"); taptext("Remove Undo|.* বাদ দিন"); shot("buttons-removed")
    sh("uiautomator dump /sdcard/u.xml"); h = re.findall(r'content-desc="(?:Drag to move|টেনে সরান)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', sh("cat /sdcard/u.xml"))
    if len(h) > 3: a, b = [((int(x[0]) + int(x[2])) // 2, (int(x[1]) + int(x[3])) // 2) for x in (h[3], h[0])]; sh(f"input draganddrop {a[0]} {a[1]} {b[0]} {b[1] - 20} 1500"); time.sleep(1.5); shot("buttons-dragged")
    find("Emoji"); shot("buttons-emoji-added"); fresh(); shot("keyboard-arranged"); expand(); shot("keyboard-arranged-2")
    fresh(); toolbar(7); shot("emoji-from-toolbar"); sh(f"input tap {int(74 * D)} {int(keyboard()[0] + STRIP * D / 2)}"); check("emoji-toolbar-back")
    app(); find("Arrange buttons|বাটন সাজান"); find("Restore original order|আগের মতো করুন", 14); shot("buttons-reset"); fresh(); check("after-reset"); write("hello"); check("after-reset-typing", "Hello")
    for name, label in (("voice-typing", "Voice typing|ভয়েস টাইপিং"), ("backup", "Backup and restore|ব্যাকআপ"), ("about", "About|অ্যাবাউট|সম্পর্কে")): app(); find(label); shot("page-" + name)
    for name, label in (("look", "Look|চেহারা"), ("languages", "Languages|ভাষা"), ("typing", "Suggestions and words|সাজেশন ও শব্দ"), ("quick", "Quick texts and clipboard|দ্রুত লেখা ও ক্লিপবোর্ড"), ("touch", "Sound and touch|শব্দ ও স্পর্শ")):
        app(); find(label); shot("page-" + name); sh(f"input swipe {W//2} {int(H * .8)} {W//2} {int(H * .25)} 500"); time.sleep(1); shot("page-" + name + "-end")
    app(); taptext("Search|সার্চ"); sh("input text vib"); time.sleep(1); shot("settings-search"); app()
    sh("ime disable " + IME); app(); shot("welcome-1"); taptext("Turn on|চালু করুন"); time.sleep(1); shot("welcome-system")
    sh("ime enable " + IME); time.sleep(3); shot("welcome-2"); back(); shot("welcome-2-button")
    sh("ime set " + IME); time.sleep(2); shot("welcome-3"); taptext("Settings|সেটিংস দেখুন"); shot("welcome-to-settings")
    sh("pm grant com.hasanrayhan.myboard android.permission.RECORD_AUDIO"); adb("logcat", "-c")
    app(); find("Voice typing|ভয়েস টাইপিং"); taptext("Offline \\(Bangla\\)|অফলাইন \\(বাংলা\\)"); shot("voice-offline-chosen"); taptext("Download|নামান"); shot("voice-download-started"); time.sleep(1); shot("voice-downloading")
    for i in range(40):
        sh("uiautomator dump /sdcard/u.xml"); page = sh("cat /sdcard/u.xml")
        if 'text="Done ✓"' in page and 'text="Delete"' in page: break
        time.sleep(3)
    shot("voice-downloaded"); print(f"RESULT api{API} voice-download: {'ok' if 'text="Delete"' in page else 'PROBLEM'} after {i} rounds", [l[-150:] for l in adb("logcat", "-d", "-s", "VoicePack").splitlines()][-4:], flush=True)
    if True:
        adb("logcat", "-c"); sh("am start -W -f 0x10008000 -n com.example.testchat.classic/com.example.testchat.ChatActivity --es speech 1"); time.sleep(20)
        said = [l.split("SPEECH ")[1] for l in adb("logcat", "-d", "-s", "TESTCHAT:I").splitlines() if "SPEECH" in l]; print(f"RESULT api{API} speech: {said[-1:]} after {len(said)} steps {'ok' if said and 'তার দল' in ' '.join(said) else 'PROBLEM'}", flush=True); shot("speech")
    app(); find("Voice typing|ভয়েস টাইপিং"); fresh(); shot("voice-key"); toolbar(0); time.sleep(1); shot("voice-listening"); time.sleep(4); shot("voice-listening-2"); print("RESULT microphone:", sh("dumpsys audio | grep -iE 'pack:com.hasanrayhan|silenced' | tail -4").split("\n"), sh("cmd appops get com.hasanrayhan.myboard RECORD_AUDIO").split("\n"), flush=True)
    log = adb("logcat", "-d"); print("RESULT voice-log:", [l[-130:] for l in log.splitlines() if "VoiceService" in l or "speech recognition error" in l or "OfflineVoice" in l][-6:], flush=True)
    time.sleep(12); shot("voice-ended"); write("hello"); t = field(); print(f"RESULT api{API} typing-after-voice: {t!r} {'ok' if t and 'ello' in t else 'PROBLEM'}", flush=True)
    app(); find("Voice typing|ভয়েস টাইপিং"); taptext("Google \\(online\\)|Google \\(অনলাইন\\)"); adb("logcat", "-c"); fresh(); toolbar(0); time.sleep(3); shot("online-listening"); time.sleep(8); shot("online-ended")
    print("RESULT online-log:", [l[-130:] for l in adb("logcat", "-d").splitlines() if "speech recognition error" in l][-6:], sh("settings get secure voice_recognition_service").strip(), flush=True)
    app(); find("Voice typing|ভয়েস টাইপিং"); taptext("Automatic|স্বয়ংক্রিয়"); shot("voice-auto-chosen")
    fresh(); toolbar(0); time.sleep(2); shot("auto-online"); sh("svc wifi disable; svc data disable"); time.sleep(6); fresh(); toolbar(0); time.sleep(2); shot("auto-offline"); sh("svc wifi enable; svc data enable"); time.sleep(5)
    app(); find("Voice typing|ভয়েস টাইপিং"); taptext("Off|বন্ধ"); fresh()
def fresh(flavor="classic"): openchat(flavor)
def new17():
    """what was added in version 1.7"""
    def center(): sh(f"input tap {int((W + 42 * D) / 2)} {int(keyboard()[0] + STRIP * D / 2)}"); time.sleep(1)
    def says(name, want): t = field(); print(f"RESULT api{API} {name}: text={t!r} {'ok' if t == want else 'PROBLEM'}", flush=True); shot(name)
    fresh(); write("how are you "); time.sleep(1); shot("marks-english"); center(); write("i"); says("mark-picked", "How are you? I")
    clear(); fresh(); lang(); clear(); write("tumi kemon acho "); time.sleep(1); shot("marks-bangla"); center(); write("ami bhalo achi "); time.sleep(1); shot("marks-bangla-2"); center(); says("mark-picked-bangla", "তুমি কেমন আছো? আমি ভালো আছি।")
    for typed, want in (("duitatei", "দুইটাতেই"), ("aroo", "আরও"), ("o", "ও"), ("sajest", "সাজেস্ট"), ("suggest", "সাজেস্ট"), ("jeta", "যেটা")): clear(); write(typed + " "); time.sleep(.5); says("bangla-" + typed, want + " ")
    clear(); lang(); app(); find("Arrange buttons|বাটন সাজান"); find("Emoji"); fresh()
    sh(f"input swipe {int(W * .9)} {int(keyboard()[0] + STRIP * D / 2)} {int(W * .1)} {int(keyboard()[0] + STRIP * D / 2)} 400"); time.sleep(1); shot("emoji-in-toolbar"); sh(f"input tap {int(W - 21 * D)} {int(keyboard()[0] + STRIP * D / 2)}"); time.sleep(1.5); shot("emoji-top")
    sh(f"input tap {int(74 * D)} {int(keyboard()[0] + STRIP * D / 2)}"); time.sleep(1); shot("emoji-top-back"); write("hello"); says("emoji-top-back-typing", "Hello")
ONLY_NEW = False  # True for a quick run
def steps():
    if ONLY_NEW: return new17()
    global W, H, D
    sh("settings put global hide_error_dialogs 1"); sh("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS")  # the launcher of the emulator sometimes hangs
    fresh(); new15(); new17()
    fresh(); check("open"); write("hello"); check("english", "Hello"); write(" how"); check("english2")
    fresh(); lang(); check("bangla"); write("ami"); check("bangla-ami", "আমি"); write(" apni bhalo "); check("bangla-words", "আমি আপনি ভালো "); write("niyeso"); time.sleep(1); shot("bangla-latin-first"); write(" "); check("bangla-everyday", "আমি আপনি ভালো নিয়েছো "); write("oic "); time.sleep(.5); check("bangla-abbreviation", "আমি আপনি ভালো নিয়েছো ওআইসি ")
    sh("input keyevent KEYCODE_MOVE_HOME"); time.sleep(1.5); key("enter"); time.sleep(1); t = field(); shot("enter-at-start")
    print(f"RESULT api{API} enter-at-start: text={t!r} {'ok' if t and t.replace('&#10;', chr(10)).startswith(chr(10)) else 'PROBLEM'}", flush=True)
    clear(); write("dhonnobad"); time.sleep(1); shot("emoji-while-typing"); write(" "); time.sleep(1); shot("emoji-after-word")
    for _ in range(2): clear(); write("ami skule jacchi "); time.sleep(1)
    clear(); write("ami "); time.sleep(1); shot("next-word"); clear(); write("dhonnobad "); time.sleep(1); shot("next-word-common")
    fresh(); lang(); toolbar(0); check("reverse"); write("hello world"); check("reverse-text", "dlrow olleh")
    fresh(); toolbar(0); check("reverse-words"); write("hello world"); check("reverse-words-text", "olleh dlrow")
    fresh(); toolbar(0); check("reverse-off"); write("hello"); check("after-reverse", "Hello")
    fresh(); key("emoji"); check("emoji"); key("emoji"); check("emoji-again"); clear(); write("hello"); check("typing-after-emoji", "Hello"); fresh(); key("sym"); check("symbols"); key("sym")
    sh("input swipe %d %d %d %d 900 & sleep 0.7; screencap -p /sdcard/lp.png; wait" % (pos("e") * 2)); adb("pull", "/sdcard/lp.png", f"{OUT}/{API}-longpress.png")
    fresh(); sh("input swipe %d %d %d %d 900" % (pos("a") * 2)); check("hold-a", "@"); clear(); sh("input swipe %d %d %d %d 900" % (pos("m") * 2)); check("hold-m", "?")
    fresh(); toolbar(1); check("clipboard")
    for _ in range(2):  # the result depends on timing
        fresh(); key("emoji"); time.sleep(1); sh(f"input tap {int(30 * D)} {int(keyboard()[0] + STRIP * D / 2)}"); time.sleep(5); shot("emoji-search-open"); print("RESULT emoji-log", [l[-110:] for l in adb("logcat", "-d").splitlines() if "emoji-search" in l][-12:], flush=True)
        sh("input text cake"); time.sleep(2); shot("emoji-search-cake"); sh("input keyevent KEYCODE_ENTER"); time.sleep(3); t = field(); shot("emoji-search-done")
        print(f"RESULT api{API} emoji-search: text={t!r} {'ok' if t and '\U0001F370' in t or t and '\U0001F382' in t or t and '&#1278' in t else 'PROBLEM'}", flush=True)
    fresh("edge"); check("edge"); write("hello"); check("edge-typing", "Hello")
    sh("input keyevent KEYCODE_HOME"); time.sleep(1); sh("am start -n com.example.testchat.edge/com.example.testchat.ChatActivity"); time.sleep(1); check("edge-return")
    adb("logcat", "-c"); sh("cmd uimode night yes"); time.sleep(3); check("dark-switched-while-open"); fresh(); check("dark"); lang(); write("bangla"); check("dark-bangla", "বাংলা"); fresh(); lang()
    sh("settings put system accelerometer_rotation 0"); sh("settings put system user_rotation 1"); time.sleep(4); W, H = H, W; check("landscape"); W, H = H, W
    sh("settings put system user_rotation 0"); time.sleep(4); adb("logcat", "-c"); sh("input keyevent KEYCODE_HOME"); time.sleep(1); sh("am start -n com.example.testchat.classic/com.example.testchat.ChatActivity"); refocus(); check("portrait-again"); sh("cmd uimode night no"); time.sleep(2)
    sh("cmd overlay enable com.android.internal.systemui.navbar.threebutton"); time.sleep(6); fresh(); check("three-buttons"); fresh("edge"); check("three-buttons-edge")
    sh("wm size 720x1600; wm density 320"); time.sleep(6); W, H, D = screen(); fresh(); check("small-screen"); write("hello"); check("small-screen-typing", "Hello"); fresh("edge"); check("small-screen-edge"); sh("wm size reset; wm density reset"); time.sleep(4); W, H, D = screen()
    app(); shot("app")
    find("Look|চেহারা"); taptext("All themes|সব থিম"); shot("themes")
    taptext("Rose|গোলাপ"); shot("theme-selected"); sh("input keyevent KEYCODE_BACK"); time.sleep(1)
    app(); find("Suggestions and words|সাজেশন ও শব্দ")
    find("My emojis|আমার ইমোজি"); shot("my-emojis"); sh(f"input tap {int(W * .85)} {int(H * .9)}"); time.sleep(3); shot("my-emojis-add"); sh("input text cricket"); time.sleep(2); shot("my-emojis-typed"); taptext("Save|সংরক্ষণ করুন"); shot("my-emojis-saved"); sh("input keyevent KEYCODE_BACK"); sh("input keyevent KEYCODE_BACK"); sh("input keyevent KEYCODE_BACK"); time.sleep(1)
    fresh(); toolbar(2); shot("quick-text"); taptext("[0-9]+ [A-Z][a-z]+ 20[0-9][0-9]"); check("quick-date")
    t = field(); print(f"RESULT api{API} quick-date: text={t!r} {'ok' if t and re.search('20[0-9][0-9]', t) else 'PROBLEM'}", flush=True)
    fresh(); toolbar(2); taptext("\\+ Add or change texts|\\+ বাক্য যোগ বা বদল করুন"); time.sleep(2); shot("quick-texts-screen")
    sh(f"input tap {int(W * .85)} {int(H * .9)}"); time.sleep(3); sh("input text Debiganj"); time.sleep(1); taptext("Save|সংরক্ষণ করুন"); shot("quick-texts-saved")
    fresh(); toolbar(2); shot("quick-text-list"); taptext("Debiganj"); check("quick-phrase", "Debiganj")
    fresh(); [key(c, 900) for c in "qwe"]; check("numbers", "123"); expand(); toolbar(2); shot("quick-digits"); taptext("123 → ১২৩"); check("quick-digits-done", "১২৩")
    fresh(); lang(); toolbar(2); shot("quick-bangla"); taptext("[^\"]* [০-৯]+:[০-৯]+"); t = field(); print(f"RESULT api{API} quick-bangla: text={t!r} {'ok' if t and ':' in t else 'PROBLEM'}", flush=True); shot("quick-bangla-done"); fresh(); lang()
    sh("monkey -p com.hasanrayhan.myboard -c android.intent.category.LAUNCHER 1"); time.sleep(4); sh("input keyevent KEYCODE_BACK"); time.sleep(2); shot("settings-after-back"); app(); find("Quick texts and clipboard|দ্রুত লেখা ও ক্লিপবোর্ড"); shot("settings-quick"); find("Quick texts|দ্রুত বাক্য"); find("Date, time and digits|তারিখ, সময় ও সংখ্যা"); shot("settings-quick-off")
    fresh(); shot("quick-off")
    fresh(); shot("chat-with-theme")
    app(); find("Quick texts and clipboard|দ্রুত লেখা ও ক্লিপবোর্ড"); find("Quick texts|দ্রুত বাক্য"); find("Date, time and digits|তারিখ, সময় ও সংখ্যা")
if __name__ == "__main__":
    for a in glob.glob("apks/*.apk"): print(a, adb("install", "-r", a).strip())
    sh("settings put global hide_error_dialogs 1"); sh("settings put secure show_ime_with_hard_keyboard 1"); time.sleep(40)  # let the system settle after boot
    for i in range(5):
        sh("ime enable " + IME); sh("ime set " + IME)
        if "myboard" in sh("settings get secure default_input_method"): break
        time.sleep(5)
    try: steps()
    except Exception as e:
        import traceback; traceback.print_exc(); print("RESULT script error", repr(e)); shot("error")
    print("RESULT keyboard in the end:", sh("settings get secure default_input_method").strip())
    crash = adb("logcat", "-d", "-b", "crash")
    print("RESULT crashes:", crash[-2500:] if "myboard" in crash else "none"); print("RESULT problems:", problems, flush=True)
    open(f"{OUT}/{API}-dump.txt", "w").write(sh("dumpsys window InputMethod")[:9000]); open(f"{OUT}/{API}-log.txt", "w").write(adb("logcat", "-d")[-400000:])
