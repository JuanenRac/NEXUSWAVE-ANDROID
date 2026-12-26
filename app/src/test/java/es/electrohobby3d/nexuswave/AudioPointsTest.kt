// NEXUSWAVE-ANDROID - the measuring points and the listening: what is understood of the server and what is played.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPointsTest {
    private fun wav(samples: Int, channels: Int = 2): ByteArray {
        val file = ByteArray(44 + samples)
        "RIFF".forEachIndexed { index, c -> file[index] = c.code.toByte() }
        "WAVEfmt ".forEachIndexed { index, c -> file[8 + index] = c.code.toByte() }
        "data".forEachIndexed { index, c -> file[36 + index] = c.code.toByte() }
        fun put(at: Int, value: Int) {
            file[at] = (value and 0xff).toByte()
            file[at + 1] = ((value shr 8) and 0xff).toByte()
        }
        put(16, 16)
        put(20, 1)
        put(22, channels)
        put(24, 24_000)
        put(34, 16)
        put(40, samples)
        return file
    }

    @Test
    fun `the points are read by their names and an unreadable answer is nothing`() {
        val answer = audioPointsOf(
            """{"simulated":true,"listen":{"enabled":false,"available":true},"points":[
            {"id":"processor_input","channels":[{"name":"left","peak_dbfs":-6,"rms_dbfs":-18}]},
            {"id":"coder_output","mpx":{"deviation_khz":70.5}},{"id":"coder_input"}]}""",
        )!!
        assertTrue(answer.simulated && answer.listenAvailable)
        assertFalse(answer.listenEnabled)
        assertEquals(-18.0, answer.points.getValue("processor_input").left!!.rms!!, 0.0)
        assertNull(answer.points.getValue("processor_input").right)
        assertEquals(70.5, answer.points.getValue("coder_output").deviationKhz!!, 0.0)
        assertNull(answer.points.getValue("coder_input").left)
        assertNull(audioPointsOf("{}"))
        assertNull(audioPointsOf("no"))
    }

    @Test
    fun `only a whole file of sixteen bit samples is played`() {
        assertEquals(Sound(24_000, 2, 44, 400), soundOf(wav(400)))
        assertNull(soundOf(ByteArray(40)))
        assertNull(soundOf(wav(400).copyOf(300)))
        assertNull(soundOf(wav(400, channels = 5)))
    }

    @Test
    fun `who may listen and what is asked for`() {
        assertTrue(mayListen("operator"))
        assertFalse(mayListen("observer"))
        assertFalse(maySwitchListening("operator"))
        assertEquals("/api/v1/audio/listen/stream", listenRoute(ListenPoint.STREAM, null))
        assertEquals("/api/v1/audio/listen/coder?from=5", listenRoute(ListenPoint.CODER, 5))
    }
}
