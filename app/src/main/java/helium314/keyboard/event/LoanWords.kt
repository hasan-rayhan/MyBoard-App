// SPDX-License-Identifier: GPL-3.0-only

package helium314.keyboard.event

/** English words that are common in Bengali. They are found by the English spelling (suggest) and by sound (sajest), see [PhoneticDictionary]. */
object LoanWords {
    /** Bengali spelling of the English word [lower], also for forms like chatting and projects */
    fun find(lower: String): String? {
        words[lower]?.let { return it }
        if (lower.length > 5 && lower.endsWith("ing")) {
            val stem = lower.dropLast(3)
            val word = known(stem) ?: known(stem + "e") ?: (if (stem[stem.length - 1] == stem[stem.length - 2]) known(stem.dropLast(1)) else null)
            if (word != null) return word + if (endsWithConsonant(word)) "িং" else "\u09DF\u09BFং"
        }
        if (lower.length > 4 && lower.endsWith("s") && !lower.endsWith("ss"))
            return known(lower.dropLast(1))?.let { it + "স" }
        return null
    }

    private fun known(word: String) = words[word] ?: EverydayWords.wordFor(word)

    private fun endsWithConsonant(word: String) = word.last() in 'ক'..'হ' || word.last() == '\u09BC' || word.last() in "\u09DC\u09DF"

    val all: Collection<String> get() = words.values

    private val words: Map<String, String> by lazy {
        LIST.split('|', '\n').map { it.trim() }.filter { it.isNotEmpty() }.associate { it.substringBefore(' ') to it.substringAfter(' ') }
    }

    private const val LIST = """
accident অ্যাকসিডেন্ট|action অ্যাকশন|active অ্যাক্টিভ|activity অ্যাক্টিভিটি|actor অ্যাক্টর|actually অ্যাকচুয়ালি|add অ্যাড|
adjust অ্যাডজাস্ট|admin অ্যাডমিন|advance অ্যাডভান্স|advice অ্যাডভাইস|agency এজেন্সি|agent এজেন্ট|agreement এগ্রিমেন্ট|
airport এয়ারপোর্ট|alarm অ্যালার্ম|album অ্যালবাম|alert অ্যালার্ট|allow অ্যালাউ|ambulance অ্যাম্বুলেন্স|animation অ্যানিমেশন|
answer আনসার|apartment অ্যাপার্টমেন্ট|application অ্যাপ্লিকেশন|apply অ্যাপ্লাই|appointment অ্যাপয়েন্টমেন্ট|
appreciate অ্যাপ্রিশিয়েট|approach অ্যাপ্রোচ|approve অ্যাপ্রুভ|april এপ্রিল|area এরিয়া|army আর্মি|arrest অ্যারেস্ট|
article আর্টিকেল|artist আর্টিস্ট|assignment অ্যাসাইনমেন্ট|assist অ্যাসিস্ট|assistant অ্যাসিস্ট্যান্ট|attach অ্যাটাচ|attack অ্যাটাক|
attendance অ্যাটেনডেন্স|attention অ্যাটেনশন|attitude অ্যাটিটিউড|august আগস্ট|auto অটো|automatic অটোমেটিক|available অ্যাভেইলেবল|
award অ্যাওয়ার্ড|awesome অসাম|baby বেবি|background ব্যাকগ্রাউন্ড|backup ব্যাকআপ|balance ব্যালেন্স|ball বল|bangla বাংলা|
basic বেসিক|bathroom বাথরুম|beautiful বিউটিফুল|bedroom বেডরুম|best বেস্ট|bill বিল|billion বিলিয়ন|biology বায়োলজি|biscuit বিস্কুট|
black ব্ল্যাক|block ব্লক|blog ব্লগ|blood ব্লাড|blue ব্লু|board বোর্ড|body বডি|book বুক|booking বুকিং|boost বুস্ট|border বর্ডার|
bottle বোতল|box বক্স|boyfriend বয়ফ্রেন্ড|brain ব্রেইন|branch ব্রাঞ্চ|brand ব্র্যান্ড|branding ব্র্যান্ডিং|break ব্রেক|
breakfast ব্রেকফাস্ট|bridge ব্রিজ|bright ব্রাইট|broadcast ব্রডকাস্ট|brother ব্রাদার|browser ব্রাউজার|budget বাজেট|bug বাগ|
builder বিল্ডার|building বিল্ডিং|burger বার্গার|businessman বিজনেসম্যান|cable ক্যাবল|cake কেক|calculator ক্যালকুলেটর|
calendar ক্যালেন্ডার|cameraman ক্যামেরাম্যান|campus ক্যাম্পাস|cancel ক্যানসেল|cancer ক্যানসার|candidate ক্যান্ডিডেট|
canteen ক্যান্টিন|capacity ক্যাপাসিটি|capital ক্যাপিটাল|captain ক্যাপ্টেন|caption ক্যাপশন|capture ক্যাপচার|career ক্যারিয়ার|
cartoon কার্টুন|cast কাস্ট|category ক্যাটাগরি|celebrate সেলিব্রেট|celebrity সেলিব্রিটি|center সেন্টার|centre সেন্টার|
ceremony সেরিমনি|chain চেইন|challenge চ্যালেঞ্জ|champion চ্যাম্পিয়ন|chance চান্স|change চেঞ্জ|chapter চ্যাপ্টার|
character ক্যারেক্টার|chart চার্ট|chatting চ্যাটিং|check চেক|chemistry কেমিস্ট্রি|chicken চিকেন|chief চিফ|chocolate চকলেট|
choice চয়েস|cinema সিনেমা|circle সার্কেল|city সিটি|classroom ক্লাসরুম|clean ক্লিন|clear ক্লিয়ার|clever ক্লেভার|click ক্লিক|
clip ক্লিপ|clipboard ক্লিপবোর্ড|close ক্লোজ|cloud ক্লাউড|club ক্লাব|cluster ক্লাস্টার|coach কোচ|code কোড|coding কোডিং|coffee কফি|
collect কালেক্ট|collection কালেকশন|comfortable কমফোর্টেবল|commission কমিশন|committee কমিটি|common কমন|communication কমিউনিকেশন|
community কমিউনিটি|compare কম্পেয়ার|competition কম্পিটিশন|complain কমপ্লেইন|complete কমপ্লিট|complex কমপ্লেক্স|concept কনসেপ্ট|
concert কনসার্ট|condition কন্ডিশন|conference কনফারেন্স|confidence কনফিডেন্স|confirm কনফার্ম|confuse কনফিউজ|confused কনফিউজড|
connect কানেক্ট|connection কানেকশন|contact কন্টাক্ট|content কনটেন্ট|contest কনটেস্ট|continue কন্টিনিউ|contract কন্ট্রাক্ট|
control কন্ট্রোল|convert কনভার্ট|cool কুল|corner কর্নার|correct কারেক্ট|corruption করাপশন|cost কস্ট|counter কাউন্টার|
country কান্ট্রি|couple কাপল|courier কুরিয়ার|course কোর্স|court কোর্ট|cover কভার|crack ক্র্যাক|crash ক্র্যাশ|cream ক্রিম|
create ক্রিয়েট|creative ক্রিয়েটিভ|creator ক্রিয়েটর|credit ক্রেডিট|crime ক্রাইম|crop ক্রপ|custom কাস্টম|customer কাস্টমার|
cute কিউট|cycle সাইকেল|dance ড্যান্স|danger ডেঞ্জার|dark ডার্ক|dashboard ড্যাশবোর্ড|database ডাটাবেস|dead ডেড|deadline ডেডলাইন|
deal ডিল|dear ডিয়ার|december ডিসেম্বর|decision ডিসিশন|default ডিফল্ট|degree ডিগ্রি|delay ডিলে|delivered ডেলিভারড|demo ডেমো|
department ডিপার্টমেন্ট|depression ডিপ্রেশন|description ডেসক্রিপশন|desktop ডেস্কটপ|detail ডিটেইল|details ডিটেইলস|develop ডেভেলপ|
developer ডেভেলপার|development ডেভেলপমেন্ট|device ডিভাইস|diary ডায়েরি|dictionary ডিকশনারি|diet ডায়েট|different ডিফারেন্ট|
difficult ডিফিকাল্ট|digest ডাইজেস্ট|digital ডিজিটাল|dinner ডিনার|diploma ডিপ্লোমা|direct ডিরেক্ট|direction ডিরেকশন|
director ডিরেক্টর|disable ডিজেবল|disaster ডিজাস্টার|discuss ডিসকাস|discussion ডিসকাশন|display ডিসপ্লে|disturb ডিস্টার্ব|
division ডিভিশন|domain ডোমেইন|donate ডোনেট|double ডাবল|dream ড্রিম|dress ড্রেস|drink ড্রিংক|drive ড্রাইভ|driving ড্রাইভিং|
duty ডিউটি|east ইস্ট|easy ইজি|edit এডিট|editing এডিটিং|education এডুকেশন|effect ইফেক্ট|efficient এফিশিয়েন্ট|election ইলেকশন|
electric ইলেকট্রিক|electricity ইলেকট্রিসিটি|electronics ইলেকট্রনিক্স|emergency ইমার্জেন্সি|emoji ইমোজি|emotion ইমোশন|
emotional ইমোশনাল|employee এমপ্লয়ি|enable এনাবল|encourage এনকারেজ|energy এনার্জি|engine ইঞ্জিন|engineer ইঞ্জিনিয়ার|
engineering ইঞ্জিনিয়ারিং|enjoy এনজয়|enter এন্টার|entertainment এন্টারটেইনমেন্ট|entry এন্ট্রি|error এরর|event ইভেন্ট|
exact এক্সাক্ট|example এক্সাম্পল|excellent এক্সিলেন্ট|exchange এক্সচেঞ্জ|exercise এক্সারসাইজ|exist এক্সিস্ট|
experience এক্সপেরিয়েন্স|expert এক্সপার্ট|expire এক্সপায়ার|explain এক্সপ্লেইন|explore এক্সপ্লোর|export এক্সপোর্ট|
express এক্সপ্রেস|extra এক্সট্রা|factory ফ্যাক্টরি|fail ফেইল|family ফ্যামিলি|famous ফেমাস|fantastic ফ্যান্টাস্টিক|farm ফার্ম|
farmer ফার্মার|fashion ফ্যাশন|fast ফাস্ট|favorite ফেভারিট|favourite ফেভারিট|feature ফিচার|february ফেব্রুয়ারি|fee ফি|
feedback ফিডব্যাক|feel ফিল|feeling ফিলিং|female ফিমেল|festival ফেস্টিভ্যাল|field ফিল্ড|fight ফাইট|finance ফাইন্যান্স|fine ফাইন|
finish ফিনিশ|firefox ফায়ারফক্স|first ফার্স্ট|fish ফিশ|fit ফিট|fitness ফিটনেস|fix ফিক্স|flash ফ্ল্যাশ|flat ফ্ল্যাট|flight ফ্লাইট|
floor ফ্লোর|flower ফ্লাওয়ার|follow ফলো|follower ফলোয়ার|food ফুড|footage ফুটেজ|force ফোর্স|foreign ফরেন|forest ফরেস্ট|form ফর্ম|
format ফরম্যাট|forward ফরোয়ার্ড|foundation ফাউন্ডেশন|founder ফাউন্ডার|frame ফ্রেম|fresh ফ্রেশ|friday ফ্রাইডে|
friendship ফ্রেন্ডশিপ|front ফ্রন্ট|fruit ফ্রুট|function ফাংশন|fund ফান্ড|funny ফানি|furniture ফার্নিচার|future ফিউচার|
gallery গ্যালারি|gaming গেমিং|garage গ্যারেজ|garden গার্ডেন|general জেনারেল|gentleman জেন্টলম্যান|gift গিফট|girl গার্ল|
girlfriend গার্লফ্রেন্ড|github গিটহাব|glass গ্লাস|global গ্লোবাল|goal গোল|gold গোল্ড|golden গোল্ডেন|government গভর্নমেন্ট|
grade গ্রেড|graduate গ্র্যাজুয়েট|graduation গ্র্যাজুয়েশন|grammar গ্রামার|graphic গ্রাফিক|graphics গ্রাফিক্স|great গ্রেট|
green গ্রিন|ground গ্রাউন্ড|guarantee গ্যারান্টি|guard গার্ড|guest গেস্ট|guide গাইড|guideline গাইডলাইন|guitar গিটার|hacker হ্যাকার|
half হাফ|hall হল|handsome হ্যান্ডসাম|hard হার্ড|harvest হার্ভেস্ট|headline হেডলাইন|headphone হেডফোন|health হেলথ|heart হার্ট|
heavy হেভি|help হেল্প|helpline হেল্পলাইন|hero হিরো|high হাই|highlight হাইলাইট|highway হাইওয়ে|history হিস্ট্রি|hobby হবি|
holiday হলিডে|home হোম|homepage হোমপেজ|honest অনেস্ট|host হোস্ট|hostel হোস্টেল|hosting হোস্টিং|hot হট|hour আওয়ার|house হাউস|
human হিউম্যান|husband হাজব্যান্ড|icon আইকন|identity আইডেন্টিটি|illustrator ইলাস্ট্রেটর|image ইমেজ|import ইমপোর্ট|
important ইম্পর্ট্যান্ট|impossible ইম্পসিবল|include ইনক্লুড|income ইনকাম|index ইনডেক্স|india ইন্ডিয়া|indian ইন্ডিয়ান|
industry ইন্ডাস্ট্রি|influencer ইনফ্লুয়েন্সার|inform ইনফর্ম|information ইনফরমেশন|injection ইনজেকশন|input ইনপুট|insert ইনসার্ট|
inspector ইন্সপেক্টর|inspiration ইন্সপিরেশন|inspire ইন্সপায়ার|instant ইনস্ট্যান্ট|institute ইনস্টিটিউট|institution ইনস্টিটিউশন|
instruction ইনস্ট্রাকশন|insurance ইন্স্যুরেন্স|intelligent ইন্টেলিজেন্ট|interest ইন্টারেস্ট|interesting ইন্টারেস্টিং|
interface ইন্টারফেস|international ইন্টারন্যাশনাল|introduce ইন্ট্রোডিউস|introduction ইন্ট্রোডাকশন|invest ইনভেস্ট|
investment ইনভেস্টমেন্ট|invitation ইনভাইটেশন|invite ইনভাইট|invoice ইনভয়েস|issue ইস্যু|item আইটেম|jacket জ্যাকেট|january জানুয়ারি|
join জয়েন|joint জয়েন্ট|joke জোক|journalism জার্নালিজম|journalist জার্নালিস্ট|judge জাজ|juice জুস|july জুলাই|junior জুনিয়র|
justice জাস্টিস|key কি|kitchen কিচেন|knowledge নলেজ|label লেবেল|laboratory ল্যাবরেটরি|lady লেডি|landscape ল্যান্ডস্কেপ|
language ল্যাঙ্গুয়েজ|last লাস্ট|latest লেটেস্ট|lawyer লয়ার|layout লেআউট|leader লিডার|leadership লিডারশিপ|league লিগ|learn লার্ন|
leave লিভ|lecture লেকচার|legal লিগ্যাল|lesson লেসন|level লেভেল|library লাইব্রেরি|license লাইসেন্স|life লাইফ|lift লিফট|limit লিমিট|
limited লিমিটেড|line লাইন|liquid লিকুইড|list লিস্ট|listen লিসেন|load লোড|loading লোডিং|loan লোন|local লোকাল|location লোকেশন|
lock লক|login লগইন|logout লগআউট|love লাভ|lovely লাভলি|lover লাভার|luck লাক|lucky লাকি|lunch লাঞ্চ|machine মেশিন|magazine ম্যাগাজিন|
magic ম্যাজিক|maintain মেইনটেইন|maintenance মেইনটেন্যান্স|major মেজর|manage ম্যানেজ|management ম্যানেজমেন্ট|manual ম্যানুয়াল|
march মার্চ|mark মার্ক|marriage ম্যারেজ|married ম্যারিড|mask মাস্ক|master মাস্টার|material ম্যাটেরিয়াল|maximum ম্যাক্সিমাম|
media মিডিয়া|medical মেডিকেল|medium মিডিয়াম|member মেম্বার|membership মেম্বারশিপ|memory মেমোরি|mental মেন্টাল|mention মেনশন|
menu মেনু|metal মেটাল|meter মিটার|method মেথড|metro মেট্রো|microphone মাইক্রোফোন|middle মিডল|military মিলিটারি|million মিলিয়ন|
mind মাইন্ড|minimum মিনিমাম|minister মিনিস্টার|minor মাইনর|minus মাইনাস|miss মিস|missing মিসিং|mission মিশন|mistake মিসটেক|
mister মিস্টার|mode মোড|model মডেল|modern মডার্ন|module মডিউল|monday মানডে|money মানি|month মান্থ|motion মোশন|motivation মোটিভেশন|
motor মোটর|motorcycle মোটরসাইকেল|museum মিউজিয়াম|music মিউজিক|mystery মিস্ট্রি|national ন্যাশনাল|natural ন্যাচারাল|nature নেচার|
need নিড|negative নেগেটিভ|new নিউ|newspaper নিউজপেপার|next নেক্সট|normal নরমাল|note নোট|notebook নোটবুক|notes নোটস|notice নোটিশ|
notification নোটিফিকেশন|november নভেম্বর|october অক্টোবর|officer অফিসার|official অফিশিয়াল|offline অফলাইন|oil অয়েল|open ওপেন|
operation অপারেশন|operator অপারেটর|opinion ওপিনিয়ন|opportunity অপরচুনিটি|optical অপটিক্যাল|orange অরেঞ্জ|organic অর্গানিক|
organization অর্গানাইজেশন|original অরিজিনাল|output আউটপুট|outside আউটসাইড|owner ওনার|oxygen অক্সিজেন|pack প্যাক|package প্যাকেজ|
packet প্যাকেট|paint পেইন্ট|painting পেইন্টিং|panel প্যানেল|paper পেপার|parcel পার্সেল|parking পার্কিং|partner পার্টনার|
passport পাসপোর্ট|patient পেশেন্ট|pattern প্যাটার্ন|pause পজ|pencil পেন্সিল|percent পার্সেন্ট|percentage পার্সেন্টেজ|
perfect পারফেক্ট|performance পারফরম্যান্স|permanent পার্মানেন্ট|permission পারমিশন|person পারসন|personal পার্সোনাল|
personality পার্সোনালিটি|petrol পেট্রোল|pharmacy ফার্মেসি|photographer ফটোগ্রাফার|photography ফটোগ্রাফি|photoshop ফটোশপ|
physical ফিজিক্যাল|physics ফিজিক্স|piano পিয়ানো|picture পিকচার|pilot পাইলট|pixel পিক্সেল|pizza পিজ্জা|place প্লেস|plane প্লেন|
plaster প্লাস্টার|plastic প্লাস্টিক|plate প্লেট|platform প্ল্যাটফর্ম|play প্লে|playlist প্লেলিস্ট|plot প্লট|plus প্লাস|pocket পকেট|
podcast পডকাস্ট|point পয়েন্ট|policy পলিসি|polite পোলাইট|politics পলিটিক্স|pollution পলিউশন|popular পপুলার|portal পোর্টাল|
portfolio পোর্টফোলিও|portrait পোর্ট্রেট|position পজিশন|positive পজিটিভ|possible পসিবল|postcard পোস্টকার্ড|power পাওয়ার|
practical প্র্যাকটিক্যাল|practice প্র্যাকটিস|practise প্র্যাকটিস|prefer প্রেফার|premium প্রিমিয়াম|preparation প্রিপারেশন|
prepare প্রিপেয়ার|present প্রেজেন্ট|presentation প্রেজেন্টেশন|presenter প্রেজেন্টার|president প্রেসিডেন্ট|press প্রেস|
pressure প্রেসার|preview প্রিভিউ|previous প্রিভিয়াস|price প্রাইস|primary প্রাইমারি|principal প্রিন্সিপাল|priority প্রায়োরিটি|
privacy প্রাইভেসি|private প্রাইভেট|prize প্রাইজ|process প্রসেস|processor প্রসেসর|producer প্রডিউসার|production প্রোডাকশন|
profession প্রফেশন|professional প্রফেশনাল|professor প্রফেসর|profit প্রফিট|program প্রোগ্রাম|programmer প্রোগ্রামার|
programming প্রোগ্রামিং|progress প্রোগ্রেস|promise প্রমিস|promotion প্রমোশন|proof প্রুফ|property প্রপার্টি|proposal প্রপোজাল|
propose প্রপোজ|protection প্রটেকশন|protest প্রোটেস্ট|proud প্রাউড|provide প্রোভাইড|public পাবলিক|publish পাবলিশ|publisher পাবলিশার|
purchase পার্চেজ|purpose পারপাস|push পুশ|quality কোয়ালিটি|quantity কোয়ান্টিটি|quarter কোয়ার্টার|queen কুইন|question কোশ্চেন|
quick কুইক|quiz কুইজ|quote কোট|radio রেডিও|railway রেলওয়ে|range রেঞ্জ|rating রেটিং|reaction রিঅ্যাকশন|reading রিডিং|real রিয়েল|
reality রিয়েলিটি|really রিয়েলি|reason রিজন|receive রিসিভ|recent রিসেন্ট|recipe রেসিপি|recommend রিকমেন্ড|
recommendation রিকমেন্ডেশন|record রেকর্ড|recorder রেকর্ডার|recording রেকর্ডিং|recover রিকভার|recovery রিকভারি|refresh রিফ্রেশ|
refund রিফান্ড|register রেজিস্টার|registration রেজিস্ট্রেশন|regular রেগুলার|reject রিজেক্ট|relation রিলেশন|relationship রিলেশনশিপ|
relative রিলেটিভ|relax রিলাক্স|release রিলিজ|reminder রিমাইন্ডার|remote রিমোট|remove রিমুভ|rename রিনেম|rent রেন্ট|repair রিপেয়ার|
repeat রিপিট|replace রিপ্লেস|reply রিপ্লাই|request রিকোয়েস্ট|research রিসার্চ|reserve রিজার্ভ|reset রিসেট|resign রিজাইন|
resort রিসোর্ট|resource রিসোর্স|respect রেসপেক্ট|response রেসপন্স|responsibility রেসপনসিবিলিটি|rest রেস্ট|restart রিস্টার্ট|
restore রিস্টোর|review রিভিউ|revision রিভিশন|reward রিওয়ার্ড|right রাইট|ring রিং|ringtone রিংটোন|risk রিস্ক|robot রোবট|role রোল|
romantic রোমান্টিক|round রাউন্ড|route রুট|router রাউটার|safe সেফ|safety সেফটি|salary স্যালারি|sample স্যাম্পল|sandwich স্যান্ডউইচ|
satellite স্যাটেলাইট|satisfied স্যাটিসফাইড|saturday স্যাটারডে|scale স্কেল|scam স্ক্যাম|scan স্ক্যান|scanner স্ক্যানার|scene সিন|
schedule শিডিউল|scholarship স্কলারশিপ|scientist সায়েন্টিস্ট|scooter স্কুটার|score স্কোর|script স্ক্রিপ্ট|scroll স্ক্রল|
season সিজন|seat সিট|secret সিক্রেট|secretary সেক্রেটারি|section সেকশন|secure সিকিউর|security সিকিউরিটি|select সিলেক্ট|
selection সিলেকশন|selfie সেলফি|seller সেলার|semester সেমিস্টার|seminar সেমিনার|send সেন্ড|senior সিনিয়র|sensitive সেনসিটিভ|
september সেপ্টেম্বর|serial সিরিয়াল|series সিরিজ|serious সিরিয়াস|seriously সিরিয়াসলি|service সার্ভিস|session সেশন|shadow শ্যাডো|
shift শিফট|shirt শার্ট|shock শক|shoot শুট|shooting শুটিং|shop শপ|shopping শপিং|short শর্ট|shortcut শর্টকাট|show শো|shower শাওয়ার|
signal সিগন্যাল|signature সিগনেচার|silent সাইলেন্ট|silver সিলভার|similar সিমিলার|singer সিঙ্গার|single সিঙ্গেল|sister সিস্টার|
site সাইট|situation সিচুয়েশন|size সাইজ|skill স্কিল|skin স্কিন|skip স্কিপ|sleep স্লিপ|slide স্লাইড|slow স্লো|small স্মল|
smartphone স্মার্টফোন|smell স্মেল|smile স্মাইল|smooth স্মুথ|snack স্ন্যাক|social সোশ্যাল|society সোসাইটি|sofa সোফা|soft সফট|
solar সোলার|solid সলিড|song সং|source সোর্স|space স্পেস|speaker স্পিকার|special স্পেশাল|specialist স্পেশালিস্ট|specific স্পেসিফিক|
speech স্পিচ|speed স্পিড|spicy স্পাইসি|splash স্প্ল্যাশ|sponsor স্পন্সর|sport স্পোর্ট|sports স্পোর্টস|spot স্পট|spray স্প্রে|
square স্কয়ার|stadium স্টেডিয়াম|staff স্টাফ|stage স্টেজ|stamp স্ট্যাম্প|stand স্ট্যান্ড|standard স্ট্যান্ডার্ড|star স্টার|
start স্টার্ট|state স্টেট|statement স্টেটমেন্ট|steel স্টিল|step স্টেপ|sticker স্টিকার|stock স্টক|stop স্টপ|storage স্টোরেজ|
store স্টোর|story স্টোরি|strategy স্ট্র্যাটেজি|stream স্ট্রিম|street স্ট্রিট|stress স্ট্রেস|strong স্ট্রং|struggle স্ট্রাগল|
studio স্টুডিও|study স্টাডি|style স্টাইল|stylish স্টাইলিশ|subject সাবজেক্ট|submit সাবমিট|subscribe সাবস্ক্রাইব|
subscriber সাবস্ক্রাইবার|subscription সাবস্ক্রিপশন|success সাকসেস|successful সাকসেসফুল|sugar সুগার|suggest সাজেস্ট|
suggested সাজেস্টেড|suggester সাজেস্টার|suggestion সাজেশন|summary সামারি|summer সামার|sunday সানডে|super সুপার|supply সাপ্লাই|
support সাপোর্ট|supporter সাপোর্টার|sure শিওর|surprise সারপ্রাইজ|survey সার্ভে|suspend সাসপেন্ড|sweet সুইট|switch সুইচ|
symbol সিম্বল|sync সিঙ্ক|system সিস্টেম|table টেবিল|tablet ট্যাবলেট|tag ট্যাগ|talent ট্যালেন্ট|target টার্গেট|task টাস্ক|
taste টেস্ট|tax ট্যাক্স|taxi ট্যাক্সি|technical টেকনিক্যাল|technician টেকনিশিয়ান|technology টেকনোলজি|telephone টেলিফোন|
television টেলিভিশন|temperature টেম্পারেচার|temporary টেম্পোরারি|tender টেন্ডার|term টার্ম|test টেস্ট|tester টেস্টার|text টেক্সট|
theme থিম|theory থিওরি|therapy থেরাপি|thursday থার্সডে|timer টাইমার|timing টাইমিং|tips টিপস|tired টায়ার্ড|title টাইটেল|
toilet টয়লেট|toolbar টুলবার|topic টপিক|total টোটাল|touch টাচ|tour ট্যুর|tourist ট্যুরিস্ট|tournament টুর্নামেন্ট|towel তোয়ালে|
tower টাওয়ার|town টাউন|track ট্র্যাক|trade ট্রেড|traffic ট্রাফিক|trainer ট্রেইনার|training ট্রেনিং|transaction ট্রানজেকশন|
transfer ট্রান্সফার|translate ট্রান্সলেট|translation ট্রান্সলেশন|translator ট্রান্সলেটর|transport ট্রান্সপোর্ট|travel ট্রাভেল|
treatment ট্রিটমেন্ট|trend ট্রেন্ড|trending ট্রেন্ডিং|trial ট্রায়াল|trick ট্রিক|trophy ট্রফি|trouble ট্রাবল|truck ট্রাক|
trust ট্রাস্ট|try ট্রাই|tube টিউব|tuesday টিউসডে|tuition টিউশন|tutorial টিউটোরিয়াল|ultra আল্ট্রা|understand আন্ডারস্ট্যান্ড|
uniform ইউনিফর্ম|unique ইউনিক|unit ইউনিট|universal ইউনিভার্সাল|unlimited আনলিমিটেড|unlock আনলক|upgrade আপগ্রেড|urgent আর্জেন্ট|
user ইউজার|username ইউজারনেম|vacation ভ্যাকেশন|vaccine ভ্যাকসিন|valid ভ্যালিড|value ভ্যালু|vector ভেক্টর|verify ভেরিফাই|
version ভার্সন|vibration ভাইব্রেশন|viewer ভিউয়ার|village ভিলেজ|viral ভাইরাল|virus ভাইরাস|visa ভিসা|visit ভিজিট|visitor ভিজিটর|
vitamin ভিটামিন|volume ভলিউম|vote ভোট|voter ভোটার|waiter ওয়েটার|waiting ওয়েটিং|wallet ওয়ালেট|wallpaper ওয়ালপেপার|
warning ওয়ার্নিং|warranty ওয়ারেন্টি|watch ওয়াচ|water ওয়াটার|weather ওয়েদার|webcam ওয়েবক্যাম|wedding ওয়েডিং|
wednesday ওয়েডনেসডে|weekend উইকেন্ড|weekly উইকলি|weight ওয়েট|west ওয়েস্ট|white হোয়াইট|widget উইজেট|wife ওয়াইফ|window উইন্ডো|
windows উইন্ডোজ|winner উইনার|winter উইন্টার|wireless ওয়্যারলেস|woman ওম্যান|wonderful ওয়ান্ডারফুল|work ওয়ার্ক|worker ওয়ার্কার|
workshop ওয়ার্কশপ|world ওয়ার্ল্ড|worldcup ওয়ার্ল্ডকাপ|writer রাইটার|wrong রং|yellow ইয়েলো|zero জিরো|zone জোন|zoom জুম|
"""
}
