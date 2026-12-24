// NEXUSWAVE-ANDROID - the Material colours of a theme.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

fun colorScheme(theme: NexusTheme): ColorScheme {
    val base = if (theme.dark) darkColorScheme() else lightColorScheme()
    val panel = Color(theme.panel)
    return base.copy(
        primary = Color(theme.accent),
        onPrimary = Color(theme.onAccent),
        secondary = Color(theme.accent),
        onSecondary = Color(theme.onAccent),
        background = Color(theme.bg),
        onBackground = Color(theme.text),
        surface = Color(theme.bg),
        onSurface = Color(theme.text),
        surfaceVariant = panel,
        onSurfaceVariant = Color(theme.muted),
        // Menus and cards take their ground from these.
        surfaceContainer = panel,
        surfaceContainerLow = panel,
        surfaceContainerHigh = panel,
        outline = Color(theme.line),
        outlineVariant = Color(theme.line),
        error = Color(theme.error),
        onError = Color(theme.bg),
    )
}
