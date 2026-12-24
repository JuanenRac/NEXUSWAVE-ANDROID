// NEXUSWAVE-ANDROID - the theme selector.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource

private val familyNames = mapOf(
    "silver" to R.string.theme_silver,
    "ocean" to R.string.theme_ocean,
    "forest" to R.string.theme_forest,
    "amber" to R.string.theme_amber,
    "violet" to R.string.theme_violet,
    "ruby" to R.string.theme_ruby,
    "graphite" to R.string.theme_graphite,
)

/** "NEXUSWAVE - Dark", "High contrast - Light". Dark and light are told in words, not only by the colours. */
@Composable
private fun themeLabel(theme: NexusTheme): String {
    val family = when {
        theme.highContrast -> stringResource(R.string.theme_contrast)
        theme.family == "nexuswave" -> stringResource(R.string.app_name)
        else -> stringResource(familyNames.getValue(theme.family))
    }
    return family + " - " + stringResource(if (theme.dark) R.string.theme_dark else R.string.theme_light)
}

@Composable
fun ThemePicker(choice: String, onChoose: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val system = stringResource(R.string.theme_system)
    val chosen = Themes.all.firstOrNull { it.id == choice }
    val current = if (chosen == null) system else themeLabel(chosen)
    Box {
        OutlinedButton(onClick = { open = true }) { Text(stringResource(R.string.theme) + ": " + current) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val entries = listOf<NexusTheme?>(null) + Themes.all
            entries.forEach { theme ->
                val id = theme?.id ?: Themes.SYSTEM
                val label = if (theme == null) system else themeLabel(theme)
                DropdownMenuItem(
                    // The chosen one carries a mark, so it is not told by colour alone.
                    text = { Text(if (id == choice) "\u2713 $label" else label) },
                    onClick = {
                        open = false
                        onChoose(id)
                    },
                )
            }
        }
    }
}
