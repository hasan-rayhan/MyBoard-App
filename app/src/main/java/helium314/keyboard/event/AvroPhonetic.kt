// SPDX-License-Identifier: GPL-3.0-only

package helium314.keyboard.event

/**
 * Avro-style phonetic conversion from Latin to Bengali, e.g. "ami" -> "আমি".
 * Case matters for some letters: t/T = ত/ট, d/D = দ/ড, n/N = ন/ণ, r/R = র/ড়.
 *
 * The whole composing buffer is converted again after each key, so there is no state.
 * Bengali characters in the input (from resuming an existing word) are kept as they are.
 */
object AvroPhonetic {
    private const val HASANTA = "্"

    /** letters where upper case has its own meaning, all others are treated as lower case */
    private const val CASE_SENSITIVE = "OIUDGJNRSTYZ"

    private val consonants = mapOf(
        "kkh" to "ক্ষ", "kSh" to "ক্ষ", "gg" to "জ্ঞ", "jNG" to "জ্ঞ", "cch" to "চ্ছ", "chch" to "চ্ছ", "cchh" to "চ্ছ", "chh" to "ছ",
        "ngk" to "ঙ্ক", "ngkh" to "ঙ্খ", "nggh" to "ঙ্ঘ", "ngg" to "ঙ্গ", "nch" to "ঞ্ছ", "nc" to "ঞ্চ", "njh" to "ঞ্ঝ", "nj" to "ঞ্জ",
        "kh" to "খ", "gh" to "ঘ", "Ng" to "ঙ", "ch" to "ছ", "jh" to "ঝ", "NG" to "ঞ",
        "Th" to "ঠ", "Dh" to "ঢ", "th" to "থ", "dh" to "ধ", "ph" to "ফ", "bh" to "ভ",
        "sh" to "শ", "Sh" to "ষ", "Rh" to "ঢ়", "k" to "ক", "g" to "গ", "c" to "চ", "j" to "জ",
        "J" to "জ", "T" to "ট", "D" to "ড", "N" to "ণ", "t" to "ত", "d" to "দ", "n" to "ন",
        "p" to "প", "f" to "ফ", "b" to "ব", "v" to "ভ", "m" to "ম", "z" to "য", "r" to "র",
        "l" to "ল", "S" to "শ", "s" to "স", "h" to "হ", "R" to "ড়", "Y" to "য়", "x" to "ক্স",
        "G" to "গ", "q" to "ক",
    )

    /** independent form to vowel sign */
    private val vowels = mapOf(
        "rri" to ("ঋ" to "ৃ"), "OI" to ("ঐ" to "ৈ"), "OU" to ("ঔ" to "ৌ"), "oo" to ("উ" to "ু"),
        "ee" to ("ঈ" to "ী"), "a" to ("আ" to "া"), "aa" to ("আ" to "া"), "i" to ("ই" to "ি"), "I" to ("ঈ" to "ী"),
        "u" to ("উ" to "ু"), "U" to ("ঊ" to "ূ"), "e" to ("এ" to "ে"), "O" to ("ও" to "ো"),
    )

    /** pairs that are joined without the user asking for it; other pairs stay apart */
    private val joined: Set<String> = buildSet {
        fun add(first: String, seconds: String) = seconds.split(' ').forEach { add("$first$it") }
        add("ক", "ক ট ত ম ল স"); add("ক্ষ", "ণ ম"); add("গ", "ধ ন ম ল"); add("ঘ", "ন")
        add("ঙ", "ক খ গ ঘ ম"); add("চ", "চ ছ"); add("জ", "জ ঝ"); add("ট", "ট ম"); add("ড", "ড")
        add("ণ", "ট ঠ ড ঢ ণ ম"); add("ত", "ত থ ন ম"); add("দ", "দ ধ ভ ম"); add("ধ", "ন ম")
        add("ন", "ত থ দ ধ ন ম স ট ড"); add("প", "ট ত ন প ল স"); add("ফ", "ল ট"); add("ব", "জ দ ধ ব ল")
        add("ভ", "ল"); add("ম", "ন প ফ ব ভ ম ল"); add("ল", "ক গ ট ড প ব ম ল ফ"); add("শ", "চ ছ ন ম ল")
        add("ষ", "ক ট ঠ ণ প ফ ম"); add("স", "ক খ ট ত থ ন প ফ ম ল স"); add("হ", "ণ ন ম ল")
    }

    private enum class Previous { NONE, CONSONANT, VOWEL }

    fun convert(input: String): String {
        if (input == "o" || input == "O") return "ও" // on its own it's a word, অ is in the suggestions
        val text = buildString { input.forEach { append(normalizeCase(it)) } }
        val out = StringBuilder()
        var previous = Previous.NONE
        var lastConsonant = "" // the last consonant or conjunct, "" if it must not be joined
        var i = 0

        fun consonant(bengali: String) {
            val last = lastConsonant.substringAfterLast(HASANTA)
            if (previous == Previous.CONSONANT && lastConsonant.isNotEmpty()
                && ("$last$bengali" in joined || "$lastConsonant$bengali" in joined || (bengali == "র" && last !in NO_RA_PHALA)))
                out.append(HASANTA)
            out.append(bengali)
            lastConsonant = bengali
            previous = Previous.CONSONANT
        }

        while (i < text.length) {
            fun at(s: String) = text.startsWith(s, i)
            val c = text[i]

            // explicit signs
            if (at("t``")) { out.append("ৎ"); i += 3; previous = Previous.VOWEL; continue }
            if (at(",,")) { out.append(HASANTA); i += 2; previous = Previous.CONSONANT; lastConsonant = ""; continue }
            if (c == '`') { i++; lastConsonant = ""; if (previous == Previous.VOWEL) previous = Previous.NONE; continue }
            if (c == '^') { out.append("ঁ"); i++; continue }

            // reph: "rr" before a consonant, e.g. "dhorrmo" -> ধর্ম
            if (at("rr") && !at("rri") && i + 2 < text.length && isConsonantStart(text, i + 2)) {
                out.append("র").append(HASANTA)
                i += 2
                previous = Previous.CONSONANT
                lastConsonant = ""
                continue
            }

            // aroo -> আরও, but joota -> জুতা
            if (at("oo") && i + 2 == text.length && previous == Previous.CONSONANT) {
                out.append("ও")
                break
            }

            val vowelKey = longestKey(vowels, text, i)
            if (vowelKey != null) {
                val (letter, sign) = vowels.getValue(vowelKey)
                if (previous == Previous.CONSONANT) out.append(sign)
                else if (vowelKey[0] == 'a' && previous == Previous.VOWEL) out.append("য়া")
                else out.append(letter)
                previous = Previous.VOWEL
                i += vowelKey.length
                continue
            }

            when (c) {
                'o' -> { // inherent vowel after consonants
                    if (previous == Previous.NONE) out.append("অ")
                    else if (previous == Previous.VOWEL) out.append("ও")
                    previous = Previous.VOWEL
                    i++
                    continue
                }
                'y', 'Z' -> {
                    if (previous == Previous.CONSONANT) {
                        // zero width joiner keeps র্য as in র‍্যাব
                        if (lastConsonant == "র") out.append('\u200D')
                        out.append(HASANTA).append("য")
                    } else {
                        if (previous == Previous.NONE) out.append("ই")
                        out.append("য়")
                    }
                    previous = Previous.CONSONANT
                    lastConsonant = ""
                    i++
                    continue
                }
                'w' -> {
                    if (previous == Previous.CONSONANT) {
                        out.append(HASANTA).append("ব")
                        lastConsonant = ""
                    } else {
                        out.append("ও")
                        previous = Previous.VOWEL
                    }
                    i++
                    continue
                }
            }

            val key = longestKey(consonants, text, i)
            // "ng" is ং, unless it belongs to ngk or ngg
            if (at("ng") && (key == null || key.length < 3)) {
                out.append("ং")
                previous = Previous.CONSONANT
                lastConsonant = ""
                i += 2
                continue
            }
            if (key != null) {
                consonant(consonants.getValue(key))
                i += key.length
                continue
            }

            // anything else, including Bengali text
            out.append(c)
            when (c) {
                in 'ক'..'হ', '\u09DC', '\u09DD', '\u09DF' -> { previous = Previous.CONSONANT; lastConsonant = "" }
                in 'অ'..'ঔ', in 'া'..'ৌ' -> { previous = Previous.VOWEL }
                '্' -> { previous = Previous.CONSONANT; lastConsonant = "" }
                '\u09BC', '\u0981' -> Unit // nukta and chandrabindu
                else -> { previous = Previous.NONE; lastConsonant = "" }
            }
            i++
        }
        return out.toString()
    }

    /** consonants that don't take র-ফলা */
    private val NO_RA_PHALA = setOf("র", "ড়", "ঢ়", "য়", "ঙ", "ঞ", "ণ", "ল", "")

    private fun normalizeCase(c: Char) = if (c in 'A'..'Z' && c !in CASE_SENSITIVE) c.lowercaseChar() else c

    private fun isConsonantStart(text: String, index: Int) = longestKey(consonants, text, index) != null || text[index] == 'y'

    private fun longestKey(map: Map<String, *>, text: String, index: Int): String? {
        for (length in minOf(4, text.length - index) downTo 1) {
            val key = text.substring(index, index + length)
            if (key in map) return key
        }
        return null
    }
}
