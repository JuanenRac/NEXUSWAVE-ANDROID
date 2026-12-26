// NEXUSWAVE-ANDROID - the status page, what the link to the server says, and the page where the server is set.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

internal fun stateText(connection: Connection): Int = when (connection) {
    Connection.NOT_CONFIGURED -> R.string.not_configured
    Connection.CONNECTING -> R.string.connecting
    Connection.CONNECTED -> R.string.connected
    Connection.STALE -> R.string.stale
    Connection.NOT_CONNECTED -> R.string.not_connected
}

internal fun stateTone(connection: Connection): Tone = when (connection) {
    Connection.CONNECTED -> Tone.OK
    Connection.STALE -> Tone.WARN
    Connection.NOT_CONNECTED -> Tone.ALARM
    Connection.NOT_CONFIGURED, Connection.CONNECTING -> Tone.UNKNOWN
}

internal fun stateIcon(connection: Connection): ImageVector = when (connection) {
    Connection.CONNECTED -> Icons.Filled.CloudDone
    Connection.STALE -> Icons.Filled.HourglassBottom
    Connection.NOT_CONNECTED -> Icons.Filled.CloudOff
    Connection.CONNECTING -> Icons.Filled.CloudSync
    Connection.NOT_CONFIGURED -> Icons.Filled.SettingsEthernet
}

private fun failureText(failure: Failure): Int = when (failure) {
    Failure.UNREACHABLE -> R.string.notice_unreachable
    Failure.CERTIFICATE -> R.string.notice_certificate
    Failure.NOT_NEXUSWAVE -> R.string.failure_not_nexuswave
}

/** A node with whether it is online and the last thing it said. */
@Composable
internal fun NodeHead(node: Node) {
    val tone = if (node.online) Tone.OK else Tone.ALARM
    Heading(Icons.Filled.Memory, node.id, node.lastMessage, toneColor(tone), 36.dp) {
        StateChip(tone, stringResource(if (node.online) R.string.node_up else R.string.node_down))
    }
}

/** How the link to the server is; with [showNodes], the nodes it says are there too. */
@Composable
fun ConnectionCard(view: LinkView, localNetworkDenied: Boolean, showNodes: Boolean = true) {
    val tone = stateTone(view.connection)
    Panel(tone = tone) {
        Heading(
            stateIcon(view.connection), stringResource(stateText(view.connection)), null,
            if (tone == Tone.UNKNOWN) MaterialTheme.colorScheme.primary else toneColor(tone), 56.dp,
        )
        view.failure?.let { Fact(Icons.Filled.CloudOff, stringResource(failureText(it)), Tone.ALARM) }
        if (localNetworkDenied) Fact(Icons.Filled.Lock, stringResource(R.string.local_network_denied), Tone.WARN)
        val answer = view.answer
        val age = view.ageMs
        if (answer?.version != null && age != null) Fact(Icons.Filled.Dns, stringResource(R.string.last_answer, age / 1000, answer.version))
        val nodes = answer?.nodes
        when {
            answer?.locked == true -> Fact(Icons.Filled.Lock, stringResource(R.string.data_locked), Tone.WARN)
            // Old nodes are not shown as the state of now.
            view.connection != Connection.CONNECTED || nodes == null -> Fact(Icons.Filled.Memory, stringResource(R.string.no_data))
            nodes.isEmpty() -> Fact(Icons.Filled.Memory, stringResource(R.string.no_nodes))
            showNodes -> nodes.forEach { NodeHead(it) }
        }
        val pending = answer?.alarms?.active?.count { !it.acknowledged } ?: 0
        if (view.connection == Connection.CONNECTED && pending > 0) {
            Fact(Icons.Filled.NotificationsActive, stringResource(R.string.alarms_pending, pending), Tone.ALARM)
        }
    }
}

/**
 * The first page: the link, the figures that open their pages, the signal chain of a node, the nodes and the large
 * buttons of every section. Figures and diagrams are only of an answer that is current.
 */
@Composable
fun StatusPage(
    view: LinkView, localNetworkDenied: Boolean, account: AccountController, onOpen: (Page) -> Unit,
    transmitters: Map<String, Transmitter> = emptyMap(),
) {
    ConnectionCard(view, localNetworkDenied, showNodes = false)
    val answer = view.answer?.takeIf { view.connection == Connection.CONNECTED }
    if (answer != null && !answer.locked) {
        val nodes = answer.nodes
        val pending = answer.alarms?.active?.count { !it.acknowledged }
        val audio = answer.audio
        val chains = answer.redundancy?.chains
        val tiles = mutableListOf<@Composable (Modifier) -> Unit>()
        if (nodes != null) {
            val online = nodes.count { it.online }
            val tone = if (nodes.isEmpty()) Tone.UNKNOWN else if (online < nodes.size) Tone.WARN else Tone.OK
            tiles.add { StatTile(Icons.Filled.Memory, "$online/${nodes.size}", stringResource(R.string.tile_nodes), tone, it) }
        }
        if (pending != null) {
            val icon = if (pending > 0) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone
            tiles.add { StatTile(icon, "$pending", stringResource(R.string.tile_alarms), if (pending > 0) Tone.ALARM else Tone.OK, it) { onOpen(Page.ALARMS) } }
        }
        if (audio != null) {
            val tone = worstOf(audio.nodes.map { chainStages(it).first().tone })
            tiles.add { StatTile(Icons.Filled.GraphicEq, "${audio.nodes.size}", stringResource(R.string.tile_audio), tone, it) { onOpen(Page.AUDIO) } }
        }
        if (chains != null) {
            val tone = worstOf(chains.flatMap { chain -> chain.legs.filter { it.leg == chain.active }.map { healthTone(it.health) } })
            tiles.add { StatTile(Icons.Filled.SwapHoriz, "${chains.size}", stringResource(R.string.tile_chains), tone, it) { onOpen(Page.REDUNDANCY) } }
        }
        TileGrid(tiles)
        if (audio != null && audio.nodes.isNotEmpty()) {
            var chosen by rememberSaveable { mutableStateOf("") }
            val node = audio.nodes.firstOrNull { it.node == chosen } ?: audio.nodes.first()
            SectionTitle(Icons.Filled.GraphicEq, stringResource(R.string.signal_chain))
            if (audio.nodes.size > 1) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    audio.nodes.forEach { FilterChip(selected = it.node == node.node, onClick = { chosen = it.node }, label = { Text(it.node) }) }
                }
            }
            val mayOrder = Right.ORDER in account.rights
            SignalChain(node, transmitters[node.node]) { kind -> onOpen(if (kind == StageKind.TRANSMITTER && mayOrder) Page.ORDERS else Page.AUDIO) }
        }
        if (transmitters.isNotEmpty()) {
            SectionTitle(Icons.Filled.CellTower, stringResource(R.string.stage_tx))
            transmitters.values.sortedBy { it.node }.forEach { TransmitterCard(it) }
        }
        if (!nodes.isNullOrEmpty()) {
            SectionTitle(Icons.Filled.Memory, stringResource(R.string.tile_nodes))
            nodes.forEach { node -> Panel(tone = if (node.online) null else Tone.ALARM) { NodeHead(node) } }
        }
    }
    SectionTitle(Icons.Filled.Dns, stringResource(R.string.sections_menu))
    SectionMenu(account, onOpen)
}

/** The address of the server, the certificate, the token to read with and the saved servers. */
@Composable
fun ServerPage(view: LinkView, book: ProfileBook, onBook: (ProfileBook) -> Unit) {
    val saved = book.current
    var address by rememberSaveable(book.active, book.profiles.size) { mutableStateOf(saved.values["address"].orEmpty()) }
    var fingerprint by rememberSaveable(book.active, book.profiles.size) { mutableStateOf(saved.values["fingerprint"].orEmpty()) }
    var name by rememberSaveable(book.active, book.profiles.size) { mutableStateOf(saved.name) }
    // Not saveable on purpose: the token stays out of the saved state of the activity.
    var token by remember { mutableStateOf(ReadToken.value) }
    val addressWrong = address.isNotBlank() && baseOf(address) == null
    val fingerprintWrong = fingerprint.isNotBlank() && parseFingerprint(fingerprint) == null
    val tokenWrong = token.isNotBlank() && !isToken(token.trim())

    ServerLink(view)
    Panel {
        Field(address, { address = it }, R.string.server_address, if (addressWrong) R.string.address_wrong else null, Icons.Filled.Dns)
        Field(fingerprint, { fingerprint = it }, R.string.fingerprint, if (fingerprintWrong) R.string.fingerprint_wrong else null, Icons.Filled.VerifiedUser)
        SecretField(token, { token = it }, stringResource(R.string.token), stringResource(if (tokenWrong) R.string.token_wrong else R.string.token_hint), tokenWrong, Icons.Filled.Key)
        Field(name, { name = it.take(PROFILE_NAME_MAX) }, R.string.profile_name, null, Icons.AutoMirrored.Filled.Label)
        Button(
            enabled = !addressWrong && !fingerprintWrong && !tokenWrong,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            onClick = {
                ReadToken.value = token.trim()
                onBook(book.update(Profile(name, mapOf("address" to address.trim(), "fingerprint" to fingerprint.trim()))))
            },
        ) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Text("  " + stringResource(R.string.save))
        }
    }
    Panel { ProfileRow(book, onBook) }
}

@Composable
internal fun Field(value: String, onChange: (String) -> Unit, label: Int, error: Int?, icon: ImageVector? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null) } },
        supportingText = error?.let { { Text(stringResource(it)) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )
}
