// NEXUSWAVE-ANDROID - the port the phone uses when none is written.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** An installed NEXUSWAVE-SERVER answers the network on 18543 (HTTPS). Its 18190 is plain HTTP on the machine only. */
class ServerPortTest {
    @Test
    fun theDefaultIsTheHttpsPortOfAnInstallation() {
        assertEquals(18543, DEFAULT_PORT)
        assertEquals("https://radio.local:18543", baseOf("radio.local"))
    }

    @Test
    fun aWrittenPortIsKept() {
        assertEquals("https://radio.local:18190", baseOf("radio.local:18190"))
    }
}
