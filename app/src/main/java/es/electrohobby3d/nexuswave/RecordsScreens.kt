// NEXUSWAVE-ANDROID - the history of readings and the emission log. Read only; simulated data is said.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
    records.notice?.let { Text(stringResource(noticeText(it), ""), color = MaterialTheme.colorScheme.error) }
    if (records.busy) Text(stringResource(R.string.working))
}

/** The line of the mean with the band between the lowest and the highest of each span. */
@Composable
private fun Chart(series: Series) {
    val low = series.low ?: return
    val high = series.high ?: return
    val span = (high - low).takeIf { it > 0 } ?: 1.0
    val line = MaterialTheme.colorScheme.primary
    val band = line.copy(alpha = 0.25f)
    val grid = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Canvas(Modifier.fillMaxWidth().height(120.dp).clearAndSetSemantics { }) {
        val first = series.points.first().atMs
        val total = (series.points.last().atMs - first).coerceAtLeast(1)
        val width = if (series.points.size > 1) size.width / (series.points.size - 1) else size.width
        fun y(value: Double) = (size.height * (1 - (value - low) / span)).toFloat()
        listOf(0f, size.height / 2, size.height).forEach { drawLine(grid, Offset(0f, it), Offset(size.width, it)) }
        val path = Path()
        series.points.forEachIndexed { index, point ->
            val x = size.width * (point.atMs - first) / total
            drawLine(band, Offset(x, y(point.min)), Offset(x, y(point.max)), strokeWidth = maxOf(width, 2f))
            if (index == 0) path.moveTo(x, y(point.mean)) else path.lineTo(x, y(point.mean))
        }
        drawPath(path, line, style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
fun HistoryPage(records: RecordsController) {
    var chosen by rememberSaveable { mutableStateOf("") }
    var hours by rememberSaveable { mutableStateOf(24) }
    var open by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(records) { records.refreshIndex() }
    Problem(records)
    OutlinedButton(enabled = !records.busy, onClick = { records.refreshIndex() }) { Text(stringResource(R.string.refresh)) }
    val index = records.index ?: return
    Text(stringResource(R.string.history_kept, index.retentionHours.toInt()), style = MaterialTheme.typography.bodySmall)
    val node = chosen.takeIf { it in index.nodes } ?: index.nodes.firstOrNull()
    if (node == null) {
        Text(stringResource(R.string.history_none))
        return
    }
    SettingsCard(stringResource(R.string.history_choose)) {
        Box {
            OutlinedButton(onClick = { open = true }) { Text(node) }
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
        Button(enabled = !records.busy, onClick = { records.showHistory(node, hours) }) { Text(stringResource(R.string.refresh)) }
    }
    val series = records.series ?: return
    if (series.isEmpty()) Text(stringResource(R.string.history_none))
    series.forEach {
        SettingsCard("${it.kind} · ${it.metric}") {
            if (it.simulated) Text(stringResource(R.string.simulated_data), color = MaterialTheme.colorScheme.tertiary)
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
    OutlinedButton(enabled = !records.busy, onClick = { records.refreshEmission() }) { Text(stringResource(R.string.refresh)) }
    AlertSettings(records, account)
    val log = records.emission ?: return
    if (!log.available) Text(stringResource(R.string.emission_unavailable))
    if (log.simulated) Text(stringResource(R.string.simulated_data), color = MaterialTheme.colorScheme.tertiary)
    if (log.available && log.entries.isEmpty()) Text(stringResource(R.string.emission_none))
    log.entries.forEach { entry ->
        SettingsCard(entry.source) {
            if (entry.profile.isNotEmpty()) Text(entry.profile)
            val end = entry.endMs?.let(::moment) ?: stringResource(R.string.emission_now)
            Text(moment(entry.startMs) + " – " + end)
            val told = listOfNotNull(
                entry.reason.ifEmpty { null }, entry.by.ifEmpty { null },
                if (entry.interrupted) stringResource(R.string.emission_interrupted) else null,
            )
            if (told.isNotEmpty()) Text(told.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
    }
    WarningLog(log.warnings)
    // What the nodes report, real or simulated.
    if (log.silences.isNotEmpty()) Text(stringResource(R.string.silences_title), style = MaterialTheme.typography.titleMedium)
    log.silences.forEach { silence ->
        SettingsCard(silence.node) {
            val end = silence.endMs?.let(::moment) ?: stringResource(R.string.emission_now)
            Text(moment(silence.startMs) + " – " + end)
            val told = listOfNotNull(
                if (silence.simulated) stringResource(R.string.simulated_data) else null,
                if (silence.interrupted) stringResource(R.string.emission_interrupted) else null,
            )
            if (told.isNotEmpty()) Text(told.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
    }
}
