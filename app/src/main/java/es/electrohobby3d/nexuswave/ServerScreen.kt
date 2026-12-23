// NEXUSWAVE-ANDROID - the first screen: the state of the server and where it is.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private fun stateText(connection: Connection): Int = when (connection) {
    Connection.NOT_CONFIGURED -> R.string.not_configured
    Connection.CONNECTING -> R.string.connecting
    Connection.CONNECTED -> R.string.connected
    Connection.STALE -> R.string.stale
    Connection.NOT_CONNECTED -> R.string.not_connected
}

private fun failureText(failure: Failure): Int = when (failure) {
    Failure.UNREACHABLE -> R.string.notice_unreachable
    Failure.CERTIFICATE -> R.string.notice_certificate
    Failure.NOT_NEXUSWAVE -> R.string.failure_not_nexuswave
}

@Composable
fun ServerScreen(
    view: LinkView,
    book: ProfileBook,
    account: AccountController,
    localNetworkDenied: Boolean,
    themeChoice: String,
    onTheme: (String) -> Unit,
    onBook: (ProfileBook) -> Unit,
    onOpen: (Page) -> Unit,
) {
    val saved = book.current
    var address by rememberSaveable(book.active, book.profiles.size) { mutableStateOf(saved.values["address"].orEmpty()) }
    var fingerprint by rememberSaveable(book.active, book.profiles.size) { mutableStateOf(saved.values["fingerprint"].orEmpty()) }
    var name by rememberSaveable(book.active, book.profiles.size) { mutableStateOf(saved.name) }
    // Not saveable on purpose: the token stays out of the saved state of the activity.
    var token by remember { mutableStateOf(ReadToken.value) }
    val addressWrong = address.isNotBlank() && baseOf(address) == null
    val fingerprintWrong = fingerprint.isNotBlank() && parseFingerprint(fingerprint) == null
    val tokenWrong = token.isNotBlank() && !isToken(token.trim())

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(stateText(view.connection)), style = MaterialTheme.typography.titleLarge)
        view.failure?.let { Text(stringResource(failureText(it))) }
        if (localNetworkDenied) Text(stringResource(R.string.local_network_denied))
        val answer = view.answer
        val age = view.ageMs
        if (answer?.version != null && age != null) Text(stringResource(R.string.last_answer, age / 1000, answer.version))
        val nodes = answer?.nodes
        when {
            answer?.locked == true -> Text(stringResource(R.string.data_locked))
            // Old nodes are not shown as the state of now.
            view.connection != Connection.CONNECTED || nodes == null -> Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant)
            nodes.isEmpty() -> Text(stringResource(R.string.no_nodes))
            else -> nodes.forEach {
                Text(stringResource(if (it.online) R.string.node_online else R.string.node_offline, it.id, it.lastMessage))
            }
        }
        val pending = answer?.alarms?.active?.count { !it.acknowledged } ?: 0
        if (view.connection == Connection.CONNECTED && pending > 0) {
            Text(stringResource(R.string.alarms_pending, pending), color = MaterialTheme.colorScheme.error)
        }
        Menu(account, onOpen)

        Field(address, { address = it }, R.string.server_address, if (addressWrong) R.string.address_wrong else null)
        Field(fingerprint, { fingerprint = it }, R.string.fingerprint, if (fingerprintWrong) R.string.fingerprint_wrong else null)
        SecretField(token, { token = it }, stringResource(R.string.token), stringResource(if (tokenWrong) R.string.token_wrong else R.string.token_hint), tokenWrong)
        Field(name, { name = it.take(PROFILE_NAME_MAX) }, R.string.profile_name, null)
        Button(
            enabled = !addressWrong && !fingerprintWrong && !tokenWrong,
            onClick = {
                ReadToken.value = token.trim()
                onBook(book.update(Profile(name, mapOf("address" to address.trim(), "fingerprint" to fingerprint.trim()))))
            },
        ) { Text(stringResource(R.string.save)) }
        ProfileRow(book, onBook)
        ThemePicker(themeChoice, onTheme)
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: Int, error: Int?) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        supportingText = error?.let { { Text(stringResource(it)) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )
}
