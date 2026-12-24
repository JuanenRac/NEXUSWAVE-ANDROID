// NEXUSWAVE-ANDROID - tests of the address rule.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerAddressTest {
    @Test
    fun accepted() {
        listOf("https://radio.example", "http://192.168.1.10:18190", "http://10.0.0.2", "http://localhost").forEach {
            assertTrue(it, ServerAddress.isAccepted(it))
        }
    }

    @Test
    fun refused() {
        listOf("http://8.8.8.8", "ftp://localhost", "https://a:b@radio.example", "nonsense", "").forEach {
            assertFalse(it, ServerAddress.isAccepted(it))
        }
    }

    @Test
    fun privateRangeBoundaries() {
        listOf("http://172.16.0.1", "http://172.31.255.255", "http://127.0.0.1", "http://10.255.255.255").forEach {
            assertTrue(it, ServerAddress.isAccepted(it))
        }
        listOf("http://172.15.255.255", "http://172.32.0.1", "http://192.169.0.1", "http://11.0.0.1").forEach {
            assertFalse(it, ServerAddress.isAccepted(it))
        }
    }

    @Test
    fun lookAlikeHostsAreRefusedOverPlainHttp() {
        listOf("http://10.0.0.2.example.com", "http://localhost.example.com", "http://192.168.1.1.nip.example", "http://[::1]").forEach {
            assertFalse(it, ServerAddress.isAccepted(it))
        }
    }

    @Test
    fun surroundingSpacesAndSchemeCaseAreTolerated() {
        assertTrue(ServerAddress.isAccepted("  https://radio.example  "))
        assertTrue(ServerAddress.isAccepted("HTTPS://radio.example"))
        assertTrue(ServerAddress.isAccepted("\thttp://192.168.0.5:18190\n"))
    }

    @Test
    fun malformedOrHostlessAddressesAreRefused() {
        listOf(
            "   ", "https://", "https:///path", "//192.168.1.1", "https:radio.example",
            "http://192.168.1.1 /x", "javascript:alert(1)", "file:///etc/passwd", "ws://localhost",
            "http://user@192.168.1.1", "https://user@radio.example",
        ).forEach {
            assertFalse(it, ServerAddress.isAccepted(it))
        }
    }

    @Test
    fun neverThrowsOnOddInput() {
        listOf("%", "http://%zz", "http://[", "https://\u0000", "\u0000", "http://a b").forEach {
            assertFalse(it, ServerAddress.isAccepted(it))
        }
    }
}
