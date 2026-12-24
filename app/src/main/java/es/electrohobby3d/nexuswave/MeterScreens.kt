// NEXUSWAVE-ANDROID - the level meters of one node of the audio chain: a dBFS bar with green, amber and red zones and the peak as a
// mark. Only what the node reports is drawn: with nothing, or with readings that stopped coming, the bars are empty.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import es.electrohobby3d.nexuswave.model.*
import kotlinx.coroutines.delay
import java.util.Locale

private val GREEN = Color(0xFF22A85A)
private val AMBER = Color(0xFFE0A100)
private val RED = Color(0xFFE0313F)

/** A reading that has not changed for this long is not shown as current. */
private const val STALE_MS = 10_000L

@Composable
private fun Bar(name: String, level: ChannelLevel?) {
    val none = stringResource(R.string.no_data)
    fun words(value: Double?) = value?.let { String.format(Locale.getDefault(), "%.0f", it) } ?: "—"
    val text = if (level?.rms == null && level?.peak == null) none else "${words(level.rms)} / ${words(level.peak)}"
    val fill by animateFloatAsState(meterFill(level?.rms ?: level?.peak), tween(400), label = "level")
    val mark = meterFill(level?.peak)
    val tick = MaterialTheme.colorScheme.onSurface
    Text("$name · $text", style = MaterialTheme.typography.bodySmall)
    // The line above says the same, so the bar is not read out.
    Canvas(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(3.dp)).clearAndSetSemantics { }) {
        val edges = listOf(0f, meterFill(METER_AMBER_DB), meterFill(METER_RED_DB), 1f)
        listOf(GREEN, AMBER, RED).forEachIndexed { index, colour ->
            val from = edges[index]
            val to = edges[index + 1]
            drawRect(colour.copy(alpha = 0.22f), Offset(size.width * from, 0f), Size(size.width * (to - from), size.height))
            val lit = minOf(fill, to)
            if (lit > from) drawRect(colour, Offset(size.width * from, 0f), Size(size.width * (lit - from), size.height))
        }
        if (level?.peak != null) {
            val width = 3.dp.toPx()
            drawRect(tick, Offset((size.width * mark - width / 2).coerceIn(0f, size.width - width), 0f), Size(width, size.height))
        }
    }
}

/** The meters of a node; [updated] changes with every new reading of it. */
@Composable
fun NodeMeters(node: String, meters: Meters?, updated: Long) {
    var fresh by remember(node) { mutableStateOf(true) }
    LaunchedEffect(node, updated) {
        fresh = true
        delay(STALE_MS)
        fresh = false
    }
    if (meters == null) return
    Text(stringResource(R.string.meter_title), style = MaterialTheme.typography.labelLarge)
    if (!fresh) Text(stringResource(R.string.meter_stale), color = MaterialTheme.colorScheme.error)
    val shown = meters.takeIf { fresh }
    Bar(stringResource(R.string.meter_left), shown?.left)
    Bar(stringResource(R.string.meter_right), shown?.right)
    if (shown?.silence == true) Text(stringResource(R.string.meter_silence), color = MaterialTheme.colorScheme.error)
    if (shown?.clipped == true) Text(stringResource(R.string.meter_clip), color = MaterialTheme.colorScheme.error)
    val composite = listOfNotNull(
        shown?.deviationKhz?.let { stringResource(R.string.meter_deviation) + " " + String.format(Locale.getDefault(), "%.1f kHz", it) },
        shown?.pilotPercent?.let { stringResource(R.string.meter_pilot) + " " + String.format(Locale.getDefault(), "%.1f %%", it) },
        shown?.rdsPercent?.let { "RDS " + String.format(Locale.getDefault(), "%.1f %%", it) },
    )
    if (composite.isNotEmpty()) Text(composite.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
}
