// NEXUSWAVE-ANDROID - first screen.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import android.graphics.Color as SystemColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private fun colorScheme(theme: NexusTheme): ColorScheme {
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val stored = ThemeChoice(this)
        setContent {
            var choice by remember { mutableStateOf(stored.load()) }
            val theme = Themes.resolve(choice, isSystemInDarkTheme())
            // The icons of the system bars follow the theme, not the system.
            LaunchedEffect(theme.dark) {
                val bars = if (theme.dark) {
                    SystemBarStyle.dark(SystemColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(SystemColor.TRANSPARENT, SystemColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            MaterialTheme(colorScheme = colorScheme(theme)) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(32.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.not_configured))
                        Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ThemePicker(choice) {
                            stored.save(it)
                            choice = it
                        }
                    }
                }
            }
        }
    }
}
