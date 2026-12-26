// NEXUSWAVE-ANDROID - alarms, audio and RDS, main and backup chains and orders. Every order asks to be confirmed.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

/** Date and time as the telephone writes them. */
private fun timeText(ms: Long): String = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(ms))

private fun severityText(severity: Severity): Int = when (severity) {
    Severity.INFO -> R.string.severity_info
    Severity.WARNING -> R.string.severity_warning
    Severity.CRITICAL -> R.string.severity_critical
}

private fun legText(leg: Leg): Int = if (leg == Leg.MAIN) R.string.leg_main else R.string.leg_backup

private fun orderText(kind: OrderKind): Int = when (kind) {
    OrderKind.IDENTIFY -> R.string.order_identify
    OrderKind.RESTART -> R.string.order_restart
    OrderKind.START -> R.string.order_start
    OrderKind.STOP -> R.string.order_stop
}

private fun orderIcon(kind: OrderKind) = when (kind) {
    OrderKind.IDENTIFY -> Icons.Filled.Fingerprint
    OrderKind.RESTART -> Icons.Filled.RestartAlt
    OrderKind.START -> Icons.Filled.PlayArrow
    OrderKind.STOP -> Icons.Filled.Stop
}

private fun statusText(status: String): Int = when (status) {
    "sent" -> R.string.status_sent
    "acknowledged" -> R.string.status_acknowledged
    "done" -> R.string.status_done
    "rejected" -> R.string.status_rejected
    "failed" -> R.string.status_failed
    "timed_out" -> R.string.status_timed_out
    else -> R.string.health_unknown
}

private fun statusTone(status: String): Tone = when (status) {
    "done" -> Tone.OK
    "rejected", "failed" -> Tone.ALARM
    "timed_out" -> Tone.WARN
    else -> Tone.UNKNOWN
}

/** Old or missing data is said, and nothing is offered about it. */
@Composable
private fun <T> Current(view: LinkView, data: T?, missing: Int, content: @Composable (T) -> Unit) {
    when {
        view.answer?.locked == true -> EmptyState(Icons.Filled.Lock, stringResource(R.string.data_locked), Tone.WARN)
        view.connection != Connection.CONNECTED -> EmptyState(Icons.Filled.CloudOff, stringResource(R.string.no_data))
        data == null -> EmptyState(Icons.Filled.Visibility, stringResource(missing))
        else -> content(data)
    }
}

@Composable
fun AlarmsPage(view: LinkView, account: AccountController) {
    val language = stringResource(R.string.catalogue_language)
    var asking by remember(account.session) { mutableStateOf<Alarm?>(null) }
    Current(view, view.answer?.alarms, R.string.not_offered) { alarms ->
        if (alarms.active.isEmpty()) EmptyState(Icons.Filled.CheckCircle, stringResource(R.string.no_alarms), Tone.OK)
        var chosen by rememberSaveable { mutableStateOf<Severity?>(null) }
        if (alarms.active.isNotEmpty()) SeveritySummary(alarms.active, chosen) { chosen = it }
        shownAlarms(alarms.active, chosen).forEach { alarm ->
            val text = AlarmCatalogue.text(alarm.code, language)
            val tone = severityTone(alarm.severity)
            Panel(tone = tone) {
                Heading(
                    Icons.Filled.NotificationsActive, text.title,
                    stringResource(severityText(alarm.severity)) + " · " + alarm.node,
                    if (tone == Tone.UNKNOWN) MaterialTheme.colorScheme.primary else toneColor(tone),
                )
                if (text.action.isNotEmpty()) Fact(Icons.Filled.Build, text.action)
                val reading = readingOf(alarm.message)
                if (reading.text.isNotEmpty()) Fact(Icons.Filled.Speed, stringResource(R.string.alarm_reading, reading.text))
                if (alarm.sinceMs > 0) Fact(Icons.Filled.Schedule, stringResource(R.string.alarm_since, timeText(alarm.sinceMs)))
                if (alarm.acknowledged) {
                    Fact(Icons.Filled.ThumbUp, stringResource(R.string.acknowledged_by, alarm.acknowledgedBy.ifEmpty { "-" }), Tone.OK)
                } else if (Right.ACKNOWLEDGE in account.rights) {
                    IconTextButton(Icons.Filled.ThumbUp, stringResource(R.string.acknowledge), Modifier.fillMaxWidth(), !account.busy) { asking = alarm }
                }
            }
        }
        if (alarms.history.isNotEmpty()) SectionTitle(Icons.Filled.History, stringResource(R.string.history))
        alarms.history.take(10).forEachIndexed { index, it ->
            val (kind, icon, tone) = when (it.kind) {
                "raised" -> Triple(R.string.kind_raised, Icons.Filled.NotificationsActive, severityTone(it.severity))
                "acknowledged" -> Triple(R.string.kind_acknowledged, Icons.Filled.ThumbUp, Tone.UNKNOWN)
                else -> Triple(R.string.kind_cleared, Icons.Filled.NotificationsNone, Tone.OK)
            }
            val told = mutableListOf<String>()
            if (it.atMs > 0) told += timeText(it.atMs)
            if (it.actor.isNotEmpty()) told += stringResource(R.string.acknowledged_by, it.actor)
            lastedMs(alarms.history, index)?.let { ms -> told += stringResource(R.string.alarm_lasted, durationText(ms)) }
            Panel {
                Heading(
                    icon, stringResource(R.string.alarm_line, stringResource(kind), it.node, AlarmCatalogue.text(it.code, language).title),
                    told.joinToString(" \u00b7 "), if (tone == Tone.UNKNOWN) MaterialTheme.colorScheme.primary else toneColor(tone), 32.dp,
                )
            }
        }
    }
    asking?.let { alarm ->
        Confirm(stringResource(R.string.acknowledge_confirm, AlarmCatalogue.text(alarm.code, language).title, alarm.node), {
            asking = null
            account.acknowledge(alarm)
        }, { asking = null })
    }
}

/** The level of one node as it has been read since this page was opened. */
@Composable
private fun LevelTrend(node: AudioNode) {
    val stamp = "${node.updatedMs}:${node.received}:${node.levelDbfs}"
    var trail by remember(node.node) { mutableStateOf(Trail()) }
    LaunchedEffect(node.node, stamp) { trail = trail.add(stamp, node.levelDbfs) }
    if (trail.values.size < 2) return
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    Text(stringResource(R.string.trend_title), style = MaterialTheme.typography.labelMedium)
    Canvas(Modifier.fillMaxWidth().height(56.dp).clearAndSetSemantics { }) {
        listOf(0f, size.height / 2, size.height).forEach { drawLine(grid, Offset(0f, it), Offset(size.width, it)) }
        val path = Path()
        trail.values.forEachIndexed { index, value ->
            val x = size.width * index / (trail.values.size - 1)
            val y = size.height * (1f - meterFill(value))
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, line, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun AudioPage(view: LinkView) {
    val meters = featureOn(Feature.METERS)
    Current(view, view.answer?.audio, R.string.not_offered) { chain ->
        if (chain.nodes.isEmpty()) EmptyState(Icons.Filled.GraphicEq, stringResource(R.string.no_audio))
        chain.nodes.forEach {
            SectionTitle(Icons.Filled.Memory, it.node)
            SignalChain(it)
            Panel {
                if (meters) NodeMeters(it.node, it.meters, it.updatedMs)
                Fact(Icons.Filled.GraphicEq, stringResource(R.string.audio_level, it.levelDbfs, it.driftPpm))
                LevelTrend(it)
                Fact(Icons.Filled.Router, stringResource(R.string.audio_rtp, it.received, it.lost, it.reordered), if (it.lost > 0) Tone.WARN else null)
                Fact(
                    Icons.Filled.Speed,
                    stringResource(
                        when {
                            !it.limiterEnabled -> R.string.limiter_off
                            it.limiterActive -> R.string.limiter_active
                            else -> R.string.limiter_idle
                        },
                    ),
                    if (it.limiterEnabled && it.limiterActive) Tone.WARN else null,
                )
            }
        }
    }
    NetworkPaths(view)
}

/** The two network paths of the nodes that report them; nothing when no node does. */
@Composable
private fun NetworkPaths(view: LinkView) {
    val nodes = view.answer?.network
    if (view.connection != Connection.CONNECTED || nodes.isNullOrEmpty()) return
    SectionTitle(Icons.Filled.Router, stringResource(R.string.net_title))
    if (nodes.any { it.pathDown }) Fact(Icons.Filled.CloudOff, stringResource(R.string.net_path_down), Tone.ALARM)
    nodes.forEach { NetworkDiagram(it) }
}

@Composable
fun RedundancyPage(view: LinkView, account: AccountController) {
    var asking by remember(account.session) { mutableStateOf<Pair<String, ChainOrder>?>(null) }
    Current(view, view.answer?.redundancy, R.string.not_offered) { redundancy ->
        if (redundancy.chains.isEmpty()) EmptyState(Icons.Filled.SwapHoriz, stringResource(R.string.no_chains))
        redundancy.chains.forEach { chain ->
            SectionTitle(Icons.Filled.SwapHoriz, chain.id)
            Fact(
                if (chain.manual) Icons.Filled.PanTool else Icons.Filled.AutoMode,
                stringResource(R.string.chain_active, stringResource(legText(chain.active)), stringResource(if (chain.manual) R.string.mode_manual else R.string.mode_automatic)),
                if (chain.manual) Tone.WARN else null,
            )
            if (chain.locks.isNotEmpty()) Fact(Icons.Filled.Lock, stringResource(R.string.chain_locked, chain.locks.joinToString(", ")), Tone.ALARM)
            RedundancyFlow(chain)
            chain.legs.filter { it.reasons.isNotEmpty() }.forEach {
                val line = stringResource(R.string.leg_line, stringResource(legText(it.leg)), stringResource(healthWord(it.health)))
                Fact(toneIcon(healthTone(it.health)), "$line (${it.reasons.joinToString(", ")})", healthTone(it.health))
            }
            chain.events.forEach {
                Fact(Icons.Filled.History, "#${it.sequence} ${it.kind} ${it.leg?.wire.orEmpty()} ${it.reason} ${it.by}")
            }
            if (Right.ORDER in account.rights) {
                val other = if (chain.active == Leg.MAIN) Leg.BACKUP else Leg.MAIN
                IconTextButton(Icons.Filled.SwapHoriz, stringResource(R.string.select_leg, stringResource(legText(other))), Modifier.fillMaxWidth(), !account.busy) {
                    asking = chain.id to ChainOrder.Select(other)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (chain.manual) {
                        IconTextButton(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.release_override), Modifier.weight(1f), !account.busy) { asking = chain.id to ChainOrder.Release }
                    }
                    if (chain.locks.isNotEmpty()) {
                        IconTextButton(Icons.Filled.LockOpen, stringResource(R.string.unlock), Modifier.weight(1f), !account.busy) { asking = chain.id to ChainOrder.Unlock }
                    }
                }
            }
        }
        if (redundancy.chains.isNotEmpty()) Text(stringResource(R.string.chain_note), style = MaterialTheme.typography.bodySmall)
    }
    asking?.let { (chain, order) ->
        val text = when (order) {
            is ChainOrder.Select -> stringResource(R.string.select_confirm, stringResource(legText(order.leg)), chain)
            ChainOrder.Release -> stringResource(R.string.release_confirm, chain)
            ChainOrder.Unlock -> stringResource(R.string.unlock_confirm, chain)
        }
        Confirm(text, {
            asking = null
            account.orderChain(chain, order)
        }, { asking = null })
    }
}

@Composable
fun OrdersPage(view: LinkView, account: AccountController) {
    // Not remembered anywhere: every visit starts with starting a transmission switched off.
    var allowStart by remember(account.session) { mutableStateOf(false) }
    var asking by remember(account.session) { mutableStateOf<Pair<String, OrderKind>?>(null) }
    LaunchedEffect(account.session) { account.refreshOrders() }
    if (Right.ORDER !in account.rights) {
        EmptyState(Icons.Filled.Lock, stringResource(R.string.notice_forbidden), Tone.WARN)
        return
    }
    Panel(tone = if (allowStart) Tone.WARN else null) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = allowStart, role = Role.Checkbox) { allowStart = it },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(Icons.Filled.CellTower, if (allowStart) toneColor(Tone.WARN) else MaterialTheme.colorScheme.primary, 40.dp)
            Text(stringResource(R.string.allow_start), Modifier.weight(1f))
            Checkbox(checked = allowStart, onCheckedChange = null)
        }
    }
    Current(view, view.answer?.nodes, R.string.data_locked) { nodes ->
        if (nodes.isEmpty()) EmptyState(Icons.Filled.Memory, stringResource(R.string.no_nodes))
        nodes.forEach { node ->
            Panel {
                NodeHead(node)
                ordersFor(account.session?.role.orEmpty()).filter { !it.startsRf || allowStart }.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { kind ->
                            IconTextButton(
                                orderIcon(kind), stringResource(orderText(kind)), Modifier.weight(1f), !account.busy,
                                if (kind.startsRf) toneColor(Tone.ALARM) else null,
                            ) { asking = node.id to kind }
                        }
                    }
                }
            }
        }
    }
    IconTextButton(Icons.Filled.Refresh, stringResource(R.string.refresh), enabled = !account.busy) { account.refreshOrders() }
    account.orders?.let { orders ->
        SectionTitle(Icons.Filled.History, stringResource(R.string.recent_orders))
        orders.forEach {
            val kind = OrderKind.entries.firstOrNull { kind -> kind.wire == it.name }
            val name = kind?.let { k -> stringResource(orderText(k)) } ?: it.name
            Panel {
                Heading(kind?.let(::orderIcon) ?: Icons.Filled.PlayArrow, "${it.node}: $name", it.reason, size = 32.dp) {
                    StateChip(statusTone(it.status), stringResource(statusText(it.status)))
                }
            }
        }
    }
    asking?.let { (node, kind) ->
        Confirm(stringResource(if (kind.startsRf) R.string.start_confirm else R.string.order_confirm, stringResource(orderText(kind)), node), {
            asking = null
            account.order(node, kind, allowStart)
        }, { asking = null }, sensitive = kind != OrderKind.STOP)
    }
}
