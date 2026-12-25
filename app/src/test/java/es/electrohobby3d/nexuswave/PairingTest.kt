// NEXUSWAVE-ANDROID - the pairing QR, the search on the network, their switches and the silences.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.concurrent.thread

class PairingTest {
    private val print = "0".repeat(64)
    private val code = "a".repeat(32)
    private fun text(cert: String = print, origin: String = "https://radio.local:18543") =
        "nexuswave-pair:{\"cert\":\"$cert\",\"code\":\"$code\",\"origin\":\"$origin\",\"v\":1}"

    @Test
    fun theTextOfStudioIsReadAndNothingElse() {
        assertEquals(PairingCode("https://radio.local:18543", code, print), pairingCodeOf(text()))
        assertNull(pairingCodeOf(text(cert = ""))!!.fingerprint)
        assertEquals("https://radio.local:443", pairingCodeOf(text(origin = "https://radio.local"))!!.address)
        for (bad in listOf(null, "", "nexuswave-pair:", "nexuswave-pair:{}", text(cert = "x"), text(origin = "http://radio.local"),
            text(origin = "https://u@radio.local"), text(origin = "https://radio.local/x"), text().replace("\"v\":1", "\"v\":2"),
            text().replace("\"v\":1", "\"v\":1,\"password\":\"x\""))) assertNull(bad, pairingCodeOf(bad))
    }

    @Test
    fun theServerHasToSayWhatTheCodeSays() {
        val read = pairingCodeOf(text())!!
        assertTrue(agrees(read, "{\"origin\":\"https://radio.local:18543\",\"cert_fingerprint\":\"$print\"}"))
        assertFalse(agrees(read, "{\"origin\":\"https://other:18543\",\"cert_fingerprint\":\"$print\"}"))
        assertFalse(agrees(read, "{\"origin\":\"https://radio.local:18543\",\"cert_fingerprint\":null}"))
        assertFalse(agrees(read, "no"))
    }

    @Test
    fun onlyAnAnswerToTheQuestionFromAPrivateAddressIsTaken() {
        val answer = "{\"service\":\"nexuswave\",\"v\":1,\"reply\":\"abcd\",\"name\":\"radio\",\"port\":18543,\"version\":\"1.2.3\",\"cert\":\"$print\"}"
        assertEquals(Found("radio", "https://192.168.1.5:18543", "1.2.3", print), foundOf(answer, "abcd", "192.168.1.5"))
        assertNull(foundOf(answer, "other", "192.168.1.5"))
        assertNull(foundOf(answer, "abcd", "8.8.8.8"))
        assertNull(foundOf("{}", "abcd", "192.168.1.5"))
    }

    @Test
    fun aServerOfThisMachineIsFound() {
        DatagramSocket(0, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 5_000
            val answering = thread {
                val packet = DatagramPacket(ByteArray(512), 512)
                server.receive(packet)
                val nonce = JSONObject(String(packet.data, 0, packet.length)).getString("discover")
                val reply = "{\"service\":\"nexuswave\",\"v\":1,\"reply\":\"$nonce\",\"name\":\"radio\",\"port\":18543,\"version\":\"1\",\"cert\":\"\"}".toByteArray()
                server.send(DatagramPacket(reply, reply.size, packet.socketAddress))
            }
            val found = searchServers(listOf(InetAddress.getByName("127.0.0.1")), server.localPort, 1_500)
            answering.join()
            assertEquals(listOf(Found("radio", "https://127.0.0.1:18543", "1", null)), found)
        }
    }

    @Test
    fun pairingAndSearchAreOffAtTheFactory() {
        val kept = mutableMapOf<String, String>()
        val features = AppFeatures(object : KeyValueStore {
            override fun get(key: String): String? = kept[key]
            override fun put(key: String, value: String) {
                kept[key] = value
            }
            override fun remove(key: String) {
                kept.remove(key)
            }
        })
        assertFalse(features.on(Feature.QR_PAIRING))
        assertFalse(features.on(Feature.DISCOVERY))
        assertTrue(features.on(Feature.HISTORY))
        features.set(Feature.DISCOVERY, true)
        assertTrue(features.on(Feature.DISCOVERY))
    }

    @Test
    fun theSilencesOfTheNodesAreRead() {
        val log = emissionOf("{\"available\":false,\"entries\":[],\"silences\":[{\"node_id\":\"mpx-1\",\"start_ms\":1,\"interrupted\":false,\"simulated\":false}]}")!!
        assertEquals(listOf(Silence("mpx-1", 1, null, false, false)), log.silences)
        assertEquals(emptyList<Silence>(), emissionOf("{\"entries\":[]}")!!.silences)
    }
}
