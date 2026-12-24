// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.UserDictionary.Words
import helium314.keyboard.latin.common.LocaleUtils.constructLocale
import java.io.InputStream
import java.util.zip.ZipInputStream

/** Imports a personal dictionary exported by Gboard, either the zip file or the dictionary.txt inside */
object PersonalDictionaryImport {
    data class Entry(val shortcut: String?, val word: String, val languageTag: String?)

    class Result(val added: Int, val alreadyThere: Int)

    private const val WEIGHT = 250 // same as for words added by the user
    private const val MAX_SIZE = 10_000_000

    /** @return null if the file could not be read or the words could not be stored */
    fun import(context: Context, uri: Uri): Result? = try {
        val entries = context.contentResolver.openInputStream(uri)!!.use { parse(readText(it)) }
        if (entries.isEmpty()) null else store(context, entries)
    } catch (e: Exception) {
        Log.w("PersonalDictionaryImport", "import failed", e)
        null
    }

    fun readText(stream: InputStream): String {
        val buffered = stream.buffered()
        buffered.mark(4)
        val isZip = buffered.read() == 'P'.code && buffered.read() == 'K'.code
        buffered.reset()
        if (!isZip) return limitedText(buffered)
        val zip = ZipInputStream(buffered)
        while (true) {
            val entry = zip.nextEntry ?: return ""
            if (!entry.isDirectory && entry.name.endsWith(".txt")) return limitedText(zip)
        }
    }

    private fun limitedText(stream: InputStream): String {
        val reader = stream.reader()
        val text = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val count = reader.read(buffer)
            if (count < 0) return text.toString()
            text.appendRange(buffer, 0, count)
            require(text.length <= MAX_SIZE) { "file too large" }
        }
    }

    /** lines are: shortcut, word, language tag, separated by tabs */
    fun parse(text: String): List<Entry> = text.removePrefix("\uFEFF").lines().mapNotNull { line ->
        if (line.startsWith("#")) return@mapNotNull null
        val parts = line.split('\t').map { it.trim() }
        val word = parts.getOrNull(1)
        if (word.isNullOrEmpty()) null
        else Entry(parts[0].takeIf { it.isNotEmpty() }, word, parts.getOrNull(2)?.takeIf { it.isNotEmpty() })
    }.distinct()

    private fun store(context: Context, entries: List<Entry>): Result? {
        val resolver = context.contentResolver
        val existing = HashSet<Triple<String, String?, String?>>()
        resolver.query(Words.CONTENT_URI, arrayOf(Words.WORD, Words.SHORTCUT, Words.LOCALE), null, null, null)?.use {
            while (it.moveToNext())
                existing.add(Triple(it.getString(0), it.getString(1)?.takeIf { s -> s.isNotEmpty() }, it.getString(2)?.takeIf { s -> s.isNotEmpty() }))
        }
        var added = 0
        var alreadyThere = 0
        for (entry in entries) {
            val locale = entry.languageTag?.constructLocale()?.toString()
            if (!existing.add(Triple(entry.word, entry.shortcut, locale))) {
                alreadyThere++
                continue
            }
            val values = ContentValues().apply {
                put(Words.WORD, entry.word)
                put(Words.FREQUENCY, WEIGHT)
                put(Words.LOCALE, locale)
                put(Words.SHORTCUT, entry.shortcut)
                put(Words.APP_ID, 0)
            }
            if (resolver.insert(Words.CONTENT_URI, values) != null) added++
        }
        // the system silently ignores apps that are not enabled as keyboard
        return if (added + alreadyThere == 0) null else Result(added, alreadyThere)
    }
}
