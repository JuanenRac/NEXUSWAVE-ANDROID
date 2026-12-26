// NEXUSWAVE-ANDROID - the level meters of one node of the audio chain: a segmented dBFS bar with green, amber and red zones, the
// peak held for a moment, and dials for the composite. Only what the node reports is drawn: with nothing, or with readings that
// stopped coming, the bars are empty.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.HourglassDisabled
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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

private const val SEGMENTS = 36
private const val HOLD_MS = 1_200L

@Composable
internal fun Bar(name: String, level: ChannelLevel?) {
    val none = stringResource(R.string.no_data)
    fun words(value: Double?) = value?.let { String.format(Locale.getDefault(), "%.0f", it) } ?: "—"
    val text = if (level?.rms == null && level?.peak == null) none else "${words(level.rms)} / ${words(level.peak)}"
    val fill by animateFloatAsState(meterFill(level?.rms ?: level?.peak), tween(400), label = "level")
    val peak = meterFill(level?.peak)
    // The highest peak stays a moment and then falls to the current one.
    val held = remember { Animatable(0f) }
    LaunchedEffect(peak, level == null) {
        if (level?.peak == null || peak >= held.value) {
            held.snapTo(peak)
        } else {
            delay(HOLD_MS)
            held.animateTo(peak, tween(600))
        }
    }
    val tick = MaterialTheme.colorScheme.onSurface
    Text("$name · $text", style = MaterialTheme.typography.bodySmall)
    // The line above says the same, so the bar is not read out.
    Canvas(Modifier.fillMaxWidth().height(20.dp).clearAndSetSemantics { }) {
        val gap = 2.dp.toPx()
        val width = (size.width - gap * (SEGMENTS - 1)) / SEGMENTS
        val amber = meterFill(METER_AMBER_DB)
        val red = meterFill(METER_RED_DB)
        repeat(SEGMENTS) { index ->
            val from = index / SEGMENTS.toFloat()
            val colour = if (from >= red) RED else if (from >= amber) AMBER else GREEN
            drawRoundRect(
                if (fill > from) colour else colour.copy(alpha = 0.2f), Offset(index * (width + gap), 0f), Size(width, size.height),
                CornerRadius(2.dp.toPx()),
            )
        }
        if (level?.peak != null) {
            val mark = 3.dp.toPx()
            drawRect(tick, Offset((size.width * held.value - mark / 2).coerceIn(0f, size.width - mark), 0f), Size(mark, size.height))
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
    if (!fresh) Fact(Icons.Filled.HourglassDisabled, stringResource(R.string.meter_stale), Tone.ALARM)
    val shown = meters.takeIf { fresh }
    Bar(stringResource(R.string.meter_left), shown?.left)
    Bar(stringResource(R.string.meter_right), shown?.right)
    if (shown?.silence == true) Fact(Icons.AutoMirrored.Filled.VolumeOff, stringResource(R.string.meter_silence), Tone.ALARM)
    if (shown?.clipped == true) Fact(Icons.Filled.ContentCut, stringResource(R.string.meter_clip), Tone.WARN)
    shown?.let { GaugeRow(it) }
}
