// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.event.AvroPhonetic
import kotlin.test.Test
import kotlin.test.assertEquals

class AvroPhoneticTest {
    @Test fun words() = cases.forEach { (typed, expected) -> assertEquals(expected, AvroPhonetic.convert(typed), typed) }

    // literal conversion only, choosing the usual spelling (apni -> আপনি) is up to suggestions
    companion object {
        val cases = listOf(
            "ami" to "আমি", "tumi" to "তুমি", "Ami" to "আমি", "bangla" to "বাংলা", "banglay" to "বাংলায়", "gan" to "গান", "gai" to "গাই",
            "kotha" to "কথা", "korbo" to "করব", "bhalo" to "ভাল", "bhalO" to "ভালো", "amar" to "আমার", "sOnar" to "সোনার",
            "bangladesh" to "বাংলাদেশ", "dhonyobad" to "ধন্যবাদ", "prothom" to "প্রথম", "skul" to "স্কুল",
            "rokto" to "রক্ত", "shikkhok" to "শিক্ষক", "biggan" to "বিজ্ঞান", "ontor" to "অন্তর", "chatro" to "ছাত্র",
            "dhorrmo" to "ধর্ম", "krriShi" to "কৃষি", "rritu" to "ঋতু", "cha^d" to "ছাঁদ", "hoTHat``" to "হঠাৎ",
            "poncogoR" to "পঞ্চগড়", "debIgonj" to "দেবীগঞ্জ", "khaoya" to "খাওয়া", "jao" to "জাও", "zao" to "যাও",
            "hoye" to "হয়ে", "apni" to "আপ্নি", "oggota" to "অজ্ঞতা", "somosya" to "সমস্যা", "sadhInota" to "সাধীনতা",
            "bishwo" to "বিশ্ব", "sTeshon" to "স্টেশন", "iccha" to "ইচ্ছা", "ongko" to "অঙ্ক", "OItihasik" to "ঐতিহাসিক",
            "aroo" to "আরও", "joota" to "জুতা", "আম" to "আম", "আমi" to "আমি",
        )
    }
}
