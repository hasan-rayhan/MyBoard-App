// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.event.AvroPhonetic
import helium314.keyboard.event.PhoneticDictionary
import java.io.File
import java.text.Normalizer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhoneticDictionaryTest {
    private val dictionary = PhoneticDictionary(File("src/main/assets/${PhoneticDictionary.ASSET}").readBytes())

    @Test fun usualSpelling() = mapOf(
        "apni" to "আপনি", "jao" to "যাও", "bhalo" to "ভালো", "shomoy" to "সময়", "somossa" to "সমস্যা",
        "sadhinota" to "স্বাধীনতা", "nirbachon" to "নির্বাচন", "ponchogor" to "পঞ্চগড়", "thik" to "ঠিক", "ami" to "আমি",
    ).forEach { (typed, expected) -> assertEquals(expected, dictionary.find(AvroPhonetic.convert(typed)).firstOrNull(), typed) }

    @Test fun everydaySpelling() = mapOf(
        "niyecho" to "নিয়েছো", "niyeso" to "নিয়েছো", "nieso" to "নিয়েছো", "giyecho" to "গিয়েছো", "korcho" to "করছো", "korso" to "করছো",
        "kortesi" to "করতেছি", "jassi" to "যাচ্ছি", "jasse" to "যাচ্ছে", "kisu" to "কিছু", "akta" to "একটা", "akhon" to "এখন", "bari" to "বাড়ি",
        "somoi" to "সময়", "songkhya" to "সংখ্যা", "oder" to "ওদের", "tmi" to "তুমি", "keno" to "কেন", "koto" to "কত", "valo" to "ভালো",
        "jonno" to "জন্য", "amar" to "আমার", "sundor" to "সুন্দর", "achhe" to "আছে", "kaaj" to "কাজ",
    ).forEach { (typed, expected) ->
        val found = dictionary.find(AvroPhonetic.convert(typed), typed).firstOrNull()
        assertEquals(Normalizer.normalize(expected, Normalizer.Form.NFC), Normalizer.normalize(found.orEmpty(), Normalizer.Form.NFC), typed)
    }

    @Test fun abbreviationsAndEnglishWords() = mapOf(
        "ui" to "ইউআই", "OIC" to "ওআইসি", "oic" to "ওআইসি", "OICr" to "ওআইসির", "PDFer" to "পিডিএফের", "NTVte" to "এনটিভিতে", "bcs" to "বিসিএস",
        "software" to "সফটওয়্যার", "website" to "ওয়েবসাইট", "OIkko" to "ঐক্য", "am" to "আম", "lg" to "এলজি", "kg" to "কেজি", "hp" to "এইচপি", "tk" to "টাকা", "ram" to "রাম", "kothae" to "কোথায়",
    ).forEach { (typed, expected) ->
        val found = dictionary.find(AvroPhonetic.convert(typed), typed).firstOrNull()
        assertEquals(Normalizer.normalize(expected, Normalizer.Form.NFC), Normalizer.normalize(found.orEmpty(), Normalizer.Form.NFC), typed)
    }

    @Test fun shortWordsLetterByLetter() {
        assertEquals("আইএমই", dictionary.find(AvroPhonetic.convert("ime"), "ime").first())
        assertTrue("ইপিকিউ" in dictionary.find(AvroPhonetic.convert("epq"), "epq")) // not in any list
        assertEquals("আমি", dictionary.find(AvroPhonetic.convert("ami"), "ami").first())
    }

    @Test fun wordsWithEndings() = mapOf(
        "duitatei" to "দুইটাতেই", "duita" to "দুইটা", "tintai" to "তিনটাই", "ektatei" to "একটাতেই", "boitar" to "বইটার", "khobortate" to "খবরটাতে",
        "baritatei" to "বাড়িটাতেই", "manushgulor" to "মানুষগুলোর", "gramtite" to "গ্রামটিতে", "bhulta" to "ভুলটা", "mobiletar" to "মোবাইলটার",
        "rastatei" to "রাস্তাতেই", "khatar" to "খাতার", "debiganje" to "দেবীগঞ্জে", "mata" to "মাতা", "sotota" to "সততা", "kobita" to "কবিতা",
    ).forEach { (typed, expected) ->
        val found = dictionary.find(AvroPhonetic.convert(typed), typed).firstOrNull()
        assertEquals(Normalizer.normalize(expected, Normalizer.Form.NFC), Normalizer.normalize(found.orEmpty(), Normalizer.Form.NFC), typed)
    }

    @Test fun oneMoreO() {
        mapOf("aro" to "আরো", "aroo" to "আরও", "ajoo" to "আজও", "ekhono" to "এখনো", "ekhonoo" to "এখনও", "kokhonoo" to "কখনও", "hoo" to "হও",
            "bhaloo" to "ভালোও", "ektaoo" to "একটাও", "joota" to "জুতা").forEach { (typed, expected) ->
            assertEquals(expected, dictionary.find(AvroPhonetic.convert(typed), typed).first(), typed)
        }
        assertTrue("আরোও" in dictionary.find(AvroPhonetic.convert("aroo"), "aroo"))
    }

    @Test fun moreEverydayWords() = mapOf(
        "jeta" to "যেটা", "jetar" to "যেটার", "borota" to "বড়টা", "barotay" to "বারোটায়", "bolbona" to "বলবোনা", "korbeni" to "করবেনি",
        "bebohar" to "ব্যবহার", "babsa" to "ব্যবসা", "bebostha" to "ব্যবস্থা", "moddhe" to "মধ্যে", "mittha" to "মিথ্যা", "porjonto" to "পর্যন্ত",
        "poriksha" to "পরীক্ষা", "uphar" to "উপহার", "takar" to "টাকার", "khubi" to "খুবই", "mota" to "মোটা", "unioner" to "ইউনিয়নের",
        "websiter" to "ওয়েবসাইটের", "kosht" to "কষ্ট", "oti" to "অতি", "rati" to "রাতি",
    ).forEach { (typed, expected) ->
        val found = dictionary.find(AvroPhonetic.convert(typed), typed).firstOrNull()
        assertEquals(Normalizer.normalize(expected, Normalizer.Form.NFC), Normalizer.normalize(found.orEmpty(), Normalizer.Form.NFC), typed)
    }

    @Test fun loanWords() = mapOf(
        "suggest" to "সাজেস্ট", "sajest" to "সাজেস্ট", "suggestion" to "সাজেশন", "suggesting" to "সাজেস্টিং", "suggestta" to "সাজেস্টটা", "support" to "সাপোর্ট",
        "saport" to "সাপোর্ট", "request" to "রিকোয়েস্ট", "podcast" to "পডকাস্ট", "podkast" to "পডকাস্ট", "chatting" to "চ্যাটিং", "posting" to "পোস্টিং",
        "customerder" to "কাস্টমারদের", "projects" to "প্রজেক্টস", "test" to "টেস্ট", "menejar" to "ম্যানেজার", "kastamar" to "কাস্টমার", "menejarer" to "ম্যানেজারের", "sikuriti" to "সিকিউরিটি", "polis" to "পুলিশ", "journalist" to "জার্নালিস্ট",
        "ami" to "আমি", "bose" to "বসে", "kore" to "করে", "rasta" to "রাস্তা", "sosta" to "সস্তা", "kosto" to "কষ্ট",
    ).forEach { (typed, expected) ->
        val found = dictionary.find(AvroPhonetic.convert(typed), typed).firstOrNull()
        assertEquals(Normalizer.normalize(expected, Normalizer.Form.NFC), Normalizer.normalize(found.orEmpty(), Normalizer.Form.NFC), typed)
    }

    @Test fun singleLetters() {
        assertEquals("ও", AvroPhonetic.convert("o"))
        assertEquals(listOf("ও", "অ"), dictionary.find("ও", "o"))
        "bcdghjklmnpst".forEach { assertEquals(AvroPhonetic.convert("$it"), dictionary.find(AvroPhonetic.convert("$it"), "$it").first()) }
        mapOf("so" to "সো", "ho" to "হো", "to" to "তো", "e" to "এ", "i" to "ই", "u" to "উ", "r" to "আর").forEach { (typed, expected) ->
            assertEquals(expected, dictionary.find(AvroPhonetic.convert(typed), typed).first(), typed)
        }
        // no vowel signs without letter
        for (typed in listOf("i", "u", "oo", "ri", "ou")) assertTrue(dictionary.find(AvroPhonetic.convert(typed), typed).none { it[0] in '\u09BE'..'\u09CC' })
    }

    @Test fun verbs() = mapOf(
        "khellam" to "খেললাম", "bolle" to "বললে", "ghurle" to "ঘুরলে", "bujhtese" to "বুঝতেছে", "janteo" to "জানতেও", "cholteo" to "চলতেও",
        "porbona" to "পড়বোনা", "ghumalam" to "ঘুমালাম", "ha" to "হ্যাঁ", "jai" to "যাই", "ak" to "এক",
    ).forEach { (typed, expected) ->
        val found = dictionary.find(AvroPhonetic.convert(typed), typed).firstOrNull()
        assertEquals(Normalizer.normalize(expected, Normalizer.Form.NFC), Normalizer.normalize(found.orEmpty(), Normalizer.Form.NFC), typed)
    }

    @Test fun namesStay() = listOf("nilufer", "notion").forEach {
        assertEquals(emptyList(), dictionary.find(AvroPhonetic.convert(it), it), it)
    }

    @Test fun completion() = assertTrue("বাংলাদেশ" in dictionary.complete(AvroPhonetic.convert("bangl"), 6))
}
