// NEXUSWAVE-ANDROID - the warnings that are on, their log and the switches of warnings, traffic messages and silences.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import es.electrohobby3d.nexuswave.model.*
import java.text.DateFormat
import java.util.Date

private fun warningTime(ms: Long): String = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ms))

private fun endText(reason: String): Int = when (reason) {
    "expired" -> R.string.warning_expired
    "refused" -> R.string.warning_refused
    "replaced" -> R.string.warning_replaced
    else -> R.string.warning_ended
}

@Composable
private fun Facts(warning: Warning) {
    Text(stringResource(if (warning.test) R.string.warning_test else R.string.warning_alarm, warning.node))
    Text(stringResource(R.string.warning_started, warningTime(warning.startMs), warning.by), style = MaterialTheme.typography.bodySmall)
    val limit = if (warning.maxSeconds > 0) stringResource(R.string.warning_limit, ((warning.maxSeconds + 59) / 60).toInt()) else stringResource(R.string.warning_no_limit)
    Text(limit, style = MaterialTheme.typography.bodySmall)
    if (!warning.answered) Text(stringResource(R.string.warning_unanswered), style = MaterialTheme.typography.bodySmall)
    if (warning.simulated) SimulatedChip()
}

/** Shown on every page while a warning is on, so that nobody forgets one on the air. */
@Composable
fun WarningBanner(records: RecordsController, account: AccountController) {
    val active = records.alerts?.active.orEmpty()
    if (active.isEmpty()) return
    var asking by remember(account.session) { mutableStateOf<Warning?>(null) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(36.dp))
                Text(stringResource(R.string.warning_on_title), style = MaterialTheme.typography.titleMedium)
            }
            if (records.alertsOld) Text(stringResource(R.string.warning_old), style = MaterialTheme.typography.bodySmall)
            active.forEach { warning ->
                Facts(warning)
                if (Right.ORDER in account.rights) {
                    IconTextButton(Icons.Filled.StopCircle, stringResource(R.string.warning_end), Modifier.fillMaxWidth(), !account.busy) { asking = warning }
                }
            }
            Text(stringResource(R.string.warning_not_verified), style = MaterialTheme.typography.bodySmall)
        }
    }
    asking?.let { warning ->
        // Like stopping a transmission, ending a warning is never held back by the lock of the phone.
        Confirm(stringResource(R.string.warning_end_confirm, warning.node), {
            asking = null
            account.endWarning(warning.node) { records.refreshAlerts() }
        }, { asking = null }, sensitive = false)
    }
}

@Composable
private fun Choice(icon: ImageVector, text: Int, on: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = on, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconBadge(icon, size = 36.dp)
        Text(stringResource(text), Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = null, enabled = enabled)
    }
}

/** What the server has switched on. Only who may change a switch can move it; every change asks first. */
@Composable
fun AlertSettings(records: RecordsController, account: AccountController) {
    val alerts = records.alerts
    val silences = records.silenceLog
    if (alerts == null && silences == null) return
    var asking by remember(account.session) { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val warningsText = stringResource(R.string.ews_change_confirm)
    val trafficText = stringResource(R.string.tmc_change_confirm)
    val silencesText = stringResource(R.string.silence_change_confirm)
    val operatorText = stringResource(R.string.operator_change_confirm)
    SettingsCard(stringResource(R.string.alerts_title), Icons.Filled.Campaign) {
        if (alerts != null) {
            val may = Right.ALERT_SWITCHES in account.rights && !account.busy && !records.alertsOld
            Choice(Icons.Filled.Warning, R.string.ews_switch, alerts.ews, may) { on ->
                asking = warningsText to { account.setAlertSwitches(alerts.tmc, on, null) { records.refreshAlerts() } }
            }
            Choice(Icons.Filled.Traffic, R.string.tmc_switch, alerts.tmc, may) { on ->
                asking = trafficText to { account.setAlertSwitches(on, alerts.ews, null) { records.refreshAlerts() } }
            }
            alerts.operatorStart?.let { current ->
                Choice(Icons.Filled.Engineering, R.string.operator_switch, current, may) { on ->
                    asking = operatorText to { account.setAlertSwitches(alerts.tmc, alerts.ews, on) { records.refreshAlerts() } }
                }
            }
        }
        if (silences != null) {
            Choice(Icons.AutoMirrored.Filled.VolumeOff, R.string.silence_switch, silences, Right.SILENCE_LOG in account.rights && !account.busy) { on ->
                asking = silencesText to { account.setSilenceLog(on) { records.refreshEmission() } }
            }
        }
        Text(stringResource(R.string.warning_not_verified), style = MaterialTheme.typography.bodySmall)
    }
    asking?.let { (text, change) ->
        Confirm(text, {
            asking = null
            change()
        }, { asking = null })
    }
}

@Composable
fun WarningLog(warnings: List<Warning>) {
    if (warnings.isEmpty()) return
    SectionTitle(Icons.Filled.Campaign, stringResource(R.string.warnings_title))
    warnings.forEach { warning ->
        SettingsCard(warning.node, Icons.Filled.Campaign) {
            Facts(warning)
            val end = warning.endMs
            if (end == null) {
                Text(stringResource(R.string.emission_now))
            } else {
                Text(stringResource(endText(warning.endReason), warningTime(end), warning.endedBy.ifEmpty { "-" }), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
