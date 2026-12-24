# MyBoard
HeliBoard-ভিত্তিক ব্যক্তিগত কিবোর্ড (GPL-3.0)। যোগ করা হয়েছে:
- অভ্রর মতো ফোনেটিক: `event/AvroPhonetic.kt`, `event/BnAvroCombiner.kt`
- শব্দের শেষে টা, টি, গুলো, র, তে, ই, ও (duitatei → দুইটাতেই, aroo → আরও): `withEnding` ও `withFinalO`, `event/PhoneticDictionary.kt`
- বাংলায় চলা ইংরেজি শব্দ (suggest বা sajest → সাজেস্ট): `event/LoanWords.kt`
- অফলাইন শব্দ-সাজেশন: `event/PhoneticDictionary.kt`, `assets/bn_phonetic.txt` (তৈরি হয় `tools/bn-phonetic` দিয়ে: words.py, forms.py, Generate.kt)
- সংক্ষিপ্ত রূপ (OIC → ওআইসি) ও চলতি ইংরেজি শব্দ: `event/EverydayWords.kt`
- উল্টো ইংরেজি, ⇄ একবার: hello world → dlrow olleh, দুইবার: olleh dlrow: `InputLogic.java`
- ক্লিপবোর্ডের সময়সীমার তালিকা: `PreferencesScreen.kt`

- Gboard-এর ব্যক্তিগত অভিধান (ZIP) ইমপোর্ট: `PersonalDictionaryImport.kt`, `PersonalPhoneticWords.kt`
- ইমোজি সার্চ (বাংলা, ইংরেজি, hasi → হাসি): `keyboard/emoji/EmojiNames.kt`, `assets/emoji_names.txt` (তৈরি হয় `tools/emoji-names` দিয়ে)
- লেখা অনুযায়ী ইমোজি: `keyboard/emoji/EmojiForText.kt`, `assets/emoji_for_text.txt`
- বাক্য অনুযায়ী যতিচিহ্ন (প্রশ্নের পরে ?): `latin/suggestions/PunctuationForText.kt`
- আমার ইমোজি (নিজের শব্দে ইমোজি): `keyboard/emoji/MyEmojis.kt`, `settings/screens/MyEmojisScreen.kt`
- পরের শব্দ (নিজের লেখা থেকে শেখা): `latin/suggestions/NextWords.kt`
- পরের শব্দ (সবার প্রচলিত): `CommonNextWords.kt`, `assets/next_words_bn.txt`, তালিকা বানানো হয় `tools/next-words` দিয়ে
- দ্রুত বাক্য, তারিখ, সময় ও সংখ্যা (⚡ বাটন): `latin/utils/QuickTexts.kt`, `QuickTextDialog.kt`, `settings/screens/QuickTextsScreen.kt`
- বাটন সাজানো: `latin/utils/ToolbarButtons.kt`, `keyboard_parser/BottomRow.kt`, `settings/screens/ButtonsScreen.kt`
- C, X, V চেপে ধরে কপি, কাট, পেস্ট: `getClipboardPopup` (`PopupKeysUtils.kt`)
- ক্লিপ বেছে মোছা: `keyboard/clipboard/ClipSelectionBar.kt`, `ClipboardHistoryView.kt`
- ভয়েস টাইপিং: `latin/voice/` (`VoiceInput` মোড বাছে, `OfflineVoice` রেকর্ড করে, `VoiceService` আলাদা প্রসেসে লেখায় বদলায়, `VoicePack` ফাইল নামায়), `settings/screens/VoiceScreen.kt`; ফাইল বানায় `tools/voice-pack/make.py`
- সহজ সেটিংস ও ছবি দেখে থিম বাছাই: `MainSettingsScreen.kt` (সব পাতা ও দেখানো সেটিংসের তালিকা `shownSettings`), `ThemeScreen.kt`
- প্রথম চালুর পাতা: `settings/WelcomeWizard.kt`

শব্দের উৎস: riti (MPL-2.0), wordfreq (CC BY-SA 4.0), ইমোজির নাম Unicode CLDR (Unicode License v3)।

মূল কোড: https://github.com/HeliBorg/HeliBoard (commit 1063863)।
- গোপনীয়তা: কিছু আপলোড হয় না, নেটওয়ার্কের কোড শুধু `VoicePack.kt`-এ (`PrivacyTest.kt` পাহারা দেয়), ক্লাউড ব্যাকআপ নেই।
