// NEXUSWAVE-ANDROID - the diagrams that can be touched: signal chain, main and backup, network paths, and the gauges.
// They are made of ordinary cards, so a screen reader reads them like any other part of the page.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SpeakerPhone
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import es.electrohobby3d.nexuswave.model.*
import java.text.NumberFormat
import java.util.Locale

/** The link between two boxes: dashes that move while the state is good, still and in the colour of the state otherwise. */
@Composable
internal fun Connector(tone: Tone) {
    val color = toneColor(tone)
    val phase = if (tone == Tone.OK) {
        val transition = rememberInfiniteTransition(label = "flow")
        val moved by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "flow")
        moved
    } else {
        0f
    }
    Canvas(Modifier.fillMaxWidth().height(18.dp).clearAndSetSemantics { }) {
        val dash = 5.dp.toPx()
        drawLine(
            color, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), -phase * dash * 2),
        )
    }
}

private fun stageName(kind: StageKind): Int = when (kind) {
    StageKind.AUDIO -> R.string.stage_audio
    StageKind.RDS -> R.string.stage_rds
    StageKind.MPX -> R.string.stage_mpx
    StageKind.TRANSMITTER -> R.string.stage_tx
}

private fun stageIcon(kind: StageKind): ImageVector = when (kind) {
    StageKind.AUDIO -> Icons.Filled.GraphicEq
    StageKind.RDS -> Icons.Filled.Subtitles
    StageKind.MPX -> Icons.Filled.Waves
    StageKind.TRANSMITTER -> Icons.Filled.CellTower
}

internal fun decimal(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

/** What a stage says in one or a few lines; only what the node reported. */
@Composable
private fun stageLines(kind: StageKind, node: AudioNode, transmitter: Transmitter?): List<String> = when (kind) {
    StageKind.AUDIO -> listOfNotNull(
        decimal(node.levelDbfs) + " dBFS",
        if (node.meters?.silence == true) stringResource(R.string.meter_silence) else null,
        if (node.meters?.clipped == true) stringResource(R.string.meter_clip) else null,
    )
    StageKind.RDS -> if (node.pi.isBlank() && node.ps.isBlank()) emptyList() else listOf(stringResource(R.string.rds_line, node.pi, node.ps))
    StageKind.MPX -> listOfNotNull(
        node.meters?.deviationKhz?.let { stringResource(R.string.meter_deviation) + " " + decimal(it) + " kHz" },
        node.meters?.pilotPercent?.let { stringResource(R.string.meter_pilot) + " " + decimal(it) + " %" },
        node.meters?.rdsPercent?.let { "RDS " + decimal(it) + " %" },
    )
    StageKind.TRANSMITTER -> transmitter?.takeIf { !it.stale }?.let {
        listOfNotNull(
            it.frequencyMhz?.let { mhz -> decimal(mhz) + " MHz" },
            it.powerW?.let { watts -> decimal(watts) + " W" },
            if (it.fault) stringResource(R.string.tx_fault) else null,
            if (it.interlockOpen) stringResource(R.string.tx_interlock) else null,
            if (it.muted) stringResource(R.string.tx_muted) else null,
        )
    }.orEmpty()
}

/**
 * The chain of one node from the audio input to the transmitter. Touching a stage opens what is known of it, with the
 * way to its page when [onOpen] is given for it.
 */
@Composable
internal fun SignalChain(node: AudioNode, transmitter: Transmitter? = null, onOpen: ((StageKind) -> Unit)? = null) {
    var open by rememberSaveable(node.node) { mutableStateOf<StageKind?>(null) }
    val stages = chainStages(node, transmitter)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        stages.forEachIndexed { index, stage ->
            if (index > 0) Connector(stages[index - 1].tone)
            val lines = stageLines(stage.kind, node, transmitter)
            Panel(tone = stage.tone, onClick = { open = stage.kind }) {
                Heading(
                    stageIcon(stage.kind), stringResource(stageName(stage.kind)),
                    if (lines.isEmpty()) stringResource(R.string.stage_unknown) else lines.first(),
                    if (stage.tone == Tone.UNKNOWN) MaterialTheme.colorScheme.primary else toneColor(stage.tone),
                ) {
                    Icon(toneIcon(stage.tone), contentDescription = stringResource(toneWord(stage.tone)), tint = toneColor(stage.tone))
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    open?.let { kind ->
        val stage = stages.first { it.kind == kind }
        val lines = stageLines(kind, node, transmitter)
        DetailDialog(stageIcon(kind), stringResource(stageName(kind)) + " · " + node.node, stage.tone, { open = null }, onOpen?.let { go -> { go(kind) } }) {
            if (lines.isEmpty()) Text(stringResource(R.string.stage_unknown))
            lines.forEach { Text(it) }
            if (kind == StageKind.AUDIO) {
                Text(stringResource(R.string.audio_rtp, node.received, node.lost, node.reordered), style = MaterialTheme.typography.bodySmall)
            }
            if (kind == StageKind.TRANSMITTER && transmitter == null) Text(stringResource(R.string.stage_tx_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** The detail behind a touched part of a diagram. */
@Composable
internal fun DetailDialog(
    icon: ImageVector,
    title: String,
    tone: Tone,
    onDismiss: () -> Unit,
    onOpen: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { IconBadge(icon, if (tone == Tone.UNKNOWN) MaterialTheme.colorScheme.primary else toneColor(tone), 56.dp) },
        title = { Text(title, textAlign = TextAlign.Center) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StateChip(tone)
                content()
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        dismissButton = onOpen?.let { go ->
            {
                TextButton(onClick = {
                    onDismiss()
                    go()
                }) { Text(stringResource(R.string.details)) }
            }
        },
    )
}

/** The two legs of a chain and which one reaches the output. Touching a leg shows why it is as it is. */
@Composable
internal fun RedundancyFlow(chain: Chain) {
    var open by rememberSaveable(chain.id) { mutableStateOf<Leg?>(null) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            chain.legs.forEach { leg ->
                val selected = leg.leg == chain.active
                Panel(tone = healthTone(leg.health), onClick = { open = leg.leg }) {
                    Heading(
                        if (leg.leg == Leg.MAIN) Icons.Filled.Radio else Icons.Filled.SpeakerPhone,
                        stringResource(if (leg.leg == Leg.MAIN) R.string.leg_main else R.string.leg_backup),
                        stringResource(healthWord(leg.health)),
                        toneColor(healthTone(leg.health)), 36.dp,
                    ) {
                        if (selected) Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.chain_selected), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Column(Modifier.width(72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            IconBadge(Icons.Filled.CellTower, size = 48.dp)
            Text(stringResource(R.string.output), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            Text(
                stringResource(if (chain.active == Leg.MAIN) R.string.leg_main else R.string.leg_backup),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
            )
        }
    }
    open?.let { wanted ->
        chain.legs.firstOrNull { it.leg == wanted }?.let { leg ->
            val name = stringResource(if (leg.leg == Leg.MAIN) R.string.leg_main else R.string.leg_backup)
            DetailDialog(Icons.Filled.Radio, "${chain.id} · $name", healthTone(leg.health), { open = null }) {
                Text(stringResource(R.string.leg_line, name, stringResource(healthWord(leg.health))))
                leg.reasons.forEach { Text("• $it") }
            }
        }
    }
}

internal fun healthWord(health: String): Int = when (health) {
    "ok" -> R.string.health_ok
    "degraded" -> R.string.health_degraded
    "failed" -> R.string.health_failed
    else -> R.string.health_unknown
}

private val PATH_METRICS = listOf(
    "sync_error_us" to R.string.net_sync_error, "path_a_missed" to R.string.net_missed_a, "path_b_missed" to R.string.net_missed_b,
    "path_differential_ms" to R.string.net_path_gap,
)

/** Networks A and B reaching one node. Touching it lists every figure the node reports of them. */
@Composable
internal fun NetworkDiagram(node: PathNode) {
    var open by rememberSaveable(node.node) { mutableStateOf(false) }
    val paths = listOf(Triple("path_a_up", "path_a_missed", R.string.net_path_a), Triple("path_b_up", "path_b_missed", R.string.net_path_b))
        .filter { node.metrics[it.first] != null }
    val tone = worstOf(paths.map { pathTone(node.metrics[it.first]) } + if (node.pathDown) listOf(Tone.ALARM) else emptyList())
    Panel(tone = tone, onClick = { open = true }) {
        Heading(Icons.Filled.Router, node.node, stringResource(R.string.net_title), MaterialTheme.colorScheme.primary) {
            Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.details), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        paths.forEach { (up, _, label) ->
            val state = pathTone(node.metrics[up])
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Lan, contentDescription = null, tint = toneColor(state))
                Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                Box(Modifier.weight(1f)) { HorizontalLink(state) }
                StateChip(state, stringResource(if (state == Tone.OK) R.string.net_up else R.string.net_down))
            }
        }
    }
    if (open) {
        DetailDialog(Icons.Filled.Router, node.node, tone, { open = false }) {
            paths.forEach { (up, _, label) ->
                Text(stringResource(R.string.net_line, stringResource(label), stringResource(if (pathTone(node.metrics[up]) == Tone.OK) R.string.net_up else R.string.net_down)))
            }
            PATH_METRICS.forEach { (name, label) ->
                node.metrics[name]?.let { Text(stringResource(R.string.net_line, stringResource(label), NumberFormat.getNumberInstance().format(it))) }
            }
        }
    }
}

@Composable
internal fun HorizontalLink(tone: Tone) {
    val color = toneColor(tone)
    Canvas(Modifier.fillMaxWidth().height(12.dp).clearAndSetSemantics { }) {
        val y = size.height / 2
        val dash = 5.dp.toPx()
        // A silent path is broken in the middle, so that the shape says it too.
        if (tone == Tone.OK) {
            drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        } else {
            drawLine(color, Offset(0f, y), Offset(size.width * 0.4f, y), strokeWidth = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
            drawLine(color, Offset(size.width * 0.6f, y), Offset(size.width, y), strokeWidth = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
        }
    }
}

/** A dial from 0 to [max]. [limit] marks where the value is too high; with no value the dial is empty. */
@Composable
internal fun ArcGauge(label: String, value: Double?, max: Double, unit: String, modifier: Modifier = Modifier, limit: Double? = null) {
    val fill by animateFloatAsState(gaugeFraction(value, max), tween(500), label = "gauge")
    val over = value != null && limit != null && value > limit
    val color = if (over) toneColor(Tone.WARN) else MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val mark = MaterialTheme.colorScheme.onSurface
    val words = if (value == null) stringResource(R.string.state_unknown) else decimal(value) + " " + unit
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = "$label: $words" }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.25f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1.25f).padding(6.dp)) {
                val stroke = 9.dp.toPx()
                val side = minOf(size.width, size.height * 1.15f) - stroke
                val corner = Offset((size.width - side) / 2, stroke / 2)
                drawArc(track, 150f, 240f, false, corner, Size(side, side), style = Stroke(stroke, cap = StrokeCap.Round))
                if (fill > 0f) drawArc(color, 150f, 240f * fill, false, corner, Size(side, side), style = Stroke(stroke, cap = StrokeCap.Round))
                if (limit != null) {
                    drawArc(mark, 150f + 240f * gaugeFraction(limit, max) - 1f, 2f, false, corner, Size(side, side), style = Stroke(stroke + 4.dp.toPx()))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clearAndSetSemantics { }) {
                Text(value?.let(::decimal) ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.clearAndSetSemantics { })
    }
}

@Composable
internal fun GaugeRow(meters: Meters) {
    if (meters.deviationKhz == null && meters.pilotPercent == null && meters.rdsPercent == null) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ArcGauge(stringResource(R.string.meter_deviation), meters.deviationKhz, 100.0, "kHz", Modifier.weight(1f), DEVIATION_LIMIT_KHZ)
        ArcGauge(stringResource(R.string.meter_pilot), meters.pilotPercent, 15.0, "%", Modifier.weight(1f))
        ArcGauge("RDS", meters.rdsPercent, 10.0, "%", Modifier.weight(1f))
    }
}
