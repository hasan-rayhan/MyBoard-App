// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.utils.PersonalDictionaryImport
import helium314.keyboard.latin.utils.PersonalDictionaryImport.Entry
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals

class PersonalDictionaryImportTest {
    private val text = "# Gboard Dictionary version:2\n# Gboard Dictionary format:shortcut\tword\tlanguage_tag\tpos_tag\n" +
        "\t \tbn-BD\t\namr\tআমার\tbn-BD\t\nws\tWalaikumassalam \ten-US\t\n\tDebiganj\t\t\n"
    private val expected = listOf(Entry("amr", "আমার", "bn-BD"), Entry("ws", "Walaikumassalam", "en-US"), Entry(null, "Debiganj", null))

    @Test fun plainText() = assertEquals(expected, PersonalDictionaryImport.parse(PersonalDictionaryImport.readText(text.byteInputStream())))

    @Test fun zip() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { it.putNextEntry(ZipEntry("dictionary.txt")); it.write(text.toByteArray()); it.closeEntry() }
        assertEquals(expected, PersonalDictionaryImport.parse(PersonalDictionaryImport.readText(bytes.toByteArray().inputStream())))
    }
}
