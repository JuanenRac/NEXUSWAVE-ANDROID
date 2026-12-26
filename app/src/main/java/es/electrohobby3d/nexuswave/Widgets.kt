// NEXUSWAVE-ANDROID - the pieces the screens are made of: cards, badges, tiles, chips and empty states.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.foundation.border
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.electrohobby3d.nexuswave.model.SIMULATED_TAG
import es.electrohobby3d.nexuswave.model.Tone

/** The theme that is painted, for the colours of "normal", "check" and "alarm". */
val LocalNexusTheme = staticCompositionLocalOf { Themes.all.first() }

@Composable
internal fun toneColor(tone: Tone): Color = when (tone) {
    Tone.OK -> Color(LocalNexusTheme.current.ok)
    Tone.WARN -> Color(LocalNexusTheme.current.warn)
    Tone.ALARM -> Color(LocalNexusTheme.current.error)
    Tone.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
}

internal fun toneIcon(tone: Tone): ImageVector = when (tone) {
    Tone.OK -> Icons.Filled.CheckCircle
    Tone.WARN -> Icons.Filled.Warning
    Tone.ALARM -> Icons.Filled.Error
    Tone.UNKNOWN -> Icons.AutoMirrored.Filled.HelpOutline
}

internal fun toneWord(tone: Tone): Int = when (tone) {
    Tone.OK -> R.string.state_ok
    Tone.WARN -> R.string.state_warn
    Tone.ALARM -> R.string.state_alarm
    Tone.UNKNOWN -> R.string.state_unknown
}

/** A card. [tone] gives it a coloured edge; with [onClick] the whole card is one button. */
@Composable
internal fun Panel(
    modifier: Modifier = Modifier,
    tone: Tone? = null,
    onClick: (() -> Unit)? = null,
    spacing: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val edge = if (tone == null || tone == Tone.UNKNOWN) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f) else toneColor(tone)
    val border = BorderStroke(if (tone == null || tone == Tone.UNKNOWN) 1.dp else 2.dp, edge)
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer, contentColor = MaterialTheme.colorScheme.onSurface)
    val shape = RoundedCornerShape(18.dp)
    val body: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
    if (onClick == null) {
        Card(modifier.fillMaxWidth(), shape = shape, colors = colors, border = border, content = body)
    } else {
        Card(onClick, modifier.fillMaxWidth().semantics { role = Role.Button }, shape = shape, colors = colors, border = border, content = body)
    }
}

/** An icon on a soft disc of its colour. It only decorates: the words beside it say the same. */
@Composable
internal fun IconBadge(icon: ImageVector, color: Color = MaterialTheme.colorScheme.primary, size: Dp = 44.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.56f))
    }
}

/** The head of a card: a badge, a title, a line under it and whatever goes on the right. */
@Composable
internal fun Heading(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 40.dp,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconBadge(icon, color, size)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrEmpty()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

/** The title of a page or of a part of it. */
@Composable
internal fun ScreenTitle(icon: ImageVector, title: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(icon)
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun SectionTitle(icon: ImageVector, title: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

/** A state: an icon, a word and a colour, so that it is never told by colour alone. */
@Composable
internal fun StateChip(tone: Tone, label: String = stringResource(toneWord(tone)), icon: ImageVector = toneIcon(tone)) {
    val color = toneColor(tone)
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** What is not real is said wherever it is shown: one amber S in the top bar; holding it says so in words. */
@Composable
internal fun SimulatedMark() {
    var held by remember { mutableStateOf(false) }
    val words = stringResource(R.string.simulated_data)
    Box(
        Modifier.testTag(SIMULATED_TAG).size(28.dp).background(Color(0xFFFFC107), CircleShape)
            .semantics { contentDescription = words }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    held = true
                    tryAwaitRelease()
                    held = false
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("S", style = MaterialTheme.typography.titleSmall, color = Color(0xFF1A1A1A))
        if (held) {
            Popup(alignment = Alignment.TopEnd, offset = IntOffset(0, with(LocalDensity.current) { 36.dp.roundToPx() })) {
                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, toneColor(Tone.WARN))) {
                    Text(words, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

/** A line with a small icon, for the facts of a card. */
@Composable
internal fun Fact(icon: ImageVector, text: String, tone: Tone? = null) {
    val color = if (tone == null) MaterialTheme.colorScheme.onSurfaceVariant else toneColor(tone)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = if (tone == null) MaterialTheme.colorScheme.onSurface else color)
    }
}

/** Nothing to show, or something went wrong: a large icon and the words. */
@Composable
internal fun EmptyState(icon: ImageVector, text: String, tone: Tone = Tone.UNKNOWN) {
    Panel(tone = tone, spacing = 10.dp) {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            IconBadge(icon, toneColor(tone), 72.dp)
            Text(text, textAlign = TextAlign.Center)
        }
    }
}

/** A figure with its icon and its name; it opens the page it sums up. */
@Composable
internal fun StatTile(icon: ImageVector, value: String, label: String, tone: Tone, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val color = if (tone == Tone.UNKNOWN) MaterialTheme.colorScheme.primary else toneColor(tone)
    Panel(modifier, tone = tone.takeIf { it == Tone.WARN || it == Tone.ALARM }, onClick = onClick, spacing = 4.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconBadge(icon, color, 36.dp)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A large button of a menu: the icon above the words. */
@Composable
internal fun MenuTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Panel(modifier.heightIn(min = 104.dp), onClick = onClick) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBadge(icon, size = 52.dp)
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

/** Two tiles in each row, all of a row as tall as the taller one. */
@Composable
internal fun TileGrid(tiles: List<@Composable (Modifier) -> Unit>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tile -> tile(Modifier.weight(1f).fillMaxHeight()) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** An outlined button with its icon, at least as tall as a finger needs. */
@Composable
internal fun IconTextButton(icon: ImageVector, text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color? = null, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 48.dp)) {
        Icon(icon, contentDescription = null, tint = if (enabled && color != null) color else androidx.compose.material3.LocalContentColor.current, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, textAlign = TextAlign.Center)
    }
}
