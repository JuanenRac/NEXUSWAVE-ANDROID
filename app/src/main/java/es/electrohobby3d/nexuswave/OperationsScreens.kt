// NEXUSWAVE-ANDROID - alarms, audio and RDS, main and backup chains and orders. Every order asks to be confirmed.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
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

private fun healthText(health: String): Int = when (health) {
    "ok" -> R.string.health_ok
    "degraded" -> R.string.health_degraded
    "failed" -> R.string.health_failed
    else -> R.string.health_unknown
}

private fun orderText(kind: OrderKind): Int = when (kind) {
    OrderKind.IDENTIFY -> R.string.order_identify
    OrderKind.RESTART -> R.string.order_restart
    OrderKind.START -> R.string.order_start
    OrderKind.STOP -> R.string.order_stop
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

/** Old or missing data is said, and nothing is offered about it. */
@Composable
private fun <T> Current(view: LinkView, data: T?, missing: Int, content: @Composable (T) -> Unit) {
    when {
        view.answer?.locked == true -> Text(stringResource(R.string.data_locked))
        view.connection != Connection.CONNECTED -> Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant)
        data == null -> Text(stringResource(missing))
        else -> content(data)
    }
}

@Composable
private fun Block(content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
}

@Composable
fun AlarmsPage(view: LinkView, account: AccountController) {
    val language = stringResource(R.string.catalogue_language)
    var asking by remember(account.session) { mutableStateOf<Alarm?>(null) }
    Current(view, view.answer?.alarms, R.string.not_offered) { alarms ->
        if (alarms.active.isEmpty()) Text(stringResource(R.string.no_alarms))
        alarms.active.forEach { alarm ->
            val text = AlarmCatalogue.text(alarm.code, language)
            Block {
                Text(stringResource(R.string.alarm_line, stringResource(severityText(alarm.severity)), alarm.node, text.title),
                    color = if (alarm.severity == Severity.CRITICAL) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                if (text.action.isNotEmpty()) Text(text.action, style = MaterialTheme.typography.bodySmall)
                val reading = readingOf(alarm.message)
                if (reading.text.isNotEmpty()) Text(stringResource(R.string.alarm_reading, reading.text), style = MaterialTheme.typography.bodySmall)
                if (reading.simulated) Text(stringResource(R.string.simulated_data), style = MaterialTheme.typography.bodySmall)
                if (alarm.sinceMs > 0) Text(stringResource(R.string.alarm_since, timeText(alarm.sinceMs)), style = MaterialTheme.typography.bodySmall)
                if (alarm.acknowledged) {
                    Text(stringResource(R.string.acknowledged_by, alarm.acknowledgedBy.ifEmpty { "-" }))
                } else if (Right.ACKNOWLEDGE in account.rights) {
                    OutlinedButton(enabled = !account.busy, onClick = { asking = alarm }) { Text(stringResource(R.string.acknowledge)) }
                }
            }
        }
        if (alarms.history.isNotEmpty()) Text(stringResource(R.string.history), style = MaterialTheme.typography.titleMedium)
        alarms.history.take(10).forEachIndexed { index, it ->
            val kind = when (it.kind) {
                "raised" -> R.string.kind_raised
                "acknowledged" -> R.string.kind_acknowledged
                else -> R.string.kind_cleared
            }
            Text(stringResource(R.string.alarm_line, stringResource(kind), it.node, AlarmCatalogue.text(it.code, language).title), style = MaterialTheme.typography.bodySmall)
            val told = mutableListOf<String>()
            if (it.atMs > 0) told += timeText(it.atMs)
            if (it.actor.isNotEmpty()) told += stringResource(R.string.acknowledged_by, it.actor)
            lastedMs(alarms.history, index)?.let { ms -> told += stringResource(R.string.alarm_lasted, durationText(ms)) }
            if (told.isNotEmpty()) Text(told.joinToString(" \u00b7 "), style = MaterialTheme.typography.bodySmall)
        }
    }
    asking?.let { alarm ->
        Confirm(stringResource(R.string.acknowledge_confirm, AlarmCatalogue.text(alarm.code, language).title, alarm.node), {
            asking = null
            account.acknowledge(alarm)
        }, { asking = null })
    }
}

@Composable
fun AudioPage(view: LinkView) {
    val meters = featureOn(Feature.METERS)
    Current(view, view.answer?.audio, R.string.not_offered) { chain ->
        if (chain.simulated) Text(stringResource(R.string.simulated_data))
        if (chain.nodes.isEmpty()) Text(stringResource(R.string.no_audio))
        chain.nodes.forEach {
            Block {
                Text(it.node, style = MaterialTheme.typography.titleMedium)
                if (it.simulated) Text(stringResource(R.string.simulated_data), color = MaterialTheme.colorScheme.tertiary)
                if (meters) NodeMeters(it.node, it.meters, it.updatedMs)
                Text(stringResource(R.string.audio_level, it.levelDbfs, it.driftPpm))
                Text(stringResource(R.string.audio_rtp, it.received, it.lost, it.reordered))
                Text(stringResource(when {
                    !it.limiterEnabled -> R.string.limiter_off
                    it.limiterActive -> R.string.limiter_active
                    else -> R.string.limiter_idle
                }))
                Text(stringResource(R.string.rds_line, it.pi, it.ps))
            }
        }
    }
    NetworkPaths(view)
}

private val NETWORK_LABELS = listOf(
    "sync_error_us" to R.string.net_sync_error, "path_a_missed" to R.string.net_missed_a, "path_b_missed" to R.string.net_missed_b,
    "path_differential_ms" to R.string.net_path_gap,
)

/** The two network paths of the nodes that report them; nothing when no node does. */
@Composable
private fun NetworkPaths(view: LinkView) {
    val nodes = view.answer?.network
    if (view.connection != Connection.CONNECTED || nodes.isNullOrEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.net_title), style = MaterialTheme.typography.titleMedium)
        if (nodes.any { it.pathDown }) Text(stringResource(R.string.net_path_down), color = MaterialTheme.colorScheme.error)
        nodes.forEach { node ->
            Block {
                Text(node.node, style = MaterialTheme.typography.titleMedium)
                if (node.simulated) Text(stringResource(R.string.simulated_data), color = MaterialTheme.colorScheme.tertiary)
                listOf("path_a_up" to R.string.net_path_a, "path_b_up" to R.string.net_path_b).forEach { (name, label) ->
                    node.metrics[name]?.let { up ->
                        Text(stringResource(R.string.net_line, stringResource(label), stringResource(if (up != 0.0) R.string.net_up else R.string.net_down)))
                    }
                }
                NETWORK_LABELS.forEach { (name, label) ->
                    node.metrics[name]?.let { value ->
                        Text(stringResource(R.string.net_line, stringResource(label), NumberFormat.getNumberInstance().format(value)))
                    }
                }
            }
        }
    }
}

@Composable
fun RedundancyPage(view: LinkView, account: AccountController) {
    var asking by remember(account.session) { mutableStateOf<Pair<String, ChainOrder>?>(null) }
    Current(view, view.answer?.redundancy, R.string.not_offered) { redundancy ->
        if (redundancy.simulated) Text(stringResource(R.string.simulated_data))
        if (redundancy.chains.isEmpty()) Text(stringResource(R.string.no_chains))
        redundancy.chains.forEach { chain ->
            Block {
                Text(chain.id, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.chain_active, stringResource(legText(chain.active)), stringResource(if (chain.manual) R.string.mode_manual else R.string.mode_automatic)))
                if (chain.locks.isNotEmpty()) Text(stringResource(R.string.chain_locked, chain.locks.joinToString(", ")), color = MaterialTheme.colorScheme.error)
                chain.legs.forEach {
                    val line = stringResource(R.string.leg_line, stringResource(legText(it.leg)), stringResource(healthText(it.health)))
                    Text(if (it.reasons.isEmpty()) line else "$line (${it.reasons.joinToString(", ")})")
                }
                chain.events.forEach {
                    Text("#${it.sequence} ${it.kind} ${it.leg?.wire.orEmpty()} ${it.reason} ${it.by}", style = MaterialTheme.typography.bodySmall)
                }
                if (Right.ORDER in account.rights) {
                    val other = if (chain.active == Leg.MAIN) Leg.BACKUP else Leg.MAIN
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = !account.busy, onClick = { asking = chain.id to ChainOrder.Select(other) }) {
                            Text(stringResource(R.string.select_leg, stringResource(legText(other))))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (chain.manual) OutlinedButton(enabled = !account.busy, onClick = { asking = chain.id to ChainOrder.Release }) { Text(stringResource(R.string.release_override)) }
                        if (chain.locks.isNotEmpty()) OutlinedButton(enabled = !account.busy, onClick = { asking = chain.id to ChainOrder.Unlock }) { Text(stringResource(R.string.unlock)) }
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
        Text(stringResource(R.string.notice_forbidden))
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(value = allowStart, role = Role.Checkbox) { allowStart = it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(checked = allowStart, onCheckedChange = null)
        Text(stringResource(R.string.allow_start))
    }
    Current(view, view.answer?.nodes, R.string.data_locked) { nodes ->
        if (nodes.isEmpty()) Text(stringResource(R.string.no_nodes))
        nodes.forEach { node ->
            Block {
                Text(stringResource(if (node.online) R.string.node_online else R.string.node_offline, node.id, node.lastMessage))
                ordersFor(account.session?.role.orEmpty()).filter { !it.startsRf || allowStart }.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { kind ->
                            OutlinedButton(enabled = !account.busy, onClick = { asking = node.id to kind }) { Text(stringResource(orderText(kind))) }
                        }
                    }
                }
            }
        }
    }
    OutlinedButton(enabled = !account.busy, onClick = { account.refreshOrders() }) { Text(stringResource(R.string.refresh)) }
    account.orders?.let { orders ->
        Text(stringResource(R.string.recent_orders), style = MaterialTheme.typography.titleMedium)
        orders.forEach {
            val name = OrderKind.entries.firstOrNull { kind -> kind.wire == it.name }?.let { kind -> stringResource(orderText(kind)) } ?: it.name
            Text("${it.node}: $name - ${stringResource(statusText(it.status))} ${it.reason}", style = MaterialTheme.typography.bodySmall)
        }
    }
    asking?.let { (node, kind) ->
        Confirm(stringResource(if (kind.startsRf) R.string.start_confirm else R.string.order_confirm, stringResource(orderText(kind)), node), {
            asking = null
            account.order(node, kind, allowStart)
        }, { asking = null }, sensitive = kind != OrderKind.STOP)
    }
}
