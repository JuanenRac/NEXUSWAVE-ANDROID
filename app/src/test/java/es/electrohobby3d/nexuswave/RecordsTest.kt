// NEXUSWAVE-ANDROID - the history, the emission log and the meters as read.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.emissionOf
import es.electrohobby3d.nexuswave.model.historyIndexOf
import es.electrohobby3d.nexuswave.model.historyOf
import es.electrohobby3d.nexuswave.model.meterFill
import es.electrohobby3d.nexuswave.model.metersOf
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordsTest {
    @Test
    fun theNodesWithHistoryAreListedOnceAndABadIdentifierIsLeftOut() {
        val found = historyIndexOf("""{"retention_hours":24,"series":[{"node_id":"b-1"},{"node_id":"a-1"},{"node_id":"a-1"},{"node_id":"../x"}]}""")
        assertEquals(listOf("a-1", "b-1"), found?.nodes)
        assertEquals(24L, found?.retentionHours)
        assertNull(historyIndexOf("{}"))
    }

    @Test
    fun aSimulatedPointMarksTheSeriesAndAHoleIsNotDrawn() {
        val series = historyOf(
            """{"series":[{"kind":"mpx","metric":"m","simulated":false,"points":[{"t_ms":1,"min":1,"mean":2,"max":3,"simulated":true},{"t_ms":2,"min":null,"mean":null,"max":null}]},{"kind":"mpx","metric":"empty","points":[]}]}""",
        )!!
        assertEquals(1, series.size)
        assertTrue(series[0].simulated)
        assertEquals(1, series[0].points.size)
        assertEquals(1.0, series[0].low!!, 0.0)
    }

    @Test
    fun theLogIsNewestFirst() {
        val log = emissionOf("""{"available":true,"simulated":true,"entries":[{"start_ms":1,"end_ms":2,"source":"a","source_name":""},{"start_ms":5,"source":"b","source_name":"B"}]}""")!!
        assertEquals(listOf("B", "a"), log.entries.map { it.source })
        assertNull(log.entries[0].endMs)
    }

    @Test
    fun aNodeWithoutMetersHasNone() {
        assertNull(metersOf(JSONObject("{}")))
        val meters = metersOf(JSONObject("""{"meters":{"input":{"left":{"peak_dbfs":-3,"rms_dbfs":-12},"right":{},"silence":false,"clipped_samples":2}}}"""))!!
        assertEquals(-12.0, meters.left!!.rms!!, 0.0)
        assertNull(meters.right!!.rms)
        assertTrue(meters.clipped)
        assertNull(meters.deviationKhz)
        assertEquals(0f, meterFill(null), 0f)
        assertEquals(1f, meterFill(3.0), 0f)
    }
}
