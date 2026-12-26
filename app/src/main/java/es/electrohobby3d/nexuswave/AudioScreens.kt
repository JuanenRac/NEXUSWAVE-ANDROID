// NEXUSWAVE-ANDROID - the meters at the input and output of the audio processor and of the stereo coder, and the listening
// on this phone. The buttons are drawings; their names are read out. Listening is switched by the server, off from the factory.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale

private const val POINTS_EVERY_MS = 1_000L
private const val BOTH = 2

/** A drawing; its words are its name and show on a long press. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickButton(icon: ImageVector, name: Int, chosen: Boolean, enabled: Boolean = true, onPress: () -> Unit) {
    val words = stringResource(name)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(words) } },
        state = rememberTooltipState(),
    ) {
        FilledIconToggleButton(checked = chosen, onCheckedChange = { onPress() }, enabled = enabled) { Icon(icon, words) }
    }
}

private fun figure(value: Double?): String = value?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: "—"

/** Nothing is shown without a signed in account, nor with a server that has no measuring points. */
@Composable
fun AudioPointsSection(account: AccountController) {
    val session = account.session ?: return
    var points by remember(session) { mutableStateOf<AudioPoints?>(null) }
    var switched by remember(session) { mutableStateOf<Boolean?>(null) }
    var asked by remember(session) { mutableIntStateOf(0) }
    var coder by rememberSaveable { mutableStateOf(false) }
    var side by rememberSaveable { mutableIntStateOf(BOTH) }
    DisposableEffect(session) {
        // Nothing keeps sounding from a page whose stop button is not in sight.
        onDispose {
            ListenPlayer.stop()
            ListenPlayer.simulated = false
        }
    }
    LaunchedEffect(session) {
        while (true) {
            points = withContext(Dispatchers.IO) {
                (http.send(session.target, "GET", "/api/v1/audio/points", session.token, readMs = 4_000) as? Reply.Got)
                    ?.takeIf { it.status == 200 }?.let { audioPointsOf(it.body) }
            }
            ListenPlayer.simulated = points?.simulated == true
            delay(POINTS_EVERY_MS)
        }
    }
    LaunchedEffect(asked) {
        val wanted = switched ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            http.send(session.target, "PUT", "/api/v1/audio/listen", session.token, Payload.json(JSONObject().put("enabled", wanted).toString()))
        }
    }
    val shown = points ?: return

    SectionTitle(Icons.Filled.Tune, stringResource(R.string.points_title))
    Panel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PickButton(Icons.Filled.Tune, R.string.points_processor, !coder) { coder = false }
            PickButton(Icons.Filled.Waves, R.string.points_coder, coder) { coder = true }
            PickButton(Icons.AutoMirrored.Filled.Login, R.string.points_input, side == 0) { side = 0 }
            PickButton(Icons.AutoMirrored.Filled.Logout, R.string.points_output, side == 1) { side = 1 }
            PickButton(Icons.Filled.SwapHoriz, R.string.points_both, side == BOTH) { side = BOTH }
        }
        val stage = stringResource(if (coder) R.string.points_coder else R.string.points_processor)
        Text(stage, style = MaterialTheme.typography.labelLarge)
        val name = if (coder) "coder" else "processor"
        if (side != 1) {
            Text(stringResource(R.string.points_input), style = MaterialTheme.typography.labelMedium)
            val reading = shown.points["${name}_input"]
            Bar(stringResource(R.string.meter_left), reading?.left)
            Bar(stringResource(R.string.meter_right), reading?.right)
        }
        if (side != 0) {
            Text(stringResource(R.string.points_output), style = MaterialTheme.typography.labelMedium)
            val reading = shown.points["${name}_output"]
            if (coder) {
                // After the coder there is one composite signal.
                Text(stringResource(R.string.points_composite, figure(reading?.deviationKhz), figure(reading?.pilotPercent), figure(reading?.rdsPercent)))
            } else {
                Bar(stringResource(R.string.meter_left), reading?.left)
                Bar(stringResource(R.string.meter_right), reading?.right)
            }
        }
    }

    val playing = ListenPlayer.playing
    val why = when {
        !shown.listenEnabled -> R.string.listen_off
        !shown.listenAvailable -> R.string.listen_no_audio
        !mayListen(session.role) -> R.string.listen_no_right
        else -> null
    }
    SectionTitle(Icons.Filled.Headphones, stringResource(R.string.listen_title))
    Panel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PickButton(Icons.Filled.PowerSettingsNew, R.string.listen_allow, shown.listenEnabled, maySwitchListening(session.role)) {
                if (shown.listenEnabled) ListenPlayer.stop()
                switched = !shown.listenEnabled
                asked++
            }
            listOf(
                Triple(ListenPoint.STREAM, Icons.Filled.Lan, R.string.listen_stream),
                Triple(ListenPoint.PROCESSOR, Icons.Filled.Tune, R.string.listen_processed),
                Triple(ListenPoint.CODER, Icons.Filled.Waves, R.string.listen_coded),
            ).forEach { (point, icon, label) ->
                PickButton(icon, label, playing == point, why == null) {
                    if (playing == point) ListenPlayer.stop() else ListenPlayer.start(session, point)
                }
            }
            PickButton(Icons.Filled.Stop, R.string.listen_stop, false, playing != null) { ListenPlayer.stop() }
        }
        val state = when {
            why != null -> why
            ListenPlayer.failed -> R.string.listen_failed
            playing == ListenPoint.STREAM -> R.string.listen_stream
            playing == ListenPoint.PROCESSOR -> R.string.listen_processed
            playing == ListenPoint.CODER -> R.string.listen_coded
            else -> R.string.listen_pick
        }
        Fact(Icons.Filled.Headphones, stringResource(state), if (why == null && ListenPlayer.failed) Tone.ALARM else null)
    }
}
