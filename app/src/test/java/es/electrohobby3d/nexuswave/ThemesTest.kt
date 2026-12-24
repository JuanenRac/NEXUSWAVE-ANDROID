// NEXUSWAVE-ANDROID - tests of the themes.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemesTest {
    /** Relative luminance and contrast ratio as WCAG 2 defines them. */
    private fun luminance(color: Long): Double {
        fun channel(shift: Int): Double {
            val value = ((color shr shift) and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val x = luminance(a)
        val y = luminance(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }

    @Test
    fun theCatalogueIsTheOneOfStudio() {
        val studio = listOf(
            "nexuswave", "nexuswave-light", "silver", "silver-light", "ocean", "ocean-light", "forest", "forest-light", "amber", "amber-light", "violet", "violet-light", "ruby", "ruby-light", "graphite", "graphite-light", "contrast-dark", "contrast-light",
        )
        assertEquals(studio, Themes.all.map { it.id })
        assertEquals(listOf("contrast-dark", "contrast-light"), Themes.all.filter { it.highContrast }.map { it.id })
    }

    @Test
    fun everyThemeReachesLevelAaAndTheHighContrastOnesLevelAaa() {
        Themes.all.forEach { theme ->
            val minimum = if (theme.highContrast) 7.0 else 4.5
            listOf(theme.bg, theme.panel).forEach { ground ->
                listOf(theme.text, theme.muted, theme.accent, theme.ok, theme.warn, theme.error).forEach {
                    assertTrue(theme.id, contrast(it, ground) >= minimum)
                }
                assertTrue(theme.id, contrast(theme.line, ground) >= 3.0)
            }
            assertTrue(theme.id, contrast(theme.onAccent, theme.accent) >= minimum)
        }
    }

    @Test
    fun followingTheSystemPaintsTheBrandTheme() {
        assertEquals("nexuswave", Themes.resolve(Themes.SYSTEM, systemDark = true).id)
        assertEquals("nexuswave-light", Themes.resolve(Themes.SYSTEM, systemDark = false).id)
        assertEquals("ruby", Themes.resolve("ruby", systemDark = false).id)
        assertEquals("nexuswave", Themes.resolve("gone", systemDark = true).id)
        assertEquals("nexuswave-light", Themes.resolve(null, systemDark = false).id)
    }

    @Test
    fun onlyKnownChoicesAreAccepted() {
        assertTrue(Themes.isChoice(Themes.SYSTEM))
        assertTrue(Themes.isChoice("ocean-light"))
        assertFalse(Themes.isChoice("gone"))
        assertFalse(Themes.isChoice(null))
    }
}
