// NEXUSWAVE-ANDROID - the RDS editor: the same settings, rules, permissions and confirmations as in NEXUSWAVE-STUDIO.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
//
// Nothing is sent by editing. What goes to a node goes from a button, after its question, and the server decides again.

package es.electrohobby3d.nexuswave

import androidx.compose.material.icons.filled.Delete
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The choices of the RDS editor that this phone keeps; null in a preview or a test, where they last as long as the page. */
val LocalRdsChoices = compositionLocalOf<RdsChoices?> { null }

/** The tag of each card of the editor, for the pictures and the tests of the screen. */
internal fun rdsCardTag(name: String) = "rds-card-$name"

@Composable
internal fun RdsCard(name: String, title: String, icon: ImageVector, content: @Composable () -> Unit) {
    Panel(Modifier.testTag(rdsCardTag(name)), spacing = androidx.compose.ui.unit.Dp(10f)) {
        Heading(icon, title)
        content()
    }
}

private fun profileName(profile: RdsProfile): String = if (profile == RdsProfile.RDS2) "x_rds2" else "l_${profile.wire}"

@Composable
internal fun RdsPage(view: LinkView, account: AccountController, records: RecordsController) {
    val editor = account.rds
    val form = editor.form
    val choices = LocalRdsChoices.current ?: remember { RdsChoices(null) }
    val user = account.session?.name.orEmpty()
    var profile by remember(user) { mutableStateOf(choices.profile(user)) }
    fun shows(needed: RdsProfile) = profile.shows(needed)
    val types = stringArrayResource(R.array.rds_pty).toList()
    val problems = remember(form) { validateRds(form) }

    Hint(rds("e_note"))
    RdsCard("profile", rds("l_profile"), Icons.Filled.Person) {
        Chips(RdsProfile.entries.map { it.wire to rds(profileName(it)) }, { it == profile.wire }) { wire ->
            profile = RdsProfile.entries.first { it.wire == wire }
            choices.setProfile(user, profile)
        }
        Hint(rds("x_profile_hint"))
        val hidden = hiddenInUse(form, profile)
        if (hidden > 0) Fact(Icons.Filled.Visibility, "$hidden " + rds("l_kept"), Tone.WARN)
    }
    RdsCard("preview", rds("e_preview"), Icons.Filled.Radio) {
        ReceiverPreview(form, types.getOrElse(form["pty"].toIntOrNull() ?: -1) { "" })
        Hint(rds("e_previewNote"))
        Hint(rds(if (form["sequence"].isEmpty()) "e_previewAuto" else "e_previewGroups"))
        GroupChips(if (form["sequence"].isEmpty()) listOf("0A") + contentGroups(form) else listOfCommas(form["sequence"]))
        val missing = missingFromSequence(form)
        if (missing.isNotEmpty()) Fact(Icons.Filled.Warning, rds("e_notInSequence") + " " + missing.joinToString(), Tone.WARN)
    }
    FilesCard(editor, choices, user)
    StationCard(editor, ::shows, types)
    TextCards(editor, ::shows)
    MarksCard(editor, ::shows)
    if (shows(RdsProfile.INTERMEDIATE)) {
        RdsCard("frequencies", rds("e_cardFrequencies"), Icons.Filled.SettingsInputAntenna) {
            val frequencies = listOfCommas(form["af"]).map { it.trim() }.filter { it.isNotEmpty() }
            RdsField(rds("e_af"), form["af"], { editor.form = editor.form.with("af", it) })
            AfDial(
                frequencies,
                onAdd = { mhz ->
                    val now = listOfCommas(editor.form["af"]).map { it.trim() }.filter { it.isNotEmpty() }
                    if (now.size < MAX_AF && now.none { it.toDoubleOrNull() == mhz }) editor.form = editor.form.with("af", (now + frequencyText(mhz)).joinToString(","))
                },
                onRemove = { part -> editor.form = editor.form.with("af", frequencies.filter { it != part }.joinToString(",")) },
            )
            Hint(rds("x_dial_hint"))
        }
    }
    if (shows(RdsProfile.ADVANCED)) {
        RdsCard("sequence", rds("e_cardSequence"), Icons.AutoMirrored.Filled.List) {
            RdsField(rds("e_sequence"), form["sequence"], { editor.form = editor.form.with("sequence", it.uppercase(Locale.ROOT)) }, hint = rds("e_sequenceHint"))
        }
        NetworksCard(editor, types)
        TimetableCard(editor, types)
        InputCard(editor, "now_playing")
    }
    if (shows(RdsProfile.COMPLETE)) {
        InputCard(editor, "uecp")
        GroupsCard(editor)
        AlertFieldCards(editor)
        AlertSettings(records, account)
        RdsCard("unsupported", rds("l_unsupported"), Icons.Filled.Info) { Chips(listOf("levels" to rds("l_levels")), { false }, enabled = false) {} }
    }
    if (shows(RdsProfile.RDS2)) Rds2Card()
    OpenInputsNotice(form)
    CheckCard(form, problems)
    SendCard(view, account, records, problems.isEmpty())
    if (shows(RdsProfile.ADVANCED)) {
        if (Right.RDS_LIVE in account.rights) RdsLiveCards(view, account) else Hint(rds("l_signInLive"))
    }
}

/** The extra carriers of RDS2 are shown as what they are: off, and only simulated. */
@Composable
private fun Rds2Card() {
    RdsCard("rds2", rds("x_rds2_title"), Icons.Filled.Science) {
        Fact(Icons.Filled.Science, rds("x_rds2_off"), Tone.WARN)
        Chips(RDS2_CARRIERS_KHZ.map { it to "$it kHz" }, { false }, enabled = false) {}
    }
}

@Composable
private fun FilesCard(editor: RdsEditor, choices: RdsChoices, user: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refused by remember { mutableStateOf<Int?>(null) }
    var failed by remember { mutableStateOf(false) }
    var presets by remember(user) { mutableStateOf(choices.presets(user)) }
    var name by remember { mutableStateOf("") }
    var clearing by remember { mutableStateOf(false) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                // One byte more than allowed is enough to know it is too long.
                runCatching { context.contentResolver.openInputStream(uri)!!.use { readUpTo(it, MAX_FILE_BYTES + 1) } }.getOrNull()
            }
            failed = bytes == null
            if (bytes != null) {
                when (val read = parseRds(String(bytes))) {
                    is RdsParsed.Ok -> {
                        editor.take(read.form)
                        refused = null
                    }
                    is RdsParsed.Refused -> refused = read.line
                }
            }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = serializeRds(editor.form)
        scope.launch {
            failed = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) } }.isFailure }
        }
    }
    RdsCard("files", rds("l_presets"), Icons.Filled.Save) {
        Row(horizontalArrangement = Arrangement.spacedBy(androidx.compose.ui.unit.Dp(8f))) {
            IconTextButton(Icons.Filled.FolderOpen, rds("e_open")) { open.launch(arrayOf("*/*")) }
            IconTextButton(Icons.Filled.Save, rds("e_save"), enabled = validateRds(editor.form).isEmpty()) { save.launch("station-${editor.form["pi"]}.rds") }
        }
        refused?.let { Fact(Icons.Filled.Error, rds("e_refused") + " " + it, Tone.ALARM) }
        if (failed) Fact(Icons.Filled.Error, rds("x_file_failed"), Tone.ALARM)
        Hint(rds("x_presets_hint"))
        RdsField(rds("l_name"), name, { name = it }, max = 32)
        IconTextButton(Icons.Filled.Add, rds("l_savePreset"), enabled = name.isNotBlank()) { presets = choices.save(user, RdsPreset(name.trim(), serializeRds(editor.form))) }
        presets.forEach { preset ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(preset.name, Modifier.weight(1f))
                TextButton(onClick = {
                    (parseRds(preset.settings) as? RdsParsed.Ok)?.let {
                        editor.take(it.form)
                        name = preset.name
                    }
                }) { ActionSign(rds("l_load"), Icons.Filled.FolderOpen) }
                TextButton(onClick = { presets = choices.remove(user, preset.name) }) { ActionSign(rds("l_remove"), Icons.Filled.Delete) }
            }
        }
        TextButton(onClick = { clearing = true }) { Text(rds("x_new_settings")) }
    }
    if (clearing) {
        Confirm(rds("x_new_settings"), {
            clearing = false
            editor.take(RdsForm())
        }, { clearing = false }, sensitive = false)
    }
}

private fun readUpTo(input: java.io.InputStream, limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(1024)
    while (out.size() < limit) {
        val got = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (got < 0) break
        out.write(buffer, 0, got)
    }
    return out.toByteArray()
}

@Composable
private fun StationCard(editor: RdsEditor, shows: (RdsProfile) -> Boolean, types: List<String>) {
    val form = editor.form
    fun set(key: String, value: String) {
        editor.form = editor.form.with(key, value)
    }
    RdsCard("station", rds("e_cardStation"), Icons.Filled.CellTower) {
        RdsField(rds("e_pi"), form["pi"], { set("pi", it.uppercase(Locale.ROOT)) }, max = 4)
        if (shows(RdsProfile.INTERMEDIATE)) {
            val modes = Presentation.entries.map { mode ->
                mode.name to when (mode) {
                    Presentation.STATIC -> rds("e_static")
                    Presentation.SCROLL -> rds("e_scroll")
                    else -> rds("l_" + mode.name.lowercase(Locale.ROOT))
                }
            }
            Picker(rds("l_presentation"), editor.presentation.name, modes) { editor.present(Presentation.valueOf(it)) }
        }
        if (editor.presentation != Presentation.STATIC) Fact(Icons.Filled.Info, rds("l_iec"), Tone.WARN)
        when (editor.presentation) {
            Presentation.STATIC -> RdsField(rds("e_ps"), form["ps"], { set("ps", it) }, max = 8, meter = true)
            Presentation.SCROLL -> {
                Hint(rds("e_scrollNote"))
                RdsField(rds("e_scroll_text"), form["scroll_text"], { set("scroll_text", it) }, max = 64, meter = true)
                RdsField(rds("e_scroll_step"), form["scroll_step"], { set("scroll_step", it) }, max = 1, number = true)
                RdsField(rds("e_scroll_repeat"), form["scroll_repeat"], { set("scroll_repeat", it) }, max = 2, number = true)
            }
            Presentation.WORD, Presentation.PAGE -> {
                Hint(rds("l_newEngine"))
                RdsField(rds("l_message"), form["scroll_text"], { editor.present(message = it) }, max = 64, meter = true)
                Picker(rds("l_seconds"), editor.seconds.toString(), listOf(2, 3, 4, 5, 6, 8, 10, 15, 20, 30, 45, 60).map { "$it" to "$it s" }) { editor.present(each = it.toInt()) }
                Picker(rds("l_align"), editor.align.name, Alignment8.entries.map { it.name to rds("l_" + it.name.lowercase(Locale.ROOT)) }) { editor.present(side = Alignment8.valueOf(it)) }
                GroupChips(form.frames.map { it.text })
            }
            Presentation.DYNAMIC -> {
                Hint(rds("l_newEngine"))
                form.frames.forEachIndexed { index, frame ->
                    fun replace(next: RdsFrame?) {
                        editor.form = editor.form.copy(frames = editor.form.frames.mapIndexedNotNull { at, other -> if (at == index) next else other })
                    }
                    RdsField("PS ${index + 1}", frame.text, { replace(frame.copy(text = it)) }, max = 8, meter = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Picker(rds("l_seconds"), secondsOf(frame.repeat.toIntOrNull() ?: 2).toString(), (2..30).map { "$it" to "$it s" }, Modifier.weight(1f)) {
                            replace(frame.copy(repeat = repeatOf(it.toInt()).toString()))
                        }
                        TextButton(onClick = { replace(null) }) { ActionSign(rds("l_remove"), Icons.Filled.Delete) }
                    }
                }
                IconTextButton(Icons.Filled.Add, rds("l_add"), enabled = form.frames.size < MAX_FRAMES) {
                    editor.form = editor.form.copy(frames = editor.form.frames + RdsFrame(repeatOf(3).toString(), ""))
                }
            }
        }
        Picker(rds("e_pty"), form["pty"], types.mapIndexed { number, name -> "$number" to "$number $name" }) { set("pty", it) }
        if (shows(RdsProfile.ADVANCED)) RdsField(rds("e_ptyn"), form["ptyn"], { set("ptyn", it) }, max = 8, meter = true)
        if (form["pty"] == "31") Fact(Icons.Filled.Warning, rds("e_alarmWarning"), Tone.ALARM)
    }
}

@Composable
private fun TextCards(editor: RdsEditor, shows: (RdsProfile) -> Boolean) {
    val form = editor.form
    fun set(key: String, value: String) {
        editor.form = editor.form.with(key, value)
    }
    RdsCard("text", rds("e_cardText"), Icons.Filled.GraphicEq) {
        RdsField(rds("e_radiotext"), form["radiotext"], { set("radiotext", it) }, max = 64, meter = true)
        if (shows(RdsProfile.ADVANCED)) SwitchRow(rds("l_abKeep"), "", form["rt_ab"] == "keep", true) { set("rt_ab", if (it) "keep" else "") }
    }
    if (!shows(RdsProfile.ADVANCED)) return
    RdsCard("plus", rds("e_cardPlus"), Icons.Filled.MusicNote) {
        Hint(rds("e_plusHint"))
        RdsField(rds("e_rtplus_title"), form["rtplus_title"], { set("rtplus_title", it) }, max = 64, meter = true)
        RdsField(rds("e_rtplus_artist"), form["rtplus_artist"], { set("rtplus_artist", it) }, max = 64, meter = true)
    }
    RdsCard("codes", rds("e_cardCodes"), Icons.Filled.Info) {
        Hint(rds("e_optionalNote"))
        RdsField(rds("e_long_ps"), form["long_ps"], { set("long_ps", it) }, max = 32, meter = true, hint = rds("e_longPsHint"))
        RdsField(rds("e_ecc"), form["ecc"], { set("ecc", it.uppercase(Locale.ROOT)) }, max = 2, hint = rds("e_eccHint"))
        val languages = listOf("" to "\u2014") + RDS_LANGUAGE_CODES.map { (code, iso, english) ->
            val hex = String.format(Locale.ROOT, "%02X", code)
            val name = if (iso.isEmpty()) english else Locale.forLanguageTag(iso).displayLanguage.ifEmpty { english }
            hex to "$hex $name".trim()
        }
        Picker(rds("e_lic"), form["lic"], languages) { set("lic", it) }
        Hint(rds("e_licHint"))
    }
}

private val MARKS = listOf("tp", "ta", "music", "stereo", "artificial_head", "compressed", "dynamic_pty", "clock")

@Composable
private fun MarksCard(editor: RdsEditor, shows: (RdsProfile) -> Boolean) {
    val form = editor.form
    RdsCard("marks", rds("e_cardOptions"), Icons.Filled.Schedule) {
        Chips(MARKS.filter { shows(profileOf(it)) }.map { it to rds("e_$it") }, { form[it] == "1" }) { key ->
            editor.form = editor.form.with(key, if (editor.form[key] == "1") "0" else "1")
        }
        if (shows(RdsProfile.INTERMEDIATE) && form["clock"] == "1") {
            // Half hours from -12:00 to +14:00.
            val offsets = (-24..28).map { half -> "$half" to (if (half > 0) "+" else "") + (half / 2.0).toString().removeSuffix(".0") + " h" }
            Picker(rds("e_clock_offset"), form["clock_offset"], offsets) { editor.form = editor.form.with("clock_offset", it) }
        }
    }
}

@Composable
private fun NetworksCard(editor: RdsEditor, types: List<String>) {
    val form = editor.form
    RdsCard("networks", rds("e_networks"), Icons.Filled.SettingsInputAntenna) {
        form.networks.forEachIndexed { index, network ->
            fun set(key: String, value: String) {
                editor.form = editor.form.copy(networks = editor.form.networks.mapIndexed { at, other -> if (at == index) other + (key to value) else other })
            }
            fun at(key: String) = network[key].orEmpty()
            SectionTitle(Icons.Filled.CellTower, rds("e_network") + " " + (index + 1))
            RdsField(rds("e_pi"), at("pi"), { set("pi", it.uppercase(Locale.ROOT)) }, max = 4)
            RdsField(rds("e_ps"), at("ps"), { set("ps", it) }, max = 8, meter = true)
            RdsField(rds("e_af"), at("af"), { set("af", it) })
            RdsField(rds("e_map"), at("map"), { set("map", it) })
            Picker(rds("e_pty"), at("pty"), types.mapIndexed { number, name -> "$number" to "$number $name" }) { set("pty", it) }
            Chips(listOf("tp" to rds("e_tp"), "ta" to rds("e_ta")), { at(it) == "1" }) { set(it, if (at(it) == "1") "0" else "1") }
            TextButton(onClick = { editor.form = editor.form.copy(networks = editor.form.networks.filterIndexed { at, _ -> at != index }) }) { ActionSign(rds("e_remove"), Icons.Filled.Delete) }
        }
        IconTextButton(Icons.Filled.Add, rds("e_addNetwork"), enabled = form.networks.size < MAX_NETWORKS) {
            editor.form = editor.form.copy(networks = editor.form.networks + NETWORK_DEFAULTS)
        }
    }
}

/** The short name of a day, 1 for Monday to 7 for Sunday, in the language of the phone. */
@Composable
internal fun dayName(day: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    return DayOfWeek.of(day).getDisplayName(TextStyle.SHORT, locale)
}

@Composable
private fun TimetableCard(editor: RdsEditor, types: List<String>) {
    val form = editor.form
    RdsCard("timetable", rds("i_timetable"), Icons.Filled.Schedule) {
        Hint(rds("i_timetableHint"))
        SwitchRow(rds("i_followTimetable"), "", form["schedule"] == "1", true) { editor.form = editor.form.with("schedule", if (it) "1" else "0") }
        form.slots.forEachIndexed { index, slot ->
            fun set(key: String, value: String) {
                editor.form = editor.form.copy(slots = editor.form.slots.mapIndexed { at, other -> if (at == index) other + (key to value) else other })
            }
            fun at(key: String) = slot[key].orEmpty()
            SectionTitle(Icons.Filled.Schedule, rds("i_entry") + " " + (index + 1))
            SwitchRow(rds("i_entryOn"), "", at("on") == "1", true) { set("on", if (it) "1" else "0") }
            val days = (1..7).map { "$it" to dayName(it) }
            Chips(days, { it in at("days") }) { day ->
                set("days", (1..7).map { "$it" }.filter { if (it == day) it !in at("days") else it in at("days") }.joinToString(""))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(androidx.compose.ui.unit.Dp(8f))) {
                RdsField(rds("i_from"), at("from"), { set("from", it) }, Modifier.weight(1f), max = 5)
                RdsField(rds("i_to"), at("to"), { set("to", it) }, Modifier.weight(1f), max = 5)
            }
            RdsField("PS", at("ps"), { set("ps", it) }, max = 8, meter = true)
            RdsField("RadioText", at("radiotext"), { set("radiotext", it) }, max = 64, meter = true)
            RdsField("PTYN", at("ptyn"), { set("ptyn", it) }, max = 8)
            RdsField("Long PS", at("long_ps"), { set("long_ps", it) }, max = 32)
            Picker("PTY", at("pty"), listOf("" to rds("i_unchanged")) + types.mapIndexed { number, name -> "$number" to "$number $name" }) { set("pty", it) }
            listOf("tp" to "TP", "ta" to "TA", "music" to "M/S").forEach { (key, label) ->
                Picker(label, at(key), listOf("" to rds("i_unchanged"), "1" to rds("i_yes"), "0" to rds("i_no"))) { set(key, it) }
            }
            TextButton(onClick = { editor.form = editor.form.copy(slots = editor.form.slots.filterIndexed { at, _ -> at != index }) }) {
                Text(rds("i_remove") + ": " + rds("i_entry") + " " + (index + 1))
            }
        }
        IconTextButton(Icons.Filled.Add, rds("i_add") + ": " + rds("i_entry"), enabled = form.slots.size < MAX_SLOTS) {
            editor.form = editor.form.copy(slots = editor.form.slots + SLOT_DEFAULTS)
        }
    }
}

/** "Now playing" and UECP: inputs of the node with no password, off unless the settings turn them on. */
@Composable
private fun InputCard(editor: RdsEditor, input: String) {
    val form = editor.form
    fun set(key: String, value: String) {
        editor.form = editor.form.with(key, value)
    }
    val uecp = input == "uecp"
    RdsCard(input, rds(if (uecp) "i_uecp" else "i_nowPlaying"), Icons.Filled.SettingsInputAntenna) {
        Hint(rds(if (uecp) "i_uecpHint" else "i_nowPlayingHint"))
        Fact(Icons.Filled.Warning, rds("i_noPassword"), Tone.WARN)
        SwitchRow(rds("i_inputOn"), "", form[input] == "1", true) { set(input, if (it) "1" else "0") }
        RdsField(rds("i_port"), form["${input}_port"], { set("${input}_port", it) }, max = 5, number = true)
        RdsField(rds("i_allow"), form["${input}_allow"], { set("${input}_allow", it) }, max = 15)
        if (uecp) {
            SwitchRow(rds("i_uecpPi"), "", form["uecp_pi"] == "1", true) { set("uecp_pi", if (it) "1" else "0") }
            RdsField(rds("i_site"), form["uecp_site"], { set("uecp_site", it) }, max = 4, number = true)
            RdsField(rds("i_encoder"), form["uecp_encoder"], { set("uecp_encoder", it) }, max = 2, number = true)
            RdsField(rds("i_psn"), form["uecp_psn"], { set("uecp_psn", it) }, max = 3, number = true)
        } else {
            RdsField(rds("i_format"), form["now_playing_format"], { set("now_playing_format", it) }, max = 32)
            SwitchRow(rds("i_rtplus"), "", form["now_playing_rtplus"] == "1", true) { set("now_playing_rtplus", if (it) "1" else "0") }
            RdsField(rds("i_hold"), form["now_playing_hold"], { set("now_playing_hold", it) }, max = 5, number = true)
        }
    }
}

@Composable
private fun GroupsCard(editor: RdsEditor) {
    val form = editor.form
    fun types(current: String) = (if (current in FREE_TYPES) FREE_TYPES else listOf(current) + FREE_TYPES).map { it to it }
    fun hex(text: String) = text.uppercase(Locale.ROOT)
    RdsCard("groups", rds("i_groups"), Icons.AutoMirrored.Filled.List) {
        Hint(rds("i_groupsHint"))
        form.freeGroups.forEachIndexed { index, group ->
            fun replace(next: FreeGroup?) {
                editor.form = editor.form.copy(freeGroups = editor.form.freeGroups.mapIndexedNotNull { at, other -> if (at == index) next else other })
            }
            SectionTitle(Icons.AutoMirrored.Filled.List, rds("i_freeGroup") + " " + (index + 1))
            Picker(rds("i_groupType"), group.type, types(group.type)) { replace(group.copy(type = it)) }
            RdsField(rds("i_bits"), group.bits, { replace(group.copy(bits = hex(it))) }, max = 2)
            if (!group.type.endsWith("B")) RdsField(rds("i_blockC"), group.c, { replace(group.copy(c = hex(it))) }, max = 4)
            RdsField(rds("i_blockD"), group.d, { replace(group.copy(d = hex(it))) }, max = 4)
            TextButton(onClick = { replace(null) }) { ActionSign(rds("i_remove"), Icons.Filled.Delete) }
        }
        IconTextButton(Icons.Filled.Add, rds("i_add") + ": " + rds("i_freeGroup"), enabled = form.freeGroups.size < MAX_FREE_GROUPS) {
            editor.form = editor.form.copy(freeGroups = editor.form.freeGroups + FreeGroup("8A", "00", "0000", "0000"))
        }
        form.oda.forEachIndexed { index, application ->
            fun replace(next: Oda?) {
                editor.form = editor.form.copy(oda = editor.form.oda.mapIndexedNotNull { at, other -> if (at == index) next else other })
            }
            SectionTitle(Icons.AutoMirrored.Filled.List, rds("i_application") + " " + (index + 1))
            Picker(rds("i_groupType"), application.type, types(application.type)) { replace(application.copy(type = it)) }
            RdsField(rds("i_aid"), application.aid, { replace(application.copy(aid = hex(it))) }, max = 4)
            RdsField(rds("i_messageBits"), application.message, { replace(application.copy(message = hex(it))) }, max = 4)
            TextButton(onClick = { replace(null) }) { ActionSign(rds("i_remove"), Icons.Filled.Delete) }
        }
        IconTextButton(Icons.Filled.Add, rds("i_add") + ": " + rds("i_application"), enabled = form.oda.size < MAX_ODA) {
            editor.form = editor.form.copy(oda = editor.form.oda + Oda("12A", "0000", "0000"))
        }
    }
}

@Composable
private fun AlertFieldCards(editor: RdsEditor) {
    val form = editor.form
    fun set(key: String, value: String) {
        editor.form = editor.form.with(key, value)
    }
    fun lines(text: String) = if (text.isEmpty()) emptyList() else text.uppercase(Locale.ROOT).split("\n")
    RdsCard("tmc", rds("a_tmcTitle"), Icons.Filled.Warning) {
        Fact(Icons.Filled.Science, rds("a_unverified"), Tone.WARN)
        SwitchRow(rds("a_tmcOn"), "", form["tmc"] == "1", true) { set("tmc", if (it) "1" else "0") }
        if (form["tmc"] == "1") {
            RdsField(rds("a_ltn"), form["tmc_ltn"], { set("tmc_ltn", it) }, max = 2, number = true)
            RdsField(rds("a_sid"), form["tmc_sid"], { set("tmc_sid", it) }, max = 2, number = true)
            SwitchRow(rds("a_afi"), "", form["tmc_afi"] == "1", true) { set("tmc_afi", if (it) "1" else "0") }
            RdsField(rds("a_scope"), form["tmc_scope"], { set("tmc_scope", it.uppercase(Locale.ROOT)) }, max = 4)
            Picker(rds("a_gap"), form["tmc_gap"], TMC_GAPS.map { it to it }) { set("tmc_gap", it) }
            RdsField(rds("a_repeat"), form["tmc_repeat"], { set("tmc_repeat", it) }, max = 1, number = true)
            RdsField(rds("a_provider"), form["tmc_provider"], { set("tmc_provider", it) }, max = 8)
            RdsField(rds("a_tmcMessages"), form.tmcMessages.joinToString("\n"), { editor.form = editor.form.copy(tmcMessages = lines(it)) }, lines = 3)
        }
    }
    RdsCard("ews", rds("a_ewsTitle"), Icons.Filled.Campaign) {
        Fact(Icons.Filled.Science, rds("a_unverified"), Tone.WARN)
        SwitchRow(rds("a_ewsOn"), "", form["ews"] == "1", true) { set("ews", if (it) "1" else "0") }
        if (form["ews"] == "1") {
            RdsField(rds("a_ewsId"), form["ews_id"], { set("ews_id", it.uppercase(Locale.ROOT)) }, max = 3)
            RdsField(rds("a_maxMin"), form["ews_max_min"], { set("ews_max_min", it) }, max = 4, number = true)
            RdsField(rds("a_ewsMessages"), form.ewsMessages.joinToString("\n"), { editor.form = editor.form.copy(ewsMessages = lines(it)) }, lines = 3)
        }
    }
}

/** Shown with every profile: what a lower one hides is still sent. */
@Composable
private fun OpenInputsNotice(form: RdsForm) {
    val open = listOf("now_playing", "uecp").filter { form[it] == "1" }
    if (open.isEmpty()) return
    Panel(tone = Tone.WARN) {
        Fact(Icons.Filled.Warning, rds("i_openOn"), Tone.WARN)
        open.forEach { input ->
            val who = form["${input}_allow"].ifEmpty { rds("i_anyAddress") }
            Hint(rds(if (input == "uecp") "i_uecp" else "i_nowPlaying") + ": " + rds("i_port") + " " + form["${input}_port"] + ", " + who)
        }
    }
}

@Composable
private fun problemText(problem: RdsProblem): String =
    if (problem.code == "format") {
        rds("e_format") + ": " + problem.key
    } else {
        listOf("a_", "l_", "e_", "i_").map { it + problem.code }.firstOrNull { it in RDS_STRINGS }?.let { rds(it) } ?: problem.code
    }

@Composable
private fun CheckCard(form: RdsForm, problems: List<RdsProblem>) {
    RdsCard("check", rds(if (problems.isEmpty()) "e_valid" else "e_problems"), if (problems.isEmpty()) Icons.Filled.CheckCircle else Icons.Filled.Error) {
        if (problems.isEmpty()) {
            Hint(rds("e_frames"))
            GroupChips(psFrames(form))
        } else {
            problems.forEach { Fact(Icons.Filled.Error, problemText(it), Tone.ALARM) }
        }
    }
}

private val FAILURES = mapOf(
    "warning_on" to "a_blocked", "tmc_disabled" to "a_tmcDisabled", "ews_disabled" to "a_ewsDisabled", "tmc_invalid" to "a_invalid",
    "tmc_message_invalid" to "a_invalid", "ews_invalid" to "a_invalid",
)

/** What the last request of the editor ended in. */
@Composable
internal fun RdsNotice(account: AccountController) {
    account.notice?.let { notice ->
        val tone = noticeTone(notice)
        val known = FAILURES[account.detail]
        Fact(toneIcon(tone), if (known != null) rds(known) else stringResource(noticeText(notice), account.detail), tone.takeIf { it != Tone.UNKNOWN })
    }
    if (account.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
}

/** A question before something goes to a node: what to say and what to do on a yes. */
internal class Asking(val question: String, val yes: () -> Unit)

@Composable
private fun SendCard(view: LinkView, account: AccountController, records: RecordsController, valid: Boolean) {
    val editor = account.rds
    val nodes = view.answer?.takeIf { view.connection == Connection.CONNECTED }?.nodes?.map { it.id }?.filter(::isNodeId).orEmpty()
    val node = editor.node.takeIf { it in nodes }.orEmpty()
    val alerts = records.alerts
    // While a warning is on at the node, only its end changes what it sends from here.
    val warned = alerts?.active?.any { it.node == node } == true
    val settings = serializeRds(editor.form)
    var confirmed by remember(node, account.session) { mutableStateOf(false) }
    var asking by remember(account.session) { mutableStateOf<Asking?>(null) }
    RdsCard("send", rds("e_sendRds"), Icons.AutoMirrored.Filled.Send) {
        if (Right.ORDER !in account.rights) {
            Hint(rds("e_signIn"))
        } else if (nodes.isEmpty()) {
            Hint(rds("e_noNodes"))
        } else {
            Picker(rds("e_node"), node, nodes.map { it to it }) {
                editor.node = it
                editor.sent = null
                account.clearNotice()
            }
            SwitchRow(rds("e_confirmSend"), "", confirmed, true) { confirmed = it }
            val question = rds("x_send_question").replace("{node}", node)
            IconTextButton(Icons.AutoMirrored.Filled.Send, rds("e_sendRds"), Modifier.fillMaxWidth(), valid && node.isNotEmpty() && confirmed && !warned && !account.busy) {
                asking = Asking(question) {
                    confirmed = false
                    editor.sent = null
                    account.sendRds(node, settings) { editor.sent = settings }
                }
            }
            if (warned) Fact(Icons.Filled.Warning, rds("a_blocked"), Tone.WARN)
            if (editor.sent == settings) Fact(Icons.Filled.CheckCircle, rds("e_sentRds"), Tone.OK)
            RdsNotice(account)
            if (alerts?.ews == true && editor.form["ews"] == "1" && node.isNotEmpty() && account.mayStartWarning(alerts.operatorStart == true)) {
                WarningStart(account, records, node, settings, valid, alerts.operatorStart == true)
            }
        }
    }
    asking?.let { question ->
        Confirm(question.question, {
            asking = null
            question.yes()
        }, { asking = null })
    }
}

/** A test or an alarm with the settings of the editor: a box to tick and then a question. */
@Composable
private fun WarningStart(account: AccountController, records: RecordsController, node: String, settings: String, valid: Boolean, operatorStart: Boolean) {
    var confirmed by remember(node, account.session) { mutableStateOf(false) }
    var asking by remember(account.session) { mutableStateOf<Asking?>(null) }
    SectionTitle(Icons.Filled.Campaign, rds("a_ewsTitle"))
    SwitchRow(rds("a_confirm"), "", confirmed, true) { confirmed = it }
    listOf(true to "a_startTest", false to "a_startAlarm").forEach { (test, label) ->
        val question = rds(if (test) "x_test_question" else "x_alarm_question").replace("{node}", node)
        IconTextButton(Icons.Filled.Campaign, rds(label), Modifier.fillMaxWidth(), valid && confirmed && !account.busy, toneColor(Tone.ALARM)) {
            asking = Asking(question) {
                confirmed = false
                account.startRdsWarning(node, settings, test, operatorStart) { records.refreshAlerts() }
            }
        }
    }
    Text(stringResource(R.string.warning_not_verified), style = MaterialTheme.typography.bodySmall)
    asking?.let { question ->
        Confirm(question.question, {
            asking = null
            question.yes()
        }, { asking = null })
    }
}
