// NEXUSWAVE-ANDROID - the emergency warnings and their switches as read.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.Right
import es.electrohobby3d.nexuswave.model.alertsOf
import es.electrohobby3d.nexuswave.model.emissionOf
import es.electrohobby3d.nexuswave.model.silenceLogOf
import es.electrohobby3d.nexuswave.network.Http
import es.electrohobby3d.nexuswave.network.NexuswaveApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WarningsTest {
    @Test
    fun theSwitchesAndTheWarningsThatAreOnAreRead() {
        val alerts = alertsOf(
            """{"tmc":false,"ews":true,"kept":true,"active":[{"node_id":"rds-1","state":"alarm","start_ms":5,"max_s":1800,"by":"ana","answered":true,"simulated":true},{"node_id":"../x","state":"alarm"},{"node_id":"rds-2","state":"off"}]}""",
        )!!
        assertTrue(alerts.ews)
        assertFalse(alerts.tmc)
        assertEquals(listOf("rds-1"), alerts.active.map { it.node })
        assertEquals(1800L, alerts.active[0].maxSeconds)
        assertNull(alerts.active[0].endMs)
        assertTrue(alerts.active[0].simulated)
        assertNull(alertsOf("{}"))
        assertNull(alertsOf("not json"))
    }

    @Test
    fun theLogOfEmissionCarriesTheWarningsAndAnOlderServerHasNone() {
        val log = emissionOf(
            """{"available":true,"entries":[],"warnings":[{"node_id":"rds-1","state":"test","start_ms":1,"end_ms":2,"end_reason":"expired","ended_by":"time-limit"},{"node_id":"rds-1","state":"alarm","start_ms":9}]}""",
        )!!
        assertEquals(listOf(9L, 1L), log.warnings.map { it.startMs })
        assertEquals("expired", log.warnings[1].endReason)
        assertTrue(log.warnings[1].test)
        assertTrue(emissionOf("""{"available":true,"entries":[]}""")!!.warnings.isEmpty())
    }

    @Test
    fun theSwitchOfTheSilencesIsOnlyWhatTheServerSays() {
        assertEquals(true, silenceLogOf("""{"silence_log":true}"""))
        assertNull(silenceLogOf("""{"silence_log":"yes"}"""))
        assertNull(silenceLogOf("{}"))
    }

    @Test
    fun onlyAnAdministratorMovesTheSwitchesOfTheWarnings() {
        val api = NexuswaveApi(Http { _, _ -> null })
        assertTrue(Right.ALERT_SWITCHES in api.rights("admin"))
        assertFalse(Right.ALERT_SWITCHES in api.rights("technician"))
        assertTrue(Right.SILENCE_LOG in api.rights("technician"))
        assertFalse(Right.SILENCE_LOG in api.rights("operator"))
        assertTrue(api.rights("observer").isEmpty())
    }
}
