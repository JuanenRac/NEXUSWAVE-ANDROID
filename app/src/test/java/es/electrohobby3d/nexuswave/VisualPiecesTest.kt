// NEXUSWAVE-ANDROID - tests of the figures behind the FM dial, the timeline, the severity filter and the start.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualPiecesTest {
    private fun report(extra: String) =
        """{"node":{"simulated":false,"power_w":48.5,"setpoint_w":50,"max_w":100,"fault":false,"interlock_open":false,"muted":false,"frequency_mhz":101.5,"stale":false$extra}}"""

    @Test
    fun theReportOfATransmitterIsReadAndOneWithoutReportIsNone() {
        val read = transmitterOf("tx-1", report(""))!!
        assertEquals(101.5, read.frequencyMhz!!, 0.0)
        assertEquals(48.5, read.powerW!!, 0.0)
        assertEquals(Tone.OK, transmitterTone(read))
        assertNull(transmitterOf("tx-1", """{"node":null}"""))
        assertNull(transmitterOf("tx-1", "not json"))
        val empty = transmitterOf("tx-1", """{"node":{"power_w":null,"frequency_mhz":null}}""")!!
        assertNull(empty.powerW)
        assertNull(empty.frequencyMhz)
    }

    @Test
    fun theWorstOfTheReportIsItsStateAndAnOldOneSaysNothing() {
        val good = transmitterOf("tx-1", report(""))!!
        assertEquals(Tone.ALARM, transmitterTone(good.copy(fault = true, muted = true)))
        assertEquals(Tone.ALARM, transmitterTone(good.copy(interlockOpen = true)))
        assertEquals(Tone.WARN, transmitterTone(good.copy(muted = true)))
        assertEquals(Tone.UNKNOWN, transmitterTone(good.copy(fault = true, stale = true)))
        assertEquals(Tone.UNKNOWN, transmitterTone(null))
        val node = AudioNode("tx-1", -12.0, 0.0, 0, 0, 0, false, false, "", "")
        assertEquals(Tone.OK, chainStages(node, good).last().tone)
        assertEquals(Tone.UNKNOWN, chainStages(node).last().tone)
    }

    @Test
    fun theNeedleIsDrawnOnlyInsideTheBand() {
        assertEquals(0f, dialFraction(FM_LOW_MHZ)!!, 0f)
        assertEquals(1f, dialFraction(FM_HIGH_MHZ)!!, 0f)
        assertNull(dialFraction(76.0))
        assertNull(dialFraction(null))
    }

    @Test
    fun theTimelineDrawsOnlyWhatFallsInTheLastDay() {
        val now = 100 * TIMELINE_MS
        fun entry(start: Long, end: Long?) = Entry(start, end, "a", "", "", "", false, false)
        val log = Emission(
            true, false,
            listOf(entry(now - TIMELINE_MS / 2, null), entry(now - 3 * TIMELINE_MS, now - 2 * TIMELINE_MS)),
            listOf(Silence("n", now - 2 * TIMELINE_MS, now - TIMELINE_MS / 4 * 3, false, false)),
        )
        val spans = timelineOf(log, now)
        assertEquals(listOf(Span(Lane.ON_AIR, 0.5f, 1f, 0), Span(Lane.SILENCE, 0f, 0.25f, 0)), spans)
        assertEquals(0, spanAt(spans, Lane.ON_AIR, 0.48f)?.index)
        assertNull(spanAt(spans, Lane.ON_AIR, 0.1f))
        assertNull(spanAt(spans, Lane.WARNING, 0.5f))
    }

    @Test
    fun theSeverityFilterNeverLeavesTheAlarmsEmpty() {
        val critical = Alarm("n", "a", Severity.CRITICAL, "", false, "")
        val warning = Alarm("n", "b", Severity.WARNING, "", false, "")
        val all = listOf(critical, warning)
        assertEquals(all, shownAlarms(all, null))
        assertEquals(listOf(warning), shownAlarms(all, Severity.WARNING))
        assertEquals(all, shownAlarms(all, Severity.INFO))
    }

    @Test
    fun aSimulatedTransmitterBringsTheMarkOnlyWhileConnected() {
        val view = LinkView(Connection.CONNECTED, Answer("1", emptyList(), false))
        val simulated = transmitterOf("tx-1", report("").replace("\"simulated\":false", "\"simulated\":true"))!!
        assertTrue(anySimulated(view, null, null, null, listOf(simulated)))
        assertTrue(!anySimulated(view.copy(connection = Connection.NOT_CONNECTED), null, null, null, listOf(simulated)))
    }

    @Test
    fun theStartMovesAndThenLeaves() {
        assertEquals(0f, breath(0, 4_500), 0f)
        assertEquals(1f, breath(2_250, 4_500), 0.001f)
        assertEquals(0.5f, cycle(1_400, ARC_PERIOD_MS), 0f)
        assertEquals(0f, arcAlpha(0f), 0f)
        assertEquals(0.95f, arcAlpha(0.18f), 0.001f)
        assertEquals(0f, arcAlpha(1f), 0f)
        assertEquals(1f, splashAlpha(0), 0f)
        assertEquals(0f, splashAlpha(SPLASH_MS + SPLASH_LEAVE_MS), 0f)
    }
}
