// NEXUSWAVE-ANDROID - tests of what the pictures of the screens say and of the texts of the eight languages.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualsTest {
    private fun node(meters: Meters? = null, pi: String = "", ps: String = "") =
        AudioNode("a", -12.0, 0.0, 0, 0, 0, false, false, pi, ps, meters)

    private fun meters(silence: Boolean = false, clipped: Boolean = false, deviation: Double? = null) =
        Meters(null, null, silence, clipped, deviation, null, null)

    private fun tones(node: AudioNode) = chainStages(node).map { it.tone }

    @Test
    fun aStageSaysOnlyWhatTheNodeReports() {
        assertEquals(listOf(Tone.OK, Tone.UNKNOWN, Tone.UNKNOWN, Tone.UNKNOWN), tones(node()))
        assertEquals(listOf(Tone.ALARM, Tone.OK, Tone.OK, Tone.UNKNOWN), tones(node(meters(silence = true, deviation = 60.0), "E201", "RADIO")))
        assertEquals(listOf(Tone.WARN, Tone.UNKNOWN, Tone.WARN, Tone.UNKNOWN), tones(node(meters(clipped = true, deviation = 80.0))))
    }

    @Test
    fun theTransmitterIsNeverGivenAState() {
        assertEquals(Tone.UNKNOWN, chainStages(node(meters(deviation = 1.0), "E201")).last().tone)
    }

    @Test
    fun theWorstStateWinsAndAKnownOneBeatsAnUnknownOne() {
        assertEquals(Tone.ALARM, worstOf(listOf(Tone.OK, Tone.ALARM, Tone.WARN)))
        assertEquals(Tone.OK, worstOf(listOf(Tone.UNKNOWN, Tone.OK)))
        assertEquals(Tone.UNKNOWN, worstOf(emptyList()))
        assertEquals(listOf(Tone.UNKNOWN, Tone.OK, Tone.ALARM), listOf(null, 1.0, 0.0).map(::pathTone))
        assertEquals(listOf(Tone.OK, Tone.WARN, Tone.ALARM, Tone.UNKNOWN), listOf("ok", "degraded", "failed", "?").map(::healthTone))
        assertEquals(listOf(Tone.UNKNOWN, Tone.WARN, Tone.ALARM), Severity.entries.map(::severityTone))
    }

    @Test
    fun aGaugeWithoutAValueIsEmpty() {
        assertEquals(0f, gaugeFraction(null, 100.0), 0f)
        assertEquals(0.5f, gaugeFraction(50.0, 100.0), 0f)
        assertEquals(1f, gaugeFraction(200.0, 100.0), 0f)
        assertEquals(0f, gaugeFraction(-1.0, 100.0), 0f)
    }

    @Test
    fun touchingTheChartFindsTheNearestReading() {
        val points = listOf(0L, 10L, 100L).map { Point(it, 0.0, 0.0, 0.0) }
        assertEquals(0, nearestPoint(points, 0f))
        assertEquals(1, nearestPoint(points, 0.2f))
        assertEquals(2, nearestPoint(points, 2f))
        assertNull(nearestPoint(emptyList(), 0.5f))
    }

    @Test
    fun theSameReadingIsNotAddedTwiceAndOnlyTheLastAreKept() {
        var trail = Trail().add("1", -10.0).add("1", -10.0).add("2", -11.0)
        assertEquals(listOf(-10.0, -11.0), trail.values)
        repeat(100) { trail = trail.add("x$it", it.toDouble()) }
        assertEquals(TRAIL_POINTS, trail.values.size)
        assertEquals(99.0, trail.values.last(), 0.0)
    }

    private fun texts(folder: String, file: File): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/$folder/${file.name}"))
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) }
            .filter { it.attributes.getNamedItem("translatable")?.nodeValue != "false" }
            .associate { it.attributes.getNamedItem("name").nodeValue to it.textContent }
    }

    @Test
    fun everyFileOfTextsIsInTheEightLanguages() {
        val places = Regex("%\\d\\$(\\.\\d)?[sdf]")
        val files = File("src/main/res/values").listFiles()!!.filter { it.name.startsWith("strings") }
        assertTrue(files.any { it.name == "strings_ui.xml" })
        files.forEach { file ->
            val english = texts("values", file)
            listOf("es", "de", "fr", "it", "ja", "zh", "pt-rPT").forEach { language ->
                val other = texts("values-$language", file)
                assertEquals("$language ${file.name}", english.keys, other.keys)
                english.forEach { (name, text) ->
                    assertEquals("$language $name", places.findAll(text).map { it.value }.toSet(), places.findAll(other.getValue(name)).map { it.value }.toSet())
                }
            }
        }
    }
}
