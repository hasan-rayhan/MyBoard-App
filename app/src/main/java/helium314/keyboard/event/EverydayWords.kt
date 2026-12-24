// SPDX-License-Identifier: GPL-3.0-only

package helium314.keyboard.event

/**
 * Words where the sound of the typed letters is not enough: short spellings (tmi), English words with their usual
 * Bengali spelling (software), and abbreviations that are read letter by letter (OIC, ui).
 */
object EverydayWords {
    /** @return Bengali spelling of [latin], null if there is nothing special. [unknown] if there is no word with this sound */
    fun find(latin: String, unknown: Boolean): String? {
        // everything in capitals is an abbreviation, even if it could be a word
        abbreviation.matchEntire(latin)?.let { return spell(it.groupValues[1], it.groupValues[2]) }
        val lower = latin.lowercase()
        words[lower]?.let { return it }
        LoanWords.find(lower)?.let { return it }
        if (lower in abbreviations) return spell(lower, "")
        for (suffix in suffixes) {
            val stem = lower.removeSuffix(suffix)
            if (stem.length > 2 && stem != lower && stem in abbreviations) return spell(stem, suffix)
        }
        // Without vowel it's not a word, e.g. lg. But longer ones may be a short spelling, e.g. krlm.
        return if ((unknown || lower.length == 2) && lower.none { it in VOWELS }) findPossible(lower) else null
    }

    /** @return [latin] read letter by letter if it is short, and not just the start of a word like kh */
    fun findPossible(latin: String): String? {
        val lower = latin.lowercase()
        if (lower.any { it !in 'a'..'z' }) return null
        if (lower.length !in 2..(if (lower.any { it in VOWELS }) 4 else 5)) return null
        if (lower.length == 2 && (lower[1] == 'h' || lower[0] == lower[1])) return null
        return spell(lower, "")
    }

    fun wordFor(lower: String) = words[lower]
    val all: Collection<String> get() = words.values

    private fun spell(letters: String, suffix: String): String {
        val name = letters.lowercase().map { letterNames[it - 'a'] }.joinToString("")
        val endsWithVowel = letters.last().lowercaseChar() !in "fhlmnrsxz"
        return name + when (suffix) {
            "" -> ""
            "r", "er" -> if (endsWithVowel) "র" else "ের"
            "e", "te" -> if (endsWithVowel) "তে" else "ে"
            "ke" -> "কে"
            "ta" -> "টা"
            "gulo" -> "গুলো"
            "o" -> "ও"
            else -> "ই"
        }
    }

    private const val VOWELS = "aeiouyw"
    private val suffixes = listOf("gulo", "er", "te", "ke", "ta", "r", "e", "o", "i")
    private val abbreviation = Regex("([A-Z]{2,})(gulo|er|te|ke|ta|r|e|o|i)?")
    private val letterNames = ("এ বি সি ডি ই এফ জি এইচ আই জে কে এল এম এন ও পি কিউ আর এস টি ইউ ভি ডব্লিউ এক্স ওয়াই জেড").split(' ')

    /** used without capitals too, so don't add what could be a common word */
    private val abbreviations = (
        "ui ux bmw www ai oic id ip os pc cv ac dc sp oc un uk usa uae eu uno ngo nid ssc hsc jsc psc bcs " +
        "bba mba bsc msc llb phd mbbs bnp bgb bsf ntv btv atv bbc cnn afp sms mms otp gps usb cpu gpu ssd hdd led lcd pdf " +
        "jpg png gif psd html css php sql api url seo cpa cpc kdp ceo cfo cto hr vip gpa cgpa mcq icu ecg mri ct bp hiv " +
        "icc bcb bpl ipl bfa odi dj mc pr qr atm emi bmi dna rna ddt lpg cng bdr dmp upi nctb ntrca ime apk sdk ide ios " +
        "dns vpn isp lan wan ssl http https xml json csv svg ppt doc xls rgb cmyk dpi ppi fps hdr dvd lms cms crm erp roi kpi " +
        "usp faq asap fyi btw brb wto imf adb wfp ilo undp unhcr iaea eec cia fbi kgb nsi dgfi dsb cid pbi nbr bsec btrc bteb " +
        "bup iub nsu aiub ewu aaub mphil fcps bds dvm cma llm gre gmat abp ndtv rtv etv bss unb pti dpa udc uz vc md " +
        "dg aig igp adc tno ngos ec rmg epz bscic pdb desco dpdc nesco reb rpcl wasa rajuk hsv tb pcr cbc eeg usg opd bcg epi iv " +
        "ors bpm lcm hcf cq gsm lte nfc otg oled amoled qled uhd fhd ups psu bios uefi ntfs exe "
        ).trim().split(' ').toHashSet()

    private val words: Map<String, String> = (
        "nato ন্যাটো|aids এইডস|ielts আইইএলটিএস|dr ডা.|hm হুম|hmm হুম|tk টাকা|tmi তুমি|tmr তোমার|tomr তোমার|amr আমার|ami আমি|apnr আপনার|kmn কেমন|kemn কেমন|kno কেন|ajk আজকে|aj আজ|kal কাল|akn এখন|ekn এখন|akhn এখন|" +
        "ekhn এখন|onk অনেক|hbe হবে|hby হবে|krbo করবো|krte করতে|krsi করছি|krche করছে|korbo করবো|bujhsi বুঝছি|aro আরো|bolo বলো|cha চা|soto ছোট|" +
        "valobasi ভালোবাসি|valobashi ভালোবাসি|bhalobashi ভালোবাসি|bhalobasi ভালোবাসি|valobasa ভালোবাসা|valobasha ভালোবাসা|bhalobasha ভালোবাসা|" +
        "kano কেন|pach পাঁচ|jeta যেটা|mota মোটা|pet পেট|not নোট|sono শোনো|ekhono এখনো|akhono এখনো|asbo আসবো|ashbo আসবো|kew কেউ|khubi খুবই|bisnes বিজনেস|bisness বিজনেস|reportar রিপোর্টার|riportar রিপোর্টার|kaliganj কালীগঞ্জ|sonahar সোনাহার|tetulia তেঁতুলিয়া|" +
        "atwari আটোয়ারী|atoyari আটোয়ারী|boda বোদা|polis পুলিশ|opsan অপশন|opshon অপশন|websait ওয়েবসাইট|stesan স্টেশন|stesion স্টেশন|bateri ব্যাটারি|" +
        "charjar চার্জার|gmel জিমেইল|machin মেশিন|netwark নেটওয়ার্ক|sampadok সম্পাদক|sompadok সম্পাদক|nius নিউজ|most মোস্ট|must মাস্ট|poster পোস্টার|porbo পড়বো|porbona পড়বোনা|jan জান|chol চল|ak এক|uh উহ|us উস|ik ইক|oy ওই|ay আয়|ha হ্যাঁ|haa হ্যাঁ|han হ্যাঁ|hae হ্যাঁ|hya হ্যাঁ|hyan হ্যাঁ|" +
        "boso বসো|utho ওঠো|otho ওঠো|jeyo যেও|diyo দিও|niyo নিও|arey আরে|acha আচ্ছা|jai যাই|hoi হই|dei দেই|ney নেয়|koy কয়|panch পাঁচ|" +
        "mou মৌ|due দুই|bis বিশ|ekso একশো|hoito হয়তো|hoyto হয়তো|" +
        "eid ঈদ|masjid মসজিদ|union ইউনিয়ন|chairman চেয়ারম্যান|second সেকেন্ড|minute মিনিট|jommodin জন্মদিন|shongbadik সাংবাদিক|songbadik সাংবাদিক|" +
        "abhawa আবহাওয়া|abhaoya আবহাওয়া|abohawa আবহাওয়া|thikase ঠিক আছে|thikache ঠিক আছে|thikachhe ঠিক আছে|ghumalam ঘুমালাম|ghumabe ঘুমাবে|ghumaben ঘুমাবেন|ghumacchi ঘুমাচ্ছি|ghumassi ঘুমাচ্ছি|ghumasse ঘুমাচ্ছে|ghumacche ঘুমাচ্ছে|" +
        "ghumaccho ঘুমাচ্ছো|ghumacchen ঘুমাচ্ছেন|ghumacchilam ঘুমাচ্ছিলাম|mea মেয়ে|kintu কিন্তু|kintuk কিন্তুক|r আর|ar আর|school স্কুল|college কলেজ|phone ফোন|mobile মোবাইল|facebook ফেসবুক|" +
        "messenger মেসেঞ্জার|whatsapp হোয়াটসঅ্যাপ|youtube ইউটিউব|google গুগল|internet ইন্টারনেট|online অনলাইন|computer কম্পিউটার|class ক্লাস|" +
        "office অফিস|message মেসেজ|video ভিডিও|photo ফটো|please প্লিজ|sorry সরি|thanks থ্যাংকস|okay ওকে|ok ওকে|sir স্যার|teacher টিচার|" +
        "doctor ডাক্তার|hospital হাসপাতাল|insallah ইনশাআল্লাহ|inshallah ইনশাআল্লাহ|insha'allah ইনশাআল্লাহ|mashallah মাশাআল্লাহ|masallah মাশাআল্লাহ|" +
        "assalamualaikum আসসালামু আলাইকুম|assalamu আসসালামু|alaikum আলাইকুম|panchagarh পঞ্চগড়|ponchogor পঞ্চগড়|poncogor পঞ্চগড়|" +
        "thakurgaon ঠাকুরগাঁও|debiganj দেবীগঞ্জ|rangpur রংপুর|dinajpur দিনাজপুর|dhaka ঢাকা|software সফটওয়্যার|hardware হার্ডওয়্যার|design ডিজাইন|" +
        "designer ডিজাইনার|app অ্যাপ|apps অ্যাপস|website ওয়েবসাইট|web ওয়েব|link লিংক|file ফাইল|folder ফোল্ডার|laptop ল্যাপটপ|keyboard কিবোর্ড|" +
        "mouse মাউস|monitor মনিটর|printer প্রিন্টার|server সার্ভার|password পাসওয়ার্ড|account অ্যাকাউন্ট|email ইমেইল|gmail জিমেইল|mail মেইল|" +
        "chat চ্যাট|group গ্রুপ|page পেজ|post পোস্ট|comment কমেন্ট|share শেয়ার|like লাইক|live লাইভ|status স্ট্যাটাস|profile প্রোফাইল|" +
        "camera ক্যামেরা|audio অডিও|download ডাউনলোড|upload আপলোড|update আপডেট|install ইনস্টল|setting সেটিং|settings সেটিংস|option অপশন|button বাটন|" +
        "screen স্ক্রিন|screenshot স্ক্রিনশট|charger চার্জার|charge চার্জ|battery ব্যাটারি|network নেটওয়ার্ক|wifi ওয়াইফাই|data ডাটা|" +
        "recharge রিচার্জ|bkash বিকাশ|nagad নগদ|project প্রজেক্ট|client ক্লায়েন্ট|freelancer ফ্রিল্যান্সার|freelancing ফ্রিল্যান্সিং|" +
        "business বিজনেস|market মার্কেট|marketing মার্কেটিং|product প্রোডাক্ট|order অর্ডার|delivery ডেলিভারি|payment পেমেন্ট|bank ব্যাংক|card কার্ড|" +
        "cash ক্যাশ|discount ডিসকাউন্ট|offer অফার|company কোম্পানি|manager ম্যানেজার|boss বস|meeting মিটিং|report রিপোর্ট|news নিউজ|channel চ্যানেল|" +
        "reporter রিপোর্টার|editor এডিটর|student স্টুডেন্ট|exam এক্সাম|result রেজাল্ট|university ইউনিভার্সিটি|admission অ্যাডমিশন|routine রুটিন|" +
        "homework হোমওয়ার্ক|coaching কোচিং|science সায়েন্স|english ইংলিশ|math ম্যাথ|ict আইসিটি|bus বাস|train ট্রেন|ticket টিকিট|station স্টেশন|" +
        "bike বাইক|car কার|driver ড্রাইভার|road রোড|hotel হোটেল|restaurant রেস্টুরেন্ট|party পার্টি|birthday বার্থডে|happy হ্যাপি|cricket ক্রিকেট|" +
        "football ফুটবল|team টিম|match ম্যাচ|game গেম|player প্লেয়ার|movie মুভি|drama ড্রামা|fan ফ্যান|light লাইট|fridge ফ্রিজ|tv টিভি|cooler কুলার|" +
        "medicine মেডিসিন|clinic ক্লিনিক|nurse নার্স|police পুলিশ|time টাইম|problem প্রবলেম|solution সলিউশন|solve সলভ|plan প্ল্যান|idea আইডিয়া|" +
        "tension টেনশন|mood মুড|busy বিজি|ready রেডি|free ফ্রি|full ফুল|late লেট|final ফাইনাল|simple সিম্পল|smart স্মার্ট|nice নাইস|good গুড|" +
        "morning মর্নিং|night নাইট|hello হ্যালো|hi হাই|bye বাই|welcome ওয়েলকাম|congratulations কংগ্রাচুলেশনস|friend ফ্রেন্ড|number নাম্বার|" +
        "address অ্যাড্রেস|interview ইন্টারভিউ|certificate সার্টিফিকেট|document ডকুমেন্ট|print প্রিন্ট|photocopy ফটোকপি|claude ক্লড|gemini জেমিনি|" +
        "chatgpt চ্যাটজিপিটি|android অ্যান্ড্রয়েড|iphone আইফোন|instagram ইনস্টাগ্রাম|twitter টুইটার|telegram টেলিগ্রাম|imo ইমো|logo লোগো|" +
        "banner ব্যানার|poster পোস্টার|color কালার|font ফন্ট|template টেমপ্লেট|copy কপি|paste পেস্ট|delete ডিলিট|save সেভ|search সার্চ|type টাইপ|" +
        "typing টাইপিং|voice ভয়েস|call কল|missedcall মিসডকল|fifa ফিফা|pin পিন|rom রম|sim সিম|buet বুয়েট|unesco ইউনেস্কো|unicef ইউনিসেফ|saarc সার্ক|" +
        "nasa নাসা|"
        ).split('|').filter { it.isNotEmpty() }.associate { it.substringBefore(' ') to it.substringAfter(' ') }
}
