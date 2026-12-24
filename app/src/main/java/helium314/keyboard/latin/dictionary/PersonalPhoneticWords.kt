// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.dictionary

import android.content.Context
import android.database.ContentObserver
import android.provider.UserDictionary.Words
import helium314.keyboard.event.AvroPhonetic
import helium314.keyboard.event.PhoneticDictionary
import helium314.keyboard.latin.utils.Log

/**
 * Bengali words of the personal dictionary for use with Avro phonetic.
 * Shortcuts like "amr" are stored in Latin letters, but the word being typed already is converted to আমর,
 * so shortcuts need to be converted too.
 */
object PersonalPhoneticWords {
    private class Data(val byShortcut: Map<String, List<String>>, val bySkeleton: Map<String, List<String>>)

    @Volatile private var data: Data? = null
    private var observer: ContentObserver? = null

    fun forShortcut(context: Context, typedWord: String): List<String> = get(context).byShortcut[typedWord].orEmpty()

    fun withSameSound(context: Context, typedWord: String): List<String> =
        get(context).bySkeleton[PhoneticDictionary.skeleton(typedWord)].orEmpty()

    @Synchronized
    private fun get(context: Context): Data {
        data?.let { return it }
        if (observer == null) {
            val newObserver = object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) { data = null }
            }
            runCatching { context.contentResolver.registerContentObserver(Words.CONTENT_URI, true, newObserver) }
                .onSuccess { observer = newObserver }
        }
        return load(context).also { data = it }
    }

    private fun load(context: Context): Data {
        val shortcuts = HashMap<String, MutableList<String>>()
        val skeletons = HashMap<String, MutableList<String>>()
        try {
            context.contentResolver.query(Words.CONTENT_URI, arrayOf(Words.WORD, Words.SHORTCUT, Words.LOCALE), null, null, null)?.use {
                while (it.moveToNext()) {
                    val word = it.getString(0)?.trim() ?: continue
                    val locale = it.getString(2)
                    if (word.isEmpty() || !(locale.isNullOrEmpty() || locale.startsWith("bn"))) continue
                    val shortcut = it.getString(1)?.trim()
                    if (!shortcut.isNullOrEmpty())
                        keys(shortcut).forEach { key -> shortcuts.getOrPut(key) { ArrayList(1) }.add(word) }
                    val skeleton = PhoneticDictionary.skeleton(word)
                    if (word.any { c -> c in '\u0980'..'\u09FF' } && ' ' !in word && skeleton.isNotEmpty())
                        skeletons.getOrPut(skeleton) { ArrayList(1) }.add(word)
                }
            }
        } catch (e: Exception) {
            Log.w("PersonalPhoneticWords", "could not read personal dictionary", e)
        }
        return Data(shortcuts, skeletons)
    }

    /** what may be shown while typing the [shortcut], with and without using shift */
    fun keys(shortcut: String): Set<String> = setOf(AvroPhonetic.convert(shortcut), AvroPhonetic.convert(shortcut.lowercase()))
}
