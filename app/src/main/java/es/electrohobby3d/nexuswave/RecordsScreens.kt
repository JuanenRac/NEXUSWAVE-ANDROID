// NEXUSWAVE-ANDROID - the history of readings and the emission log. Read only; simulated data is said.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import es.electrohobby3d.nexuswave.model.*
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val PERIODS = listOf(1 to R.string.period_hour, 6 to R.string.period_6h, 24 to R.string.period_day)

private fun number(value: Double): String = String.format(Locale.getDefault(), "%.2f", value)

private fun moment(ms: Long): String = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ms))

@Composable
private fun Problem(records: RecordsController) {
    records.notice?.let { EmptyState(Icons.Filled.CloudOff, stringResource(noticeText(it), ""), Tone.ALARM) }
    if (records.busy) {
        Text(stringResource(R.string.working))
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

/**
 * The line of the mean over an area, with the band between the lowest and the highest of each span. Touching or dragging
 * over it says the reading of that moment.
 */
@Composable
private fun Chart(series: Series) {
    val low = series.low ?: return
    val high = series.high ?: return
    val span = (high - low).takeIf { it > 0 } ?: 1.0
    val line = MaterialTheme.colorScheme.primary
    val band = line.copy(alpha = 0.25f)
    val grid = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val cursor = MaterialTheme.colorScheme.onSurface
    var picked by remember(series) { mutableStateOf<Int?>(null) }
    val first = series.points.first().atMs
    val total = (series.points.last().atMs - first).coerceAtLeast(1)
    Text(number(high), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    // The figures and the touched reading are written around it, so the drawing itself is not read out.
    Canvas(
        Modifier.fillMaxWidth().height(160.dp)
            .pointerInput(series) { detectTapGestures { picked = nearestPoint(series.points, it.x / size.width) } }
            .pointerInput(series) { detectHorizontalDragGestures { change, _ -> picked = nearestPoint(series.points, change.position.x / size.width) } }
            .clearAndSetSemantics { },
    ) {
        val width = if (series.points.size > 1) size.width / (series.points.size - 1) else size.width
        fun x(at: Long) = size.width * (at - first) / total
        fun y(value: Double) = (size.height * (1 - (value - low) / span)).toFloat()
        listOf(0f, size.height / 2, size.height).forEach { drawLine(grid, Offset(0f, it), Offset(size.width, it)) }
        val path = Path()
        val area = Path()
        series.points.forEachIndexed { index, point ->
            drawLine(band, Offset(x(point.atMs), y(point.min)), Offset(x(point.atMs), y(point.max)), strokeWidth = maxOf(width, 2f))
            if (index == 0) {
                path.moveTo(x(point.atMs), y(point.mean))
                area.moveTo(x(point.atMs), size.height)
            } else {
                path.lineTo(x(point.atMs), y(point.mean))
            }
            area.lineTo(x(point.atMs), y(point.mean))
        }
        area.lineTo(x(series.points.last().atMs), size.height)
        area.close()
        drawPath(area, Brush.verticalGradient(listOf(line.copy(alpha = 0.3f), Color.Transparent)))
        drawPath(path, line, style = Stroke(width = 2.dp.toPx()))
        picked?.let { index ->
            val point = series.points[index]
            drawLine(cursor, Offset(x(point.atMs), 0f), Offset(x(point.atMs), size.height), strokeWidth = 1.5.dp.toPx())
            drawCircle(cursor, 5.dp.toPx(), Offset(x(point.atMs), y(point.mean)))
        }
    }
    Text(number(low), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val point = picked?.let(series.points::getOrNull)
    if (point == null) {
        Fact(Icons.Filled.TouchApp, stringResource(R.string.chart_touch))
    } else {
        Fact(Icons.Filled.TouchApp, stringResource(R.string.chart_at, moment(point.atMs), number(point.mean)))
    }
}

@Composable
fun HistoryPage(records: RecordsController) {
    var chosen by rememberSaveable { mutableStateOf("") }
    var hours by rememberSaveable { mutableStateOf(24) }
    var open by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(records) { records.refreshIndex() }
    Problem(records)
    IconTextButton(Icons.Filled.Refresh, stringResource(R.string.refresh), enabled = !records.busy) { records.refreshIndex() }
    val index = records.index ?: return
    Fact(Icons.Filled.Schedule, stringResource(R.string.history_kept, index.retentionHours.toInt()))
    val node = chosen.takeIf { it in index.nodes } ?: index.nodes.firstOrNull()
    if (node == null) {
        EmptyState(Icons.Filled.Inbox, stringResource(R.string.history_none))
        return
    }
    SettingsCard(stringResource(R.string.history_choose), Icons.Filled.Memory) {
        Box {
            IconTextButton(Icons.Filled.Memory, node) { open = true }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                index.nodes.forEach { id ->
                    DropdownMenuItem(text = { Text(id) }, onClick = {
                        open = false
                        chosen = id
                    })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PERIODS.forEach { (value, text) -> FilterChip(selected = hours == value, onClick = { hours = value }, label = { Text(stringResource(text)) }) }
        }
        Button(enabled = !records.busy, onClick = { records.showHistory(node, hours) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null)
            Text("  " + stringResource(R.string.refresh))
        }
    }
    val series = records.series ?: return
    if (series.isEmpty()) EmptyState(Icons.Filled.Inbox, stringResource(R.string.history_none))
    series.forEach {
        SettingsCard("${it.kind} · ${it.metric}", Icons.AutoMirrored.Filled.ShowChart) {
            if (it.simulated) SimulatedChip()
            StatTile(Icons.Filled.Schedule, number(it.points.last().mean), stringResource(R.string.last_value), Tone.UNKNOWN)
            Chart(it)
            Text(stringResource(R.string.history_range, number(it.low ?: 0.0), number(it.high ?: 0.0)))
            Text(moment(it.points.first().atMs) + " – " + moment(it.points.last().atMs), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun EmissionPage(records: RecordsController, account: AccountController) {
    LaunchedEffect(records) { records.refreshEmission() }
    Problem(records)
    IconTextButton(Icons.Filled.Refresh, stringResource(R.string.refresh), enabled = !records.busy) { records.refreshEmission() }
    AlertSettings(records, account)
    val log = records.emission ?: return
    if (!log.available) EmptyState(Icons.Filled.PowerOff, stringResource(R.string.emission_unavailable))
    if (log.simulated) SimulatedChip()
    if (log.available && log.entries.isEmpty()) EmptyState(Icons.Filled.Inbox, stringResource(R.string.emission_none))
    log.entries.forEach { entry ->
        val on = entry.endMs == null
        Panel(tone = if (on) Tone.OK else null) {
            Heading(Icons.Filled.CellTower, entry.source, entry.profile, if (on) toneColor(Tone.OK) else MaterialTheme.colorScheme.primary)
            if (on) StateChip(Tone.OK, stringResource(R.string.emission_now))
            val end = entry.endMs?.let(::moment) ?: stringResource(R.string.emission_now)
            Fact(Icons.Filled.Schedule, moment(entry.startMs) + " – " + end)
            val told = listOfNotNull(
                entry.reason.ifEmpty { null }, entry.by.ifEmpty { null },
                if (entry.interrupted) stringResource(R.string.emission_interrupted) else null,
            )
            if (told.isNotEmpty()) Text(told.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
    }
    WarningLog(log.warnings)
    // What the nodes report, real or simulated.
    if (log.silences.isNotEmpty()) SectionTitle(Icons.AutoMirrored.Filled.VolumeOff, stringResource(R.string.silences_title))
    log.silences.forEach { silence ->
        Panel(tone = if (silence.endMs == null) Tone.ALARM else null) {
            Heading(Icons.AutoMirrored.Filled.VolumeOff, silence.node, size = 36.dp)
            val end = silence.endMs?.let(::moment) ?: stringResource(R.string.emission_now)
            Fact(Icons.Filled.Schedule, moment(silence.startMs) + " – " + end)
            if (silence.simulated) SimulatedChip()
            if (silence.interrupted) Text(stringResource(R.string.emission_interrupted), style = MaterialTheme.typography.bodySmall)
        }
    }
}
