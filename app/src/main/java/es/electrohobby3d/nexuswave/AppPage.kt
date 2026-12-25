// NEXUSWAVE-ANDROID - the page with the lock of the phone and the switches of the sections.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import es.electrohobby3d.nexuswave.model.AppFeatures
import es.electrohobby3d.nexuswave.model.Feature

/** The switches of the sections; null in a preview, where everything is shown. */
val LocalFeatures = compositionLocalOf<AppFeatures?> { null }

@Composable
internal fun featureOn(feature: Feature): Boolean = LocalFeatures.current?.on(feature) != false

private fun featureName(feature: Feature): Int = when (feature) {
    Feature.METERS -> R.string.feature_meters
    Feature.HISTORY -> R.string.feature_history
    Feature.EMISSION -> R.string.feature_emission
    Feature.QR_PAIRING -> R.string.feature_qr
    Feature.DISCOVERY -> R.string.feature_discovery
}

@Composable
fun AppPage() {
    LocalLockGate.current?.let { LockCard(it) }
    val features = LocalFeatures.current ?: return
    var version by remember { mutableIntStateOf(0) }
    SettingsCard(stringResource(R.string.sections_title)) {
        Text(stringResource(R.string.sections_note), style = MaterialTheme.typography.bodySmall)
        Feature.entries.forEach { feature ->
            val on = remember(version) { features.on(feature) }
            SwitchRow(stringResource(featureName(feature)), "", on, true) {
                features.set(feature, it)
                version++
            }
        }
    }
}
