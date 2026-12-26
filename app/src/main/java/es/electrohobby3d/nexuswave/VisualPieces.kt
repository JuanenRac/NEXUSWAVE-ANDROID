// NEXUSWAVE-ANDROID - more pictures that can be touched: the FM dial of a transmitter, the severity bar of the alarms, the
// timeline of the emission log, the link to the server and the length of a passphrase.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.HourglassDisabled
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import java.text.DateFormat
import java.util.Date

/** The FM band from end to end with a needle on [mhz]; with none, or one outside the band, the scale has no needle. */
@Composable
private fun FmDial(mhz: Double?) {
    val at = dialFraction(mhz)
    val needle by animateFloatAsState(at ?: 0f, tween(700), label = "needle")
    val scale = MaterialTheme.colorScheme.onSurfaceVariant
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val accent = MaterialTheme.colorScheme.primary
    val words = if (at == null) stringResource(R.string.tx_no_frequency) else decimal(mhz!!) + " MHz"
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "FM: $words" }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (at == null) "\u2014" else decimal(mhz!!) + " MHz", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black,
            color = if (at == null) scale else accent, modifier = Modifier.clearAndSetSemantics { },
        )
        Canvas(Modifier.fillMaxWidth().height(58.dp).clearAndSetSemantics { }) {
            val edge = 14.dp.toPx()
            val wide = size.width - edge * 2
            val base = 34.dp.toPx()
            fun x(value: Double) = edge + wide * ((value - FM_LOW_MHZ) / (FM_HIGH_MHZ - FM_LOW_MHZ)).toFloat()
            drawLine(track, Offset(edge, base), Offset(edge + wide, base), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                color = android.graphics.Color.argb((scale.alpha * 255).toInt(), (scale.red * 255).toInt(), (scale.green * 255).toInt(), (scale.blue * 255).toInt())
                textSize = 11.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
            }
            for (step in 88..108) {
                val long = step % 4 == 0
                drawLine(scale, Offset(x(step.toDouble()), base - if (long) 14.dp.toPx() else 8.dp.toPx()), Offset(x(step.toDouble()), base), strokeWidth = if (long) 2.dp.toPx() else 1.dp.toPx())
                if (long) drawContext.canvas.nativeCanvas.drawText(step.toString(), x(step.toDouble()), base + 18.dp.toPx(), paint)
            }
            if (at != null) {
                val where = edge + wide * needle
                drawLine(accent, Offset(where, 4.dp.toPx()), Offset(where, base + 4.dp.toPx()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(accent, 5.dp.toPx(), Offset(where, 4.dp.toPx()))
            }
        }
    }
}

/** What the node says of its transmitter: the dial, the forward power and what holds it. Read only. */
@Composable
internal fun TransmitterCard(transmitter: Transmitter) {
    val tone = transmitterTone(transmitter)
    val old = transmitter.stale
    Panel(tone = tone, spacing = 10.dp) {
        Heading(Icons.Filled.CellTower, transmitter.node, stringResource(R.string.stage_tx), if (tone == Tone.UNKNOWN) MaterialTheme.colorScheme.primary else toneColor(tone)) {
            StateChip(tone)
        }
        if (old) Fact(Icons.Filled.HourglassDisabled, stringResource(R.string.tx_stale), Tone.WARN)
        // An old report is not drawn as the state of now.
        FmDial(if (old) null else transmitter.frequencyMhz)
        val max = transmitter.maxW?.takeIf { it > 0 }
        val power = transmitter.powerW.takeUnless { old }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ArcGauge(stringResource(R.string.tx_power), power, max ?: maxOf(power ?: 0.0, transmitter.setpointW ?: 0.0, 1.0), "W", Modifier.width(150.dp))
            if (!old) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    transmitter.setpointW?.let { Text(stringResource(R.string.tx_setpoint, decimal(it)), style = MaterialTheme.typography.bodySmall) }
                    max?.let { Text(stringResource(R.string.tx_maximum, decimal(it)), style = MaterialTheme.typography.bodySmall) }
                    if (transmitter.fault) StateChip(Tone.ALARM, stringResource(R.string.tx_fault))
                    if (transmitter.interlockOpen) StateChip(Tone.ALARM, stringResource(R.string.tx_interlock))
                    if (transmitter.muted) StateChip(Tone.WARN, stringResource(R.string.tx_muted), Icons.AutoMirrored.Filled.VolumeOff)
                    if (tone == Tone.OK) StateChip(Tone.OK, stringResource(R.string.tx_clear))
                }
            }
        }
    }
}

private fun severityWord(severity: Severity): Int = when (severity) {
    Severity.INFO -> R.string.severity_info
    Severity.WARNING -> R.string.severity_warning
    Severity.CRITICAL -> R.string.severity_critical
}

/** How the active alarms are shared among the severities: a bar and, below, one button each that shows only those. */
@Composable
internal fun SeveritySummary(alarms: List<Alarm>, chosen: Severity?, onChoose: (Severity?) -> Unit) {
    val counts = Severity.entries.reversed().map { severity -> severity to alarms.count { it.severity == severity } }.filter { it.second > 0 }
    val colors = counts.map { (severity, _) -> if (severity == Severity.INFO) MaterialTheme.colorScheme.primary else toneColor(severityTone(severity)) }
    Panel(spacing = 8.dp) {
        // The buttons below say the same.
        Canvas(Modifier.fillMaxWidth().height(14.dp).clearAndSetSemantics { }) {
            var left = 0f
            val gap = 3.dp.toPx()
            counts.forEachIndexed { index, (_, count) ->
                val wide = (size.width - gap * (counts.size - 1)) * count / alarms.size
                drawRoundRect(colors[index], Offset(left, 0f), Size(wide, size.height), CornerRadius(size.height / 2))
                left += wide + gap
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            counts.forEach { (severity, count) ->
                FilterChip(
                    selected = chosen == severity,
                    onClick = { onChoose(if (chosen == severity) null else severity) },
                    leadingIcon = { Icon(toneIcon(severityTone(severity)), contentDescription = null, tint = if (severity == Severity.INFO) MaterialTheme.colorScheme.primary else toneColor(severityTone(severity))) },
                    label = { Text(stringResource(severityWord(severity)) + " " + count) },
                )
            }
        }
    }
}

private fun laneName(lane: Lane): Int = when (lane) {
    Lane.ON_AIR -> R.string.lane_on_air
    Lane.SILENCE -> R.string.silences_title
    Lane.WARNING -> R.string.warnings_title
}

private fun moment(ms: Long): String = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ms))

/** The last 24 hours in three lanes: on air, silences and warnings. Touching a bar says what it was. */
@Composable
internal fun EmissionTimeline(log: Emission, now: Long = remember(log) { System.currentTimeMillis() }) {
    val spans = timelineOf(log, now)
    if (spans.isEmpty()) return
    var picked by remember(log) { mutableStateOf<Span?>(null) }
    SectionTitle(Icons.Filled.Timeline, stringResource(R.string.timeline_title))
    Panel(spacing = 8.dp) {
        Lane.entries.filter { lane -> spans.any { it.lane == lane } }.forEach { lane ->
            val color = when (lane) {
                Lane.ON_AIR -> toneColor(Tone.OK)
                Lane.SILENCE -> toneColor(Tone.ALARM)
                Lane.WARNING -> toneColor(Tone.WARN)
            }
            val icon = when (lane) {
                Lane.ON_AIR -> Icons.Filled.CellTower
                Lane.SILENCE -> Icons.AutoMirrored.Filled.VolumeOff
                Lane.WARNING -> Icons.Filled.Campaign
            }
            Fact(icon, stringResource(laneName(lane)))
            val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            val mark = MaterialTheme.colorScheme.onSurface
            // The log below lists the same, so the drawing is not read out.
            Canvas(
                Modifier.fillMaxWidth().height(28.dp)
                    .pointerInput(log, lane) { detectTapGestures { picked = spanAt(spans, lane, it.x / size.width) } }
                    .clearAndSetSemantics { },
            ) {
                drawRoundRect(track, size = size, cornerRadius = CornerRadius(6.dp.toPx()))
                spans.filter { it.lane == lane }.forEach {
                    val wide = ((it.to - it.from) * size.width).coerceAtLeast(3.dp.toPx())
                    val left = (it.from * size.width).coerceAtMost(size.width - wide)
                    drawRoundRect(color, Offset(left, 0f), Size(wide, size.height), CornerRadius(4.dp.toPx()))
                    if (it == picked) drawRect(mark, Offset(left, size.height - 4.dp.toPx()), Size(wide, 4.dp.toPx()))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("\u221224 h", style = MaterialTheme.typography.labelSmall)
            Text("\u221212 h", style = MaterialTheme.typography.labelSmall)
            Text("0 h", style = MaterialTheme.typography.labelSmall)
        }
        val span = picked
        if (span == null) {
            Fact(Icons.Filled.TouchApp, stringResource(R.string.timeline_touch))
        } else {
            val (name, start, end) = when (span.lane) {
                Lane.ON_AIR -> log.entries[span.index].let { Triple(it.source, it.startMs, it.endMs) }
                Lane.SILENCE -> log.silences[span.index].let { Triple(it.node, it.startMs, it.endMs) }
                Lane.WARNING -> log.warnings[span.index].let { Triple(it.node, it.startMs, it.endMs) }
            }
            Fact(Icons.Filled.TouchApp, name + " \u00b7 " + moment(start) + " \u2013 " + (end?.let(::moment) ?: stringResource(R.string.emission_now)))
        }
    }
}

/** The phone, the link and the server. */
@Composable
internal fun ServerLink(view: LinkView) {
    val tone = stateTone(view.connection)
    val words = stringResource(stateText(view.connection))
    Panel(tone = tone) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconBadge(Icons.Filled.PhoneAndroid, size = 48.dp)
            Box(Modifier.weight(1f)) { HorizontalLink(tone) }
            IconBadge(Icons.Filled.Dns, if (tone == Tone.UNKNOWN) MaterialTheme.colorScheme.primary else toneColor(tone), 48.dp)
        }
        Fact(stateIcon(view.connection), words, tone.takeIf { it != Tone.UNKNOWN })
    }
}

/** How far a passphrase is from the shortest one the server takes. */
@Composable
internal fun PassphraseMeter(length: Int) {
    val enough = length >= PASSPHRASE_MIN
    val color = toneColor(if (enough) Tone.OK else Tone.WARN)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Filled.Key, contentDescription = null, tint = color)
        LinearProgressIndicator(progress = { (length.toFloat() / PASSPHRASE_MIN).coerceAtMost(1f) }, modifier = Modifier.weight(1f).height(8.dp), color = color)
        Text("${minOf(length, PASSPHRASE_MIN)} / $PASSPHRASE_MIN", style = MaterialTheme.typography.labelMedium)
    }
}
