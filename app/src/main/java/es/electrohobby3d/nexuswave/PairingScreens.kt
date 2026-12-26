// NEXUSWAVE-ANDROID - setting up the server address with a QR or by looking on the network; both off at the factory.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.TravelExplore
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.Target
import es.electrohobby3d.nexuswave.network.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_SDK = 37

/** Reads once what the server says for the code, over HTTPS with its certificate. */
private fun confirms(code: PairingCode): Boolean {
    val address = code.address ?: return false
    val reply = Http { _, url -> url.openConnection() }.send(Target(address, code.fingerprint), "GET", "/api/v1/pairing/" + code.code, limit = 4_096)
    return reply is Reply.Got && reply.status == 200 && agrees(code, reply.body)
}

/**
 * The two ways of not typing the address. Each has its switch, off at the factory. Neither signs anybody in: the address
 * and the fingerprint are filled in and the person signs in as always.
 */
@Composable
internal fun PairingSection(onServer: (address: String, fingerprint: String) -> Unit) {
    val features = LocalFeatures.current ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<List<Found>>(emptyList()) }
    var chosen by remember { mutableStateOf<Found?>(null) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val next = pending
        pending = null
        if (granted) next?.invoke() else message = R.string.local_network_denied
    }

    fun withLocalNetwork(action: () -> Unit) {
        if (Build.VERSION.SDK_INT < LOCAL_NETWORK_SDK || context.checkSelfPermission(LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED) {
            action()
        } else {
            pending = action
            permission.launch(LOCAL_NETWORK)
        }
    }

    fun use(code: PairingCode) {
        busy = true
        scope.launch {
            val good = withContext(Dispatchers.IO) { confirms(code) }
            busy = false
            val address = code.address
            if (good && address != null) {
                onServer(address, code.fingerprint.orEmpty())
                message = R.string.pair_done
            } else {
                message = R.string.pair_code_failed
            }
        }
    }

    fun scan() {
        message = null
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { barcode ->
                val code = pairingCodeOf(barcode.rawValue)
                if (code == null) message = R.string.pair_bad_code else withLocalNetwork { use(code) }
            }
            .addOnFailureListener { message = R.string.pair_scanner_failed }
    }

    fun search() {
        message = null
        found = emptyList()
        busy = true
        scope.launch {
            found = withContext(Dispatchers.IO) { searchServers() }
            busy = false
            if (found.isEmpty()) message = R.string.pair_none
        }
    }

    TextButton(onClick = { open = !open }) { Text(stringResource(R.string.pair_open)) }
    if (!open) return
    val qr = remember(version) { features.on(Feature.QR_PAIRING) }
    val discovery = remember(version) { features.on(Feature.DISCOVERY) }
    SwitchRow(stringResource(R.string.feature_qr), stringResource(R.string.feature_qr_help), qr, true, Icons.Filled.QrCodeScanner) {
        features.set(Feature.QR_PAIRING, it)
        version++
    }
    SwitchRow(stringResource(R.string.feature_discovery), stringResource(R.string.feature_discovery_help), discovery, true, Icons.Filled.TravelExplore) {
        features.set(Feature.DISCOVERY, it)
        found = emptyList()
        version++
    }
    if (qr) IconTextButton(Icons.Filled.QrCodeScanner, stringResource(R.string.pair_scan), Modifier.fillMaxWidth(), !busy, onClick = ::scan)
    if (discovery) {
        IconTextButton(Icons.Filled.TravelExplore, stringResource(if (busy) R.string.pair_searching else R.string.pair_search), Modifier.fillMaxWidth(), !busy) {
            withLocalNetwork(::search)
        }
        found.forEach { server ->
            Button(onClick = { chosen = server }, modifier = Modifier.fillMaxWidth()) { Text("${server.name} · ${server.address} · ${server.version}") }
        }
    }
    message?.let { Text(stringResource(it)) }
    chosen?.let { server ->
        AlertDialog(
            onDismissRequest = { chosen = null },
            title = { Text(stringResource(R.string.pair_confirm_title)) },
            text = {
                Text(
                    server.fingerprint?.let { stringResource(R.string.pair_confirm_text, it.chunked(2).joinToString(":")) }
                        ?: stringResource(R.string.pair_no_fingerprint),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onServer(server.address, server.fingerprint.orEmpty())
                    message = R.string.pair_done
                    chosen = null
                }) { Text(stringResource(R.string.pair_use)) }
            },
            dismissButton = { TextButton(onClick = { chosen = null }) { Text(stringResource(R.string.back)) } },
        )
    }
}
