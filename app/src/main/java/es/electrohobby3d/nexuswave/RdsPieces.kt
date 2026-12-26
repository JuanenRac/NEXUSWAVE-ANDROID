// NEXUSWAVE-ANDROID - the pieces of the RDS editor: fields with their character meters, choices, the FM dial and the receiver.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.electrohobby3d.nexuswave.model.*
import kotlinx.coroutines.delay

/** The text of a key of the editor; a key nobody has words for is shown as it is. */
@Composable
internal fun rds(key: String): String = RDS_STRINGS[key]?.let { stringResource(it) } ?: key

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** How much of the room of a text is used: cells for the short ones and a bar for the long ones. */
@Composable
internal fun CharMeter(used: Int, max: Int) {
    val color = toneColor(if (used > max) Tone.ALARM else if (used == max) Tone.WARN else Tone.OK)
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (max <= 8) {
            Row(Modifier.weight(1f).clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(max) { Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(3.dp)).background(if (it < used) color else track)) }
            }
        } else {
            LinearProgressIndicator(progress = { (used.toFloat() / max).coerceAtMost(1f) }, modifier = Modifier.weight(1f).height(8.dp), color = color, trackColor = track)
        }
        Text("$used/$max", style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** A field of one line; with [max] it shows its meter. */
@Composable
internal fun RdsField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    max: Int? = null,
    meter: Boolean = false,
    hint: String? = null,
    number: Boolean = false,
    lines: Int = 1,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        OutlinedTextField(
            value = value,
            // A text that is already too long can still be shortened.
            onValueChange = { next -> if (max == null || letters(next) <= max || letters(next) < letters(value)) onChange(next) },
            label = { Text(label) },
            singleLine = lines == 1,
            minLines = lines,
            keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
        )
        if (meter && max != null) CharMeter(letters(value), max)
        if (hint != null) Hint(hint)
    }
}

/** One choice of a list, opened from a button that says what is chosen. */
@Composable
internal fun Picker(label: String, value: String, options: List<Pair<String, String>>, modifier: Modifier = Modifier, enabled: Boolean = true, onChoose: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall)
                Text(options.firstOrNull { it.first == value }?.second ?: value.ifEmpty { "\u2014" })
            }
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (key, name) ->
                DropdownMenuItem(text = { Text((if (key == value) "\u2713 " else "") + name) }, onClick = {
                    open = false
                    onChoose(key)
                })
            }
        }
    }
}

/** Chips of which any number can be chosen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Chips(options: List<Pair<String, String>>, chosen: (String) -> Boolean, enabled: Boolean = true, onToggle: (String) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (key, name) -> FilterChip(selected = chosen(key), enabled = enabled, onClick = { onToggle(key) }, label = { Text(name) }) }
    }
}

private const val BAND_FROM = 87.5
private const val BAND_TO = 108.0

/** The frequency under a place of the dial, from 0 at its start to 1 at its end, to the tenth. */
internal fun frequencyAt(share: Float): Double =
    Math.round((BAND_FROM + share.toDouble().coerceIn(0.0, 1.0) * (BAND_TO - BAND_FROM)).coerceIn(87.6, 107.9) * 10) / 10.0

/** The alternative frequencies on the FM band: a touch on the band adds one, a touch on its chip takes it away. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AfDial(frequencies: List<String>, onAdd: (Double) -> Unit, onRemove: (String) -> Unit) {
    val scale = MaterialTheme.colorScheme.onSurfaceVariant
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val accent = MaterialTheme.colorScheme.primary
    val marks = frequencies.mapNotNull { it.trim().toDoubleOrNull() }.filter { it in BAND_FROM..107.9 }
    val words = rds("e_cardFrequencies")
    Canvas(
        Modifier.fillMaxWidth().height(72.dp).semantics { contentDescription = words }.pointerInput(onAdd) {
            detectTapGestures { at ->
                val edge = 14.dp.toPx()
                onAdd(frequencyAt((at.x - edge) / (size.width - edge * 2)))
            }
        },
    ) {
        val edge = 14.dp.toPx()
        val wide = size.width - edge * 2
        val base = 46.dp.toPx()
        fun x(value: Double) = edge + wide * ((value - BAND_FROM) / (BAND_TO - BAND_FROM)).toFloat()
        drawLine(track, Offset(edge, base), Offset(edge + wide, base), strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb((scale.alpha * 255).toInt(), (scale.red * 255).toInt(), (scale.green * 255).toInt(), (scale.blue * 255).toInt())
            textSize = 11.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
        }
        for (step in 88..108) {
            val long = step % 4 == 0
            drawLine(scale, Offset(x(step.toDouble()), base - if (long) 14.dp.toPx() else 8.dp.toPx()), Offset(x(step.toDouble()), base), strokeWidth = if (long) 2.dp.toPx() else 1.dp.toPx())
            if (long) drawContext.canvas.nativeCanvas.drawText(step.toString(), x(step.toDouble()), base + 20.dp.toPx(), paint)
        }
        for (mhz in marks) {
            drawLine(accent, Offset(x(mhz), 14.dp.toPx()), Offset(x(mhz), base), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(accent, 7.dp.toPx(), Offset(x(mhz), 12.dp.toPx()))
        }
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        frequencies.forEach { part ->
            InputChip(selected = true, onClick = { onRemove(part) }, label = { Text("$part MHz") }, trailingIcon = { Icon(Icons.Filled.Close, contentDescription = null, Modifier.size(16.dp)) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GroupChips(groups: List<String>) {
    val color = MaterialTheme.colorScheme.primary
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        groups.forEach { group ->
            Text(group, Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** A drawing of what the typed settings say, with the names going by. It is not a reading of a receiver. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReceiverPreview(form: RdsForm, typeName: String) {
    val names = psFrames(form)
    var step by remember(names) { mutableIntStateOf(0) }
    val stay = secondsOf((if (form["ps_mode"] == "frames") form.frames.getOrNull(step % maxOf(1, form.frames.size))?.repeat else form["scroll_repeat"])?.toIntOrNull() ?: 2).coerceAtLeast(1)
    LaunchedEffect(names, step) {
        if (names.size > 1) {
            delay(stay * 1_000L)
            step++
        }
    }
    val glass = Color(0xFF06131F)
    val ink = Color(0xFF8FD6FF)
    val dim = Color(0xFF7FA0B8)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(glass).border(1.dp, ink.copy(alpha = 0.4f), RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            listOfNotNull("PI " + form["pi"].ifEmpty { "\u2014" }, form["ecc"].takeIf { it.isNotEmpty() }?.let { "ECC $it" }, form["lic"].takeIf { it.isNotEmpty() }?.let { "LIC $it" })
                .joinToString("   "),
            color = dim, style = MaterialTheme.typography.labelMedium,
        )
        Text(names[step % names.size], color = ink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = 4.sp, maxLines = 1)
        val marks = listOfNotNull(
            "TP".takeIf { form["tp"] == "1" }, "TA".takeIf { form["ta"] == "1" }, if (form["stereo"] == "1") "STEREO" else "MONO", "CT".takeIf { form["clock"] == "1" },
            "AF".takeIf { form["af"].isNotEmpty() }, "EON".takeIf { form.networks.isNotEmpty() },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            marks.forEach { Text(it, Modifier.border(1.dp, ink, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp), color = ink, style = MaterialTheme.typography.labelSmall) }
        }
        Text(typeName + if (form["ptyn"].isEmpty()) "" else " \u00b7 " + form["ptyn"], color = dim, style = MaterialTheme.typography.bodySmall)
        if (form["long_ps"].isNotEmpty()) Text(form["long_ps"], color = ink)
        val parts = radiotextParts(form)
        val title = toneColor(Tone.WARN)
        val artist = toneColor(Tone.OK)
        Text(
            buildAnnotatedString {
                if (parts.isEmpty()) append("\u2014")
                parts.forEach { (text, tag) ->
                    when (tag) {
                        "title" -> withStyle(SpanStyle(color = title, fontWeight = FontWeight.Bold)) { append(text) }
                        "artist" -> withStyle(SpanStyle(color = artist, fontWeight = FontWeight.Bold)) { append(text) }
                        else -> append(text)
                    }
                }
            },
            color = Color.White, fontFamily = FontFamily.Monospace,
        )
    }
}
