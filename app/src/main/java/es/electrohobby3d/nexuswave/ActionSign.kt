// =============================================================================
// NEXUSWAVE - ActionSign.kt
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>
// GPL-3.0-or-later - see LICENSE
// =============================================================================
// The content of a button as a sign. The words stay as the name of the sign and
// show on a long press. An order that changes what goes on air, stops it,
// restarts or replaces something keeps its words beside the sign.
package es.electrohobby3d.nexuswave

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** What a button draws: its sign, and whether its words stay in sight. */
class Sign(val icon: ImageVector, val words: Boolean = false)

internal val SIGNS: Map<Int, Sign> = mapOf(
    R.string.back to Sign(Icons.AutoMirrored.Filled.ArrowBack),
    R.string.cancel to Sign(Icons.Filled.Close),
    R.string.close to Sign(Icons.Filled.Close),
    R.string.confirm to Sign(Icons.Filled.Check),
    R.string.details to Sign(Icons.Filled.Info),
    R.string.pair_open to Sign(Icons.Filled.Link, words = true),
    R.string.pair_use to Sign(Icons.Filled.Check, words = true),
    R.string.profile_delete to Sign(Icons.Filled.Delete, words = true),
    R.string.profile_new to Sign(Icons.Filled.Add),
    R.string.sign_out to Sign(Icons.AutoMirrored.Filled.Logout),
    R.string.upload_package to Sign(Icons.Filled.Upload, words = true),
)

/** The content of a button named by [id]: its sign when it has one, its words otherwise. */
@Composable
fun ActionText(id: Int) {
    val label = stringResource(id)
    val sign = SIGNS[id]
    if (sign == null) Text(label) else ActionSign(label, sign.icon, sign.words)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSign(label: String, icon: ImageVector, words: Boolean = false) {
    if (words) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label)
        }
        return
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
    }
}
