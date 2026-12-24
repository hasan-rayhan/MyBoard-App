// SPDX-License-Identifier: GPL-3.0-only

package helium314.keyboard.event

import java.io.InputStream

/**
 * Finds Bengali words that sound like what was typed: [AvroPhonetic] turns "apni" into আপ্নি, this finds আপনি.
 *
 * The data has one line per [skeleton], sorted by UTF-8 bytes: skeleton, tab, then space separated words,
 * each followed by two digits for frequency. It is searched as raw bytes to keep loading fast and memory use low.
 */
class PhoneticDictionary(private val data: ByteArray) {

    /**
     * Words that sound like [converted], best first. May contain [converted] itself.
     * [latin] is what was typed, it helps to decide whether ো is wanted at the end.
     */
    fun find(converted: String, latin: String? = null): List<String> {
        if (latin == null) return findWhole(converted, null)
        findLetter(converted, latin)?.let { return it }
        val withO = withFinalO(latin)
        if (withO.isNotEmpty()) return withO
        val found = findWhole(converted, latin)
        if (found.isEmpty()) return (withVerbEnding(latin, MIN_STEM_FREQUENCY) ?: withEnding(latin))?.let { listOf(it) }
            ?: (if (latin.length < 5) emptyList() else similarLoanWord(converted))
                .ifEmpty { listOfNotNull(withEnding(latin, similarStem = true)) }
        // bhulta is ভুলটা, and not the hardly used ভুলতা
        val first = found.first()
        val frequency = frequencyOf(first)
        if (frequency == null || EverydayWords.find(latin, false) != null) return found
        val better = withEnding(latin, frequency + MUCH_MORE_FREQUENT)
            ?: withVerbEnding(latin, frequency + VERB_MORE_FREQUENT)
            ?: return found
        return listOf(better) + (found - better)
    }

    /** o is ও, other single letters stay as they are. A consonant with o is not used alone, so so is সো. */
    private fun findLetter(converted: String, latin: String): List<String>? {
        if (latin == "o" || latin == "O") return listOf("ও", "অ")
        if (latin == "R") return listOf(converted) // ড়, only r is আর
        val isConsonant = converted.length == 1 && converted[0] in 'ক'..'হ'
        val first = when {
            latin.length == 1 && (isConsonant || converted.length == 1) && EverydayWords.find(latin, false) == null -> converted
            latin.length > 1 && isConsonant && latin.last() == 'o' -> converted + "ো"
            else -> return null
        }
        return listOf(first) + (findWhole(converted, latin) - first)
    }

    /** aro is আরো, and one more o makes it আরও (or আরোও) */
    private fun withFinalO(latin: String): List<String> {
        val lower = latin.lowercase()
        if (lower.length < 3 || !lower.endsWith("oo")) return emptyList()
        val typed = latin.dropLast(1)
        val base = find(AvroPhonetic.convert(typed), typed).firstOrNull() ?: AvroPhonetic.convert(typed)
        if (base.endsWith('ও')) return listOf(base) // ektao already is একটাও
        val short = base.removeSuffix("ো") + "ও"
        return listOf(short, base + "ও").distinct().sortedByDescending { frequencyOf(it) ?: if (it == short) 0 else 1 }
    }

    /** porbona is পড়বো and না, porteo is পড়তে and ও. The usual verb is better than a hardly used word with the same sound. */
    private fun withVerbEnding(latin: String, minFrequency: Int): String? {
        val (stemLatin, ending) = verbWithParticle.matchEntire(latin.lowercase())?.groupValues?.drop(1)?.filter { it.isNotEmpty() } ?: return null
        val stem = findWhole(AvroPhonetic.convert(stemLatin), stemLatin).firstOrNull() ?: return null
        if ((frequencyOf(stem) ?: return null) < minFrequency) return null
        return stem + when (ending) { "na" -> "না"; "o" -> "ও"; else -> "ই" }
    }

    /** Whether exactly this word is in the data, and not e.g. put together from word and ending. */
    fun isKnown(word: String) = frequencyOf(word) != null

    private fun frequencyOf(word: String) = wordsFor(word).firstOrNull { it.first == word }?.second

    /**
     * There are too many words with endings to have them all in the data, so duitatei is found as দুই and টাতেই.
     * With [minFrequency] only for such words in front of টা, টি or গুলো. Without this it's written letter by letter, with the wrong ত: দুইতাতেই.
     */
    private fun withEnding(latin: String, minFrequency: Int? = null, similarStem: Boolean = false): String? {
        val lower = latin.lowercase()
        var best: String? = null
        var bestScore = -100f
        for ((typed, written) in endings) {
            if (!lower.endsWith(typed)) continue
            val isPlain = written[0] !in "টগ"
            if (isPlain && minFrequency != null) continue
            // capital letters matter for Avro (T is ট), so don't use lower here
            val stemLatin = latin.dropLast(typed.length)
            if (!isPlain && (minFrequency == null || stemLatin.length > 1)) shortStems[stemLatin.lowercase()]?.let { return it + written }
            if (stemLatin.length < (if (minFrequency == null) 2 else 3) || stemLatin.none { it.lowercaseChar() in "aeiouwy" }) continue
            val converted = AvroPhonetic.convert(stemLatin)
            val usual = findWhole(converted, stemLatin).firstOrNull()
            val stem = usual ?: (if (!similarStem || stemLatin.length < 5) null else similarLoanWord(converted).firstOrNull()) ?: continue
            val afterVowel = stem.last() !in 'ক'..'হ' && stem.last() != NUKTA && stem.last() != 'ৎ' || stem.endsWith("য$NUKTA")
            val isEveryday = usual == null || EverydayWords.find(stemLatin, false) == stem
            // websiter is website and r, but still ওয়েবসাইটের
            val ending = if (written[0] == 'র' && !afterVowel && isEveryday) "ে$written" else written
            // ে and ের only fit after consonants, র only after vowels
            if (ending[0] == 'ে' && afterVowel || ending[0] == 'র' && !afterVowel) continue
            val frequency = if (isEveryday) null else frequencyOf(stem)
            if ((frequency ?: COMMON_FREQUENCY) < (minFrequency ?: MIN_STEM_FREQUENCY)) continue
            // without টা there is less to recognize the ending, so the word needs to be close to what was typed (names stay as they are)
            val distance = if (frequency == null) 0f else distance(converted, stem) // null: from EverydayWords
            if (isPlain && distance > MAX_PLAIN_DISTANCE) continue
            val score = (frequency ?: COMMON_FREQUENCY) / 10f - distance - (if (!isPlain) 0f else if (distance > 0f) PLAIN_ENDING_PENALTY else -EXACT_BONUS) // khatar is খাতার, not খাটার
            if (score > bestScore) { bestScore = score; best = stem + ending }
        }
        return best
    }

    private fun findWhole(converted: String, latin: String?): List<String> {
        val scores = HashMap<String, Float>()
        val hasDoubleL = latin != null && "ll" in latin.lowercase() // khellam is খেললাম, not খেলাম
        val endsWithO = latin?.lowercase()?.let { it.length > 2 && it.endsWith('o') && it[it.length - 2] !in "aeiouw" }
        otherReadings(converted).forEach { (reading, penalty) ->
            for ((word, frequency) in wordsFor(reading)) {
                var score = frequency / 10f - DISTANCE_WEIGHT * distance(reading, word) - penalty
                if (endsWithO != null && word.endsWith('ো')) score += if (endsWithO) FINAL_O_BONUS else -FINAL_O_BONUS
                if (hasDoubleL && word.count { it == 'ল' } < 2) score -= DOUBLE_L_PENALTY
                if (score > (scores[word] ?: -100f)) scores[word] = score
            }
        }
        val best = scores.entries.filter { it.key[0] !in '\u09BE'..'\u09CC' && !it.key.startsWith("য$NUKTA") }.sortedByDescending { it.value }.map { it.key }
        if (latin == null) return best
        val usual = EverydayWords.find(latin, best.isEmpty())
        if (usual != null) return listOf(usual) + (best - usual)
        val possible = EverydayWords.findPossible(latin) ?: return best
        // visible in the strip, unless there are two likely words. Then it's with the other suggestions.
        val hasVowel = latin.any { it.lowercaseChar() in "aeiou" }
        val position = if (!hasVowel || latin.length < 4 && (best.size < 2 || scores.getValue(best[1]) < LIKELY_SCORE )) 1 else 3
        return (best.ifEmpty { listOf(converted) }.toMutableList()).apply { add(minOf(position, size), possible) }
    }

    /** a and e are easily mixed up in English words: menejar, kastamar, jernalist */
    private fun similarLoanWord(converted: String): List<String> =
        loanWordsWithoutVowels[rough(skeleton(converted))].orEmpty().map { it to distance(converted, it) }
            .filter { it.second < MAX_LOAN_WORD_DISTANCE }.sortedBy { it.second }.map { it.first }

    /**
     * Many people don't write exactly by sound: s for ছ (korso), a for এ (akta), i for য় (somoi), and g, k or t for ঘ, খ or ঠ.
     * Returns [converted] and what else may be meant, with a penalty.
     */
    private fun otherReadings(converted: String): List<Pair<String, Float>> {
        val readings = LinkedHashMap<String, Float>()
        readings[converted] = 0f
        fun add(penalty: Float, change: (String) -> List<String>) {
            for ((reading, soFar) in readings.toList())
                for (new in change(reading))
                    if (readings.size < MAX_READINGS && new !in readings) readings[new] = soFar + penalty
        }
        fun replaceEach(s: String, from: String, to: String): List<String> {
            val found = Regex.fromLiteral(from).findAll(s).map { it.range.first }.toList()
            return found.map { s.replaceRange(it, it + from.length, to) } + if (found.size > 1) listOf(s.replace(from, to)) else emptyList()
        }
        add(0.2f) { replaceEach(it, "স${HASANTA}স", "চ${HASANTA}ছ") }
        add(0.2f) { replaceEach(it, "দ${HASANTA}ধ", "ধ") + replaceEach(it, "ত${HASANTA}থ", "থ") } // moddhe, mittha
        add(0.3f) { replaceEach(it, "রজ", "র${HASANTA}য") + it.replace(kshBeforeVowel, "ক${HASANTA}ষ") } // porjonto, poriksha
        add(0.5f) { s -> listOf("বেব", "ব${HASANTA}যাব", "বাব").firstOrNull { s.startsWith(it) && s.length > it.length + 1 }
            ?.let { listOf("ব${HASANTA}যব" + s.removePrefix(it)) } ?: emptyList() } // bebohar, babsa
        add(0.55f) { replaceEach(it, "স", "ছ") }
        add(0.9f) { replaceEach(it, "ছ", "স") }
        add(0.9f) { if (it.length > 2 && it[0] == 'আ') listOf("এ" + it.drop(1)) else emptyList() }
        add(0.4f) { if (it.length > 1 && it[0] == 'অ') listOf("ও" + it.drop(1)) else emptyList() }
        add(0.6f) { if (it.length > 1 && it.endsWith('ই')) listOf(it.dropLast(1) + "য$NUKTA") else emptyList() }
        add(0.5f) { if (it.length > 2 && it.endsWith("াএ")) listOf(it.dropLast(1) + "য$NUKTA") else emptyList() }
        add(0.6f) { if (it.length > 2 && it.endsWith("য$NUKTA")) listOf(it.dropLast(2) + "ই") else emptyList() }
        add(0.6f) { if (it.endsWith("য$NUKTAা")) listOf(it.dropLast(3) + "ওয$NUKTAা") else emptyList() }
        add(1f) { if (it.length > 3) replaceEach(it.drop(1), "ফ", "পহ").map { end -> it[0] + end } else emptyList() } // uphar
        add(1.3f) { if (it.length > 3 && it[0] == 'আ') listOf("অ" + it.drop(1)) else emptyList() } // athocho
        add(if (converted.startsWith('ত')) 1.9f else 1.4f) { s -> unaspirated[s.firstOrNull()]?.let { listOf(it + s.drop(1)) } ?: emptyList() }
        add(1.4f) { if (it.length > 3 && it[1] == 'ু') listOf(it[0] + "ো" + it.drop(2)) else emptyList() }
        return readings.toList()
    }

    /** Whether exactly this word is used often. */
    fun isCommon(word: String) = wordsFor(word).any { it.first == word && it.second >= COMMON_FREQUENCY }

    private fun wordsFor(converted: String): List<Pair<String, Int>> {
        val skeleton = skeleton(converted)
        if (skeleton.isEmpty()) return emptyList()
        val inData = wordsInData(skeleton)
        val loanWords = loanWordsBySound[skeleton] ?: return inData
        return inData + loanWords.filter { word -> inData.none { it.first == word } }.map { it to LOAN_WORD_FREQUENCY }
    }

    private fun wordsInData(skeleton: String): List<Pair<String, Int>> {
        val key = (skeleton + "\t").toByteArray()
        val start = lowerBound(key)
        if (!startsWith(start, key)) return emptyList()
        return parse(start + key.size, lineEnd(start))
    }

    /** The most frequent words starting with the skeleton of [converted], for unfinished words. */
    fun complete(converted: String, limit: Int): List<String> =
        completeReading(converted, limit).ifEmpty {
            otherReadings(converted).drop(1).firstNotNullOfOrNull { (reading, _) -> completeReading(reading, limit).ifEmpty { null } }.orEmpty()
        }

    private fun completeReading(converted: String, limit: Int): List<String> {
        val skeleton = skeleton(converted)
        if (skeleton.length < 3) return emptyList()
        val key = skeleton.toByteArray()
        var position = lowerBound(key)
        val found = ArrayList<Pair<String, Int>>()
        var lines = 0
        while (lines++ < MAX_COMPLETION_LINES && startsWith(position, key)) {
            val end = lineEnd(position)
            var tab = position
            while (data[tab] != TAB) tab++
            if (tab - position > key.size) found.addAll(parse(tab + 1, end))
            position = end + 1
        }
        return found.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    private fun parse(start: Int, end: Int): List<Pair<String, Int>> =
        String(data, start, end - start, Charsets.UTF_8).split(' ').map { it.dropLast(2) to it.takeLast(2).toInt() }

    private fun lineEnd(start: Int): Int {
        var i = start
        while (i < data.size && data[i] != NEWLINE) i++
        return i
    }

    private fun startsWith(position: Int, key: ByteArray) =
        position + key.size <= data.size && key.indices.all { data[position + it] == key[it] }

    /** start of the first line that is not less than [key] */
    private fun lowerBound(key: ByteArray): Int {
        var low = 0
        var high = data.size
        while (low < high) {
            val middle = (low + high) / 2
            var line = middle
            while (line > low && data[line - 1] != NEWLINE) line--
            if (compare(line, key) < 0) low = minOf(lineEnd(line) + 1, data.size)
            else high = line
        }
        return low
    }

    private fun compare(position: Int, key: ByteArray): Int {
        for (i in key.indices) {
            if (position + i >= data.size) return -1
            val difference = (data[position + i].toInt() and 0xff) - (key[i].toInt() and 0xff)
            if (difference != 0) return difference
        }
        return 0
    }

    companion object {
        const val ASSET = "bn_phonetic.txt"
        private const val TAB = '\t'.code.toByte()
        private const val NEWLINE = '\n'.code.toByte()
        private const val MAX_COMPLETION_LINES = 3000
        private const val DISTANCE_WEIGHT = 1.3f
        private const val COMMON_FREQUENCY = 40
        private const val FINAL_O_BONUS = 0.65f
        private const val LIKELY_SCORE = 3.2f
        private const val MAX_READINGS = 40
        private const val LOAN_WORD_FREQUENCY = 33

        private const val MAX_LOAN_WORD_DISTANCE = 5.5f
        private val openVowels = Regex("[ােআএঅওY]+")
        private fun rough(skeleton: String) = skeleton.replace("িউ", "ু").replace(openVowels, "")
        private val loanWordsWithoutVowels by lazy { loanWordsBySound.values.flatten().filter { rough(skeleton(it)).length > 3 }.groupBy { rough(skeleton(it)) } }

        /** so sajest is found as সাজেস্ট, even if it's not in the data */
        private val loanWordsBySound by lazy { (LoanWords.all + EverydayWords.all).filter { ' ' !in it }.distinct().groupBy { skeleton(it) } }
        private const val MUCH_MORE_FREQUENT = 30
        private const val VERB_MORE_FREQUENT = 8
        private const val DOUBLE_L_PENALTY = 1.5f
        private const val EXACT_BONUS = 0.5f
        private const val MAX_PLAIN_DISTANCE = 1.5f
        private const val MIN_STEM_FREQUENCY = 15
        private const val PLAIN_ENDING_PENALTY = 1f

        private val verbWithParticle = Regex("(.{2,}b[oe])(na)|(.{2,}[tl]e)([oi])")
        private val kshBeforeVowel = Regex("কশ(?=[া-ৌ])")

        /** in front of টা, too short to find them by sound */
        private val shortStems = mapOf("e" to "এ", "o" to "ও", "je" to "যে", "se" to "সে", "she" to "সে", "ei" to "এই", "oi" to "ওই", "sei" to "সেই",
            "koy" to "কয়", "baro" to "বারো", "boro" to "বড়", "choto" to "ছোট")

        /** typed ending to written ending: "tatei" to টাতেই */
        private val endings: List<Pair<String, String>> = buildList {
            val classifiers = listOf("ta" to "টা", "ti" to "টি", "tuku" to "টুকু", "gulo" to "গুলো", "gula" to "গুলা", "guli" to "গুলি")
            val cases = listOf("" to "", "r" to "র", "ke" to "কে", "te" to "তে")
            val particles = listOf("" to "", "i" to "ই", "o" to "ও")
            for ((c, classifier) in classifiers) for ((k, case) in cases) for ((p, particle) in particles) add(c + k + p to classifier + case + particle)
            for (p in listOf("y" to "", "yi" to "ই", "yo" to "ও")) add("ta" + p.first to "টায়" + p.second)
            val plain = listOf("r" to "র", "er" to "ের", "e" to "ে", "ke" to "কে", "te" to "তে", "na" to "না", "ni" to "নি", "der" to "দের", "derke" to "দেরকে", "to" to "তো",
                "lam" to "লাম", "le" to "লে", "len" to "লেন", "bo" to "বো", "bona" to "বোনা", "be" to "বে", "ben" to "বেন", "techi" to "তেছি", "tesi" to "তেছি",
                "teche" to "তেছে", "tese" to "তেছে", "techen" to "তেছেন", "tesen" to "তেছেন", "techilam" to "তেছিলাম", "tesilam" to "তেছিলাম")
            for ((k, case) in plain) for ((p, particle) in particles) add(k + p to case + particle)
            add("i" to "ই")
            add("o" to "ও")
        }

        private val unaspirated = mapOf('ক' to "খ", 'গ' to "ঘ", 'ট' to "ঠ", 'ত' to "থ", 'দ' to "ধ", 'ব' to "ভ", 'প' to "ফ", 'জ' to "ঝ")

        @Volatile private var instance: PhoneticDictionary? = null

        /** Loads on first use. [open] provides the content of [ASSET]. */
        @JvmStatic
        fun get(open: () -> InputStream): PhoneticDictionary? {
            instance?.let { return it }
            return synchronized(this) {
                instance ?: runCatching { PhoneticDictionary(open().use { it.readBytes() }) }.getOrNull()?.also { instance = it }
            }
        }

        private const val HASANTA = '\u09CD'
        private const val NUKTA = '\u09BC'

        // letters that are easily mixed up when typing by sound, mapped to a common one
        private val same = mapOf(
            'ণ' to 'ন', 'ঞ' to 'ন', 'ঙ' to 'ং', 'শ' to 'স', 'ষ' to 'স', 'য' to 'জ', 'ৎ' to 'ত',
            'ী' to 'ি', 'ঈ' to 'ই', 'ূ' to 'ু', 'ঊ' to 'উ',
            '\u09DC' to 'র', '\u09DD' to 'র',
            'ট' to 'ত', 'ঠ' to 'থ', 'ড' to 'দ', 'ঢ' to 'ধ', 'ছ' to 'চ',
        )
        private const val HARD_SWITCH = "টঠডঢছ" // sound different, so cost more than e.g. ন and ণ

        private val silentB = Regex("(?<![রমলব])${HASANTA}ব") // স্বাধীন, but not নির্বাচন

        /** Spelling reduced to the sound. Words typed in different ways should give the same result. */
        fun skeleton(word: String): String {
            val s = word.replace("\u200D", "").replace("\u200C", "")
                .replace("\u09DC", "র").replace("\u09DD", "র").replace("\u09DF", "Y") // precomposed forms
                .replace("ড$NUKTA", "র").replace("ঢ$NUKTA", "র").replace("য$NUKTA", "Y")
                .replace("ক${HASANTA}ষ", "খ").replace("জ${HASANTA}ঞ", "গ")
                .replace("${HASANTA}য", "").replace(silentB, "")
                .replace("ঋ", "রি").replace("ৃ", "রি")
                .replace("ঐ", "অই").replace("ৈ", "ই").replace("ঔ", "অউ").replace("ৌ", "উ")
                .replace("ওY", "ও").replace("Yে", "এ")
            val out = StringBuilder()
            for (c in s) {
                if (c == HASANTA || c == NUKTA || c == 'ো' || c == 'ঃ' || c == 'ঁ') continue
                val folded = same[c] ?: c
                if (out.isNotEmpty() && out.last() == folded) continue // doubled letters
                if (folded == 'গ' && out.isNotEmpty() && out.last() == 'ং') continue
                if (folded == 'খ' && out.isNotEmpty() && out.last() == 'ক') out.setLength(out.length - 1)
                out.append(folded)
            }
            return out.toString()
        }

        /** ড়, ঢ় and য় as a single character each */
        private fun String.withSingleLetters() = if (NUKTA !in this) this
            else replace("ড$NUKTA", "\u09DC").replace("ঢ$NUKTA", "\u09DD").replace("য$NUKTA", "\u09DF")

        private fun editCost(c: Char) = when (c) {
            'ো' -> 0.2f
            HASANTA, 'ঃ', 'ঁ', '\u200D' -> 0.4f
            else -> 1f
        }

        private fun switchCost(a: Char, b: Char) = when {
            a == b -> 0f
            (same[a] ?: a) != (same[b] ?: b) -> 1.5f
            a in HARD_SWITCH || b in HARD_SWITCH -> 1f
            else -> 0.4f
        }

        /** weighted edit distance */
        private fun distance(a: String, b: String): Float {
            val a = a.withSingleLetters()
            val b = b.withSingleLetters()
            var previous = FloatArray(b.length + 1)
            for (j in b.indices) previous[j + 1] = previous[j] + editCost(b[j])
            for (ca in a) {
                val current = FloatArray(b.length + 1)
                current[0] = previous[0] + editCost(ca)
                for (j in b.indices)
                    current[j + 1] = minOf(previous[j + 1] + editCost(ca), current[j] + editCost(b[j]), previous[j] + switchCost(ca, b[j]))
                previous = current
            }
            return previous[b.length]
        }
    }
}
