// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.voice.VoiceInput
import kotlin.test.Test
import kotlin.test.assertEquals

class VoiceSourceTest {
    private fun source(mode: String, installed: Boolean, connected: Boolean, service: Boolean = true) =
        VoiceInput.chooseSource(mode, installed, connected, service)

    @Test fun automatic() {
        assertEquals("online", source("auto", installed = true, connected = true))
        assertEquals("offline", source("auto", installed = true, connected = false))
        assertEquals("offline", source("auto", installed = true, connected = true, service = false))
        assertEquals("online", source("auto", installed = false, connected = false))
        assertEquals(null, source("auto", installed = false, connected = false, service = false))
    }

    @Test fun fixed() {
        assertEquals("offline", source("offline", installed = true, connected = true)) // never online if offline was chosen
        assertEquals(null, source("offline", installed = false, connected = true))
        assertEquals("online", source("online", installed = true, connected = false))
        assertEquals(null, source("off", installed = true, connected = true))
    }
}
