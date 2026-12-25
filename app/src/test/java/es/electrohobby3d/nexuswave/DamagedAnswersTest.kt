// NEXUSWAVE-ANDROID - answers that arrive cut or with other kinds of values than the contract says.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

private val ANSWERS = listOf(
    """{"active":[{"node_id":"tx-1","code":"level_silence","severity":"critical","message":"m","acknowledged":true,"since_ms":5}],"history":[{"node_id":"tx-1","code":"a","severity":"info","kind":"raised","at_ms":4}]}""",
    """{"simulated":true,"nodes":[{"node_id":"mpx-1","level_dbfs":-12.5,"rtp":{"received":1},"peak_limiter":{"enabled":true},"rds":{"pi":"E123","ps":"NAME"},"meters":{"input":{"left":{"peak_dbfs":-3}},"mpx":{"pilot_percent":9}}}]}""",
    """{"simulated":false,"chains":[{"chain_id":"fm","active":"main","mode":"manual","locks":["flapping"],"legs":[{"leg":"main","health":"ok","usable":true,"reasons":[]}]}]}""",
    """{"events":[{"sequence":2,"kind":"switch","reason":"silence","leg":"backup","by":"ana"}]}""",
    """{"commands":[{"node_id":"tx-1","name":"identify","status":"done","reason":""}]}""",
    """{"retention_hours":24,"series":[{"node_id":"mpx-1","kind":"audio","metric":"level_dbfs","points":[{"t_ms":1,"min":-3,"mean":-2,"max":-1}]}]}""",
    """{"available":true,"entries":[{"start_ms":1,"end_ms":2,"source":"main","profile":"safe","reason":"start","by":"ana"}]}""",
    """{"nodes":[{"node_id":"mpx-1","online":true,"last_message":"now"}]}""",
    """{"enabled":true,"keyConfigured":true,"sources":{"github":true},"components":{"server":{"installed":"0.0.1"}},"plan":{"id":"p","component":"server","version":"0.0.2"},"job":{"state":"running"},"history":[{"kind":"apply"}]}""",
)

private fun readAll(body: String) {
    alarmsOf(body)
    audioOf(body)
    redundancyOf(body)
    eventsOf(body)
    commandsOf(body)
    historyIndexOf(body)
    historyOf(body)
    emissionOf(body)
    nodesOf(body)
    ProfileBook.decode(body)
}

class DamagedAnswersTest {
    @Test
    fun anAnswerCutAtAnyLengthIsReadWithoutFailing() {
        for (answer in ANSWERS) {
            for (length in 0 until answer.length) readAll(answer.substring(0, length))
        }
    }

    @Test
    fun valuesOfAnotherKindAreReadWithoutFailing() {
        val others = listOf("null", "true", "-1", "1e999", "\"x\"", "[]", "{}", "[null,1,\"x\",[]]")
        val value = Regex("\"[a-z_]+\":(\"[^\"]*\"|-?[0-9.]+|true|false|\\[[^\\[\\]{}]*]|\\{[^{}]*})")
        for (answer in ANSWERS) {
            for (found in value.findAll(answer)) {
                val range = found.groups[1]!!.range
                for (other in others) readAll(answer.replaceRange(range, other))
            }
        }
    }

    @Test
    fun anAnswerThatIsNotAnObjectIsNoAnswer() {
        for (body in listOf("", "[]", "null", "<html>", "{")) {
            assertNull(body, alarmsOf(body))
            assertNull(body, audioOf(body))
            assertNull(body, redundancyOf(body))
            assertNull(body, historyOf(body))
            assertNull(body, emissionOf(body))
            assertNull(body, nodesOf(body))
        }
        assertNotNull(redundancyOf("""{"chains":[null,1,{}]}"""))
    }
}
