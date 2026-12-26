// NEXUSWAVE-ANDROID - simulated data is said once, by one mark in the corner, in the eight languages.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulatedMarkTest {
    // Gradle runs the unit tests in the module folder.
    private val code = File("src/main/java").walk().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }

    private fun times(text: String) = code.split(text).size - 1

    @Test
    fun theMarkIsDrawnInOnePlaceOnly() {
        assertEquals("the declaration and the one call", 2, times("SimulatedMark()"))
        assertEquals(1, times("R.string.simulated_data"))
        assertEquals(0, times("SimulatedChip"))
    }

    @Test
    fun eachOfTheEightLanguagesHasTheOneText() {
        val folders = listOf("values", "values-es", "values-de", "values-fr", "values-it", "values-ja", "values-zh", "values-pt-rPT")
        folders.forEach { folder ->
            val files = File("src/main/res/$folder").listFiles().orEmpty().filter { it.name.startsWith("strings") }
            val named = files.sumOf { it.readText().split("name=\"simulated_data\"").size - 1 }
            assertEquals(folder, 1, named)
        }
    }

    @Test
    fun anySimulatedReadingBringsTheMark() {
        val none = LinkView(Connection.CONNECTED, Answer("1", emptyList(), false))
        assertFalse(anySimulated(none, null, null, null))
        val simulated = LinkView(Connection.CONNECTED, Answer("1", emptyList(), false, audio = AudioChain(true, emptyList())))
        assertTrue(anySimulated(simulated, null, null, null))
        // Without a connection the pages show none of it.
        assertFalse(anySimulated(simulated.copy(connection = Connection.NOT_CONNECTED), null, null, null))
        assertTrue(anySimulated(none, listOf(Series("audio", "level_dbfs", true, emptyList())), null, null))
        assertTrue(anySimulated(none, null, Emission(true, true, emptyList()), null))
    }
}
