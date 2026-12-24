// NEXUSWAVE-ANDROID - the colour themes, the same catalogue as NEXUSWAVE-STUDIO.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*

/** Colours as 0xAARRGGBB. Plain Kotlin, so the contrast can be tested without a device. */
data class NexusTheme(
    val id: String,
    val family: String,
    val dark: Boolean,
    val highContrast: Boolean,
    val bg: Long,
    val panel: Long,
    val line: Long,
    val text: Long,
    val muted: Long,
    val accent: Long,
    val onAccent: Long,
    val ok: Long,
    val warn: Long,
    val error: Long,
)

object Themes {
    /** Not a theme of its own: the brand theme (white, silver and blue) that matches what the system asks for. */
    const val SYSTEM = "system"

    val all: List<NexusTheme> = listOf(
        NexusTheme("nexuswave", "nexuswave", true, false, 0xFF020817, 0xFF0A1A38, 0xFF5B7399, 0xFFF8FAFC, 0xFFB6C2D4, 0xFF38BDF8, 0xFF020817, 0xFF5EE08F, 0xFFFFC857, 0xFFFF9C9C),
        NexusTheme("nexuswave-light", "nexuswave", false, false, 0xFFF8FAFC, 0xFFFFFFFF, 0xFF6B7C93, 0xFF020817, 0xFF475569, 0xFF1D4ED8, 0xFFFFFFFF, 0xFF14653A, 0xFF7A4D00, 0xFFA8101C),
        NexusTheme("silver", "silver", true, false, 0xFF0F1115, 0xFF1A1E25, 0xFF737D8C, 0xFFF4F6F8, 0xFFBAC2CD, 0xFFD5DCE6, 0xFF101318, 0xFF5EE08F, 0xFFFFC857, 0xFFFF9C9C),
        NexusTheme("silver-light", "silver", false, false, 0xFFE9ECF0, 0xFFF7F8FA, 0xFF666F7C, 0xFF14171C, 0xFF454D59, 0xFF3F4B5C, 0xFFFFFFFF, 0xFF14653A, 0xFF7A4D00, 0xFFA8101C),
        NexusTheme("ocean", "ocean", true, false, 0xFF03161C, 0xFF08262F, 0xFF3F7F8E, 0xFFECFBFF, 0xFFA5CDD6, 0xFF4FE0F0, 0xFF03161C, 0xFF5EE08F, 0xFFFFC857, 0xFFFF9C9C),
        NexusTheme("ocean-light", "ocean", false, false, 0xFFEEF9FB, 0xFFFFFFFF, 0xFF4E7E88, 0xFF06232B, 0xFF355D66, 0xFF0B6573, 0xFFFFFFFF, 0xFF14653A, 0xFF7A4D00, 0xFFA8101C),
        NexusTheme("forest", "forest", true, false, 0xFF06150D, 0xFF0D2618, 0xFF4A8260, 0xFFEDFFF3, 0xFFA9D0B7, 0xFF6FE39A, 0xFF06150D, 0xFF5EE08F, 0xFFFFC857, 0xFFFF9C9C),
        NexusTheme("forest-light", "forest", false, false, 0xFFF1F9F3, 0xFFFFFFFF, 0xFF5A8268, 0xFF0B2314, 0xFF3B5C47, 0xFF146A38, 0xFFFFFFFF, 0xFF14653A, 0xFF7A4D00, 0xFFA8101C),
        NexusTheme("amber", "amber", true, false, 0xFF181005, 0xFF2A1D0A, 0xFF8F7137, 0xFFFFF8E8, 0xFFDDC79A, 0xFFFFC24B, 0xFF1C1200, 0xFF5EE08F, 0xFFFFC857, 0xFFFF9C9C),
        NexusTheme("amber-light", "amber", false, false, 0xFFFDF7EA, 0xFFFFFFFF, 0xFF8A7240, 0xFF261B03, 0xFF665222, 0xFF855500, 0xFFFFFFFF, 0xFF14653A, 0xFF7A4D00, 0xFFA8101C),
        NexusTheme("violet", "violet", true, false, 0xFF100A1F, 0xFF1D1236, 0xFF7560AD, 0xFFF6F0FF, 0xFFC4B4E6, 0xFFC4A6FF, 0xFF170B30, 0xFF5EE08F, 0xFFFFC857, 0xFFFF9C9C),
        NexusTheme("violet-light", "violet", false, false, 0xFFF7F4FD, 0xFFFFFFFF, 0xFF7C6BA8, 0xFF1B1030, 0xFF54457A, 0xFF5B2DB0, 0xFFFFFFFF, 0xFF14653A, 0xFF7A4D00, 0xFFA8101C),
        NexusTheme("ruby", "ruby", true, false, 0xFF1B070C, 0xFF2E0E16, 0xFF9C5262, 0xFFFFF0F2, 0xFFE0B0B9, 0xFFFF97A8, 0xFF2A0610, 0xFF5EE08F, 0xFFFFC857, 0xFFFF9C9C),
        NexusTheme("ruby-light", "ruby", false, false, 0xFFFDF3F4, 0xFFFFFFFF, 0xFF9A6872, 0xFF2A0A11, 0xFF6D3A44, 0xFFA3163A, 0xFFFFFFFF, 0xFF14653A, 0xFF7A4D00, 0xFFA8101C),
        NexusTheme("graphite", "graphite", true, false, 0xFF111111, 0xFF1C1C1C, 0xFF757575, 0xFFF2F2F2, 0xFFBDBDBD, 0xFFE6E6E6, 0xFF111111, 0xFF5EE08F, 0xFFFFC857, 0xFFFF9C9C),
        NexusTheme("graphite-light", "graphite", false, false, 0xFFF2F2F2, 0xFFFFFFFF, 0xFF6E6E6E, 0xFF111111, 0xFF4A4A4A, 0xFF262626, 0xFFFFFFFF, 0xFF14653A, 0xFF7A4D00, 0xFFA8101C),
        NexusTheme("contrast-dark", "contrast", true, true, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE6E6E6, 0xFFFFE600, 0xFF000000, 0xFF00FF85, 0xFFFFD500, 0xFFFF9D9D),
        NexusTheme("contrast-light", "contrast", false, true, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF000000, 0xFF000000, 0xFF1A1A1A, 0xFF00247D, 0xFFFFFFFF, 0xFF004D1F, 0xFF5C3A00, 0xFF8B0000),
    )

    fun isChoice(value: String?): Boolean = value == SYSTEM || all.any { it.id == value }

    /** The theme to paint for a choice; an unknown one behaves as [SYSTEM]. */
    fun resolve(choice: String?, systemDark: Boolean): NexusTheme =
        all.firstOrNull { it.id == choice } ?: all.first { it.id == if (systemDark) "nexuswave" else "nexuswave-light" }
}
