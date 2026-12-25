// NEXUSWAVE-ANDROID - no secret field without its eye.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
package es.electrohobby3d.nexuswave

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretFieldTest {
    @Test
    fun onlyTheFieldWithTheEyeHidesWhatIsTyped() {
        // Gradle runs the unit tests in the module folder.
        val sources = File("src/main/java").walk().filter { it.extension == "kt" }.toList()
        assertTrue(sources.isNotEmpty())
        val hiding = sources.filter { file ->
            val text = file.readText()
            "PasswordVisualTransformation" in text || "KeyboardType.Password" in text || "KeyboardType.NumberPassword" in text
        }
        assertEquals(listOf("SecretField.kt"), hiding.map { it.name })
    }
}
