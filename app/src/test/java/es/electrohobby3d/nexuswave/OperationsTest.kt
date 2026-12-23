// NEXUSWAVE-ANDROID - tests of what is read of alarms, audio and chains, of the alarm catalogue and of the eight languages.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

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
}
