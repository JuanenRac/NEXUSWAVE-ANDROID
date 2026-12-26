// NEXUSWAVE-ANDROID - tests of what is read of alarms, audio and chains, of the alarm catalogue and of the eight languages.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private val LANGUAGES = listOf("en", "es", "de", "fr", "it", "ja", "zh", "pt")

class OperationsTest {
    @Test
    fun alarmsThatDoNotFollowTheContractAreLeftOut() {
        val alarms = alarmsOf(
            """{"active":[{"node_id":"tx-1","code":"level_silence","severity":"critical","acknowledged":true,"acknowledged_by":"ana"},
                {"node_id":"../x","code":"a","severity":"info"},{"node_id":"tx-1","code":"a","severity":"loud"}],"history":[]}""",
        )!!
        assertEquals(listOf(Alarm("tx-1", "level_silence", Severity.CRITICAL, "", true, "ana")), alarms.active)
        assertNull(alarmsOf("{}"))
        assertNull(alarmsOf("<html>"))
    }

    @Test
    fun theReadingTheTimeAndThePersonOfAnAlarmAreRead() {
        val alarms = alarmsOf(
            """{"active":[{"node_id":"mpx-1","code":"level_silence","severity":"critical","acknowledged":false,"message":"level_dbfs -70 [simulated]",
                "since_ms":5,"updated_ms":6}],"history":[{"node_id":"mpx-1","code":"level_silence","severity":"critical","kind":"acknowledged","at_ms":7,"actor":"ana"}]}""",
        )!!
        assertEquals(5L, alarms.active.single().sinceMs)
        assertEquals(listOf(AlarmChange("mpx-1", "level_silence", Severity.CRITICAL, "acknowledged", 7, "ana")), alarms.history)
        assertEquals(Reading("level_dbfs -70", true), readingOf(alarms.active.single().message))
        assertEquals(Reading("", true), readingOf("[simulated]"))
        assertEquals(Reading("temperature 70", false), readingOf("temperature 70"))
    }

    @Test
    fun aClearedAlarmSaysHowLongItWasActive() {
        fun at(kind: String, ms: Long, code: String = "level_silence") = AlarmChange("mpx-1", code, Severity.CRITICAL, kind, ms)
        val history = listOf(
            at("cleared", 200_000), at("raised", 90_000), at("raised", 80_000, "level_high"), at("acknowledged", 70_000),
            at("raised", 60_000), at("cleared", 50_000), at("raised", 10_000),
        )
        assertEquals(140_000L, lastedMs(history, 0))
        assertEquals(40_000L, lastedMs(history, 5))
        assertNull(lastedMs(history, 1))
        assertNull(lastedMs(listOf(at("cleared", 5)), 0))
        assertEquals(listOf("8 s", "2 min 5 s", "3 h 20 min", "0 s"), listOf(8_200L, 125_000L, 12_000_000L, -5L).map(::durationText))
    }

    @Test
    fun audioAndRdsAreReadAndANodeWithoutLevelIsNotInvented() {
        val chain = audioOf(
            """{"simulated":false,"nodes":[{"node_id":"a","level_dbfs":-12.5,"clock_drift_ppm":1.5,"rtp":{"received":10,"lost":1,"reordered":2},
                "peak_limiter":{"enabled":true,"active":false},"rds":{"pi":"E201","ps":"RADIO"}},{"node_id":"b"}]}""",
        )!!
        assertEquals(listOf(AudioNode("a", -12.5, 1.5, 10, 1, 2, true, false, "E201", "RADIO")), chain.nodes)
        assertNull(audioOf("{}"))
    }

    @Test
    fun chainsWithAnIdentifierThatIsNotOneAreNotOffered() {
        val state = redundancyOf(
            """{"simulated":true,"chains":[{"chain_id":"program","active":"main","mode":"manual","locks":["flapping"],
                "legs":[{"leg":"backup","health":"failed","usable":false,"reasons":["link"]}]},{"chain_id":"a/b","active":"main"},{"chain_id":"c","active":"other"}]}""",
        )!!
        assertEquals(listOf("program"), state.chains.map { it.id })
        assertTrue(state.chains.single().manual)
        assertEquals(listOf("flapping"), state.chains.single().locks)
        assertEquals(LegState(Leg.BACKUP, "failed", false, listOf("link")), state.chains.single().legs.single())
    }

    @Test
    fun theNewestEventsComeFirstAndOnlyAFew() {
        val body = (1..8).joinToString(",", """{"events":[""", "]}") { """{"sequence":$it,"kind":"switch","reason":"r"}""" }
        assertEquals(listOf(8L, 7L, 6L), eventsOf(body, 3).map { it.sequence })
        assertTrue(eventsOf("nonsense").isEmpty())
    }

    @Test
    fun onlyStartingATransmitterSwitchesRfOn() {
        assertEquals(listOf(OrderKind.START), OrderKind.entries.filter { it.startsRf })
    }

    @Test
    fun everyAlarmOfTheCatalogueHasTheEightLanguages() {
        assertTrue(AlarmCatalogue.codes.isNotEmpty())
        AlarmCatalogue.codes.forEach { code ->
            LANGUAGES.forEach { language ->
                val text = AlarmCatalogue.text(code, language)
                assertTrue("$code $language", text.title.isNotEmpty() && text.action.isNotEmpty() && text.title != code)
            }
        }
        assertEquals(AlarmText("not_known", ""), AlarmCatalogue.text("not_known", "es"))
    }

    private fun strings(folder: String): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/$folder/strings.xml"))
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) }
            .filter { it.attributes.getNamedItem("translatable")?.nodeValue != "false" }
            .associate { it.attributes.getNamedItem("name").nodeValue to it.textContent }
    }

    @Test
    fun theEightLanguagesHaveTheSameTextsWithTheSamePlaces() {
        val places = Regex("%\\d\\$(\\.\\d)?[sdf]")
        val english = strings("values")
        listOf("es", "de", "fr", "it", "ja", "zh", "pt-rPT").forEach { language ->
            val other = strings("values-$language")
            assertEquals(language, english.keys, other.keys)
            english.forEach { (name, text) ->
                assertEquals("$language $name", places.findAll(text).map { it.value }.toSet(), places.findAll(other.getValue(name)).map { it.value }.toSet())
            }
        }
    }

    @Test
    fun aPathMetricThatIsNotReportedIsNotZero() {
        val nodes = networkOf("""{"path_alarm":true,"nodes":[{"node_id":"ip-mpx","simulated":true,"path_down":true,"metrics":{"path_a_up":1,"path_b_up":0}},{"node_id":"../x","metrics":{}}]}""")!!
        assertEquals(1, nodes.size)
        assertTrue(nodes[0].pathDown && nodes[0].simulated)
        assertEquals(mapOf("path_a_up" to 1.0, "path_b_up" to 0.0), nodes[0].metrics)
        assertNull(networkOf("[]"))
        for (code in listOf("report_attention", "report_failed", "network_path_down")) assertTrue(AlarmCatalogue.codes.contains(code))
    }
}
