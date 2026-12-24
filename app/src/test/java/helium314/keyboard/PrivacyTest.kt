// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The keyboard must not upload anything. It only downloads one file for offline voice typing, if the user asks for it. */
class PrivacyTest {
    private val manifest = File("src/main/AndroidManifest.xml").readText()
    private val sources = File("src/main/java").walk().filter { it.extension == "kt" || it.extension == "java" }.toList()

    @Test fun onlyVoicePackUsesTheInternet() {
        val network = Regex("HttpURLConnection|HttpsURLConnection|URLConnection|openConnection|java\\.net\\.(\\*|URL\\b|Socket|Datagram)|DatagramSocket|SSLSocket|okhttp|DownloadManager|WebView")
        assertEquals(listOf("VoicePack.kt"), sources.filter { network.containsMatchIn(it.readText()) }.map { it.name })
    }

    @Test fun voicePackSendsNothing() {
        val text = sources.single { it.name == "VoicePack.kt" }.readText()
        listOf("doOutput", "outputStream.write", "requestMethod", "getOutputStream").forEach { assertEquals(false, it in text, it) }
        assertEquals(1, Regex("openConnection").findAll(text).count())
        assertEquals(1, Regex("https?://").findAll(text).count())
    }

    @Test fun noUnencryptedConnections() = assertEquals(true, "android:usesCleartextTraffic=\"false\"" in manifest)

    @Test fun noCloudBackup() = assertEquals(true, "android:allowBackup=\"false\"" in manifest)
}
