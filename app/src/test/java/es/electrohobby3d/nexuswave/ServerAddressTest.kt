// NEXUSWAVE-ANDROID - tests of the address rule.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerAddressTest {
    @Test
    fun accepted() {
        listOf("https://radio.example", "http://192.168.1.10:18090", "http://10.0.0.2", "http://localhost").forEach {
            assertTrue(it, ServerAddress.isAccepted(it))
        }
    }

    @Test
    fun refused() {
        listOf("http://8.8.8.8", "ftp://localhost", "https://a:b@radio.example", "nonsense", "").forEach {
            assertFalse(it, ServerAddress.isAccepted(it))
        }
    }
}
