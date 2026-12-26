// NEXUSWAVE-ANDROID - the live texts of the RDS of a node: names and RadioTexts in turn, data, timetable and messages.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
//
// For administrators and technicians. Only "save on the node", after its question, changes anything in the server.

package es.electrohobby3d.nexuswave

import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import java.text.DateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

private enum class Kind { TEXT, OPTIONAL_TEXT, NUMBER, OPTIONAL_NUMBER, CHECK, SELECT, WORDS, DAYS, FLAG }

private class LiveField(
    val key: String,
    val kind: Kind,
    val label: String = "l_$key",
    val options: List<Pair<String, String>> = emptyList(),
    val on: (JSONObject) -> Boolean = { true },
)

private val SOURCE_TYPES = listOf("mqtt", "http", "webhook", "icy", "file")

private fun moment(ms: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))

/** A number typed freely; the programme takes it while it can be read. */
@Composable
private fun NumberField(label: String, value: Any?, optional: Boolean, onChange: (Any?) -> Unit) {
    val given = value?.toString().orEmpty()
    var typed by remember { mutableStateOf(given) }
    // Another number came from outside: it is shown; the one being typed ("101.") is left alone.
    val shown = if (typed.toDoubleOrNull() == given.toDoubleOrNull()) typed else given
    RdsField(label, shown, { text ->
        typed = text
        val number: Any? = text.toIntOrNull() ?: text.toDoubleOrNull()?.takeIf { it.isFinite() }
        onChange(number ?: if (optional) null else 0)
    }, number = true)
}

@Composable
private fun LiveInput(field: LiveField, row: JSONObject, change: (JSONObject) -> Unit) {
    val value = if (row.isNull(field.key)) null else row.opt(field.key)
    fun set(next: Any?) = change(edited(row, field.key, next))
    val label = rds(field.label)
    when (field.kind) {
        Kind.CHECK -> SwitchRow(label, "", value == true, true) { set(it) }
        Kind.DAYS -> {
            val days = (value as? JSONArray)?.let { list -> (0 until list.length()).map { list.optInt(it) } }.orEmpty()
            Hint(label)
            // Sunday is day 0 for the server.
            Chips((0..6).map { "$it" to dayName(if (it == 0) 7 else it) }, { it.toInt() in days }) { key ->
                val day = key.toInt()
                set(jsonList(if (day in days) days - day else (days + day).sorted()))
            }
        }
        Kind.SELECT -> Picker(label, value?.toString().orEmpty(), field.options) { set(it) }
        Kind.FLAG -> Picker(label, value?.toString().orEmpty(), listOf("" to rds("l_keep"), "true" to rds("l_yes"), "false" to rds("l_no"))) {
            set(if (it.isEmpty()) null else it == "true")
        }
        Kind.WORDS -> {
            val words = (value as? JSONArray)?.let { list -> (0 until list.length()).joinToString(",") { list.optString(it) } }.orEmpty()
            RdsField(label, words, { text -> set(jsonList(if (text.isEmpty()) emptyList() else text.split(",").map { it.trimStart() })) })
        }
        Kind.NUMBER, Kind.OPTIONAL_NUMBER -> NumberField(label, value, field.kind == Kind.OPTIONAL_NUMBER) { set(it) }
        Kind.TEXT, Kind.OPTIONAL_TEXT -> RdsField(label, value?.toString().orEmpty(), { set(if (field.kind == Kind.OPTIONAL_TEXT && it.isEmpty()) null else it) })
    }
}

/** A list of rows that can be added, moved up and removed. */
@Composable
private fun LiveRows(
    title: String,
    rows: JSONArray,
    fields: List<LiveField>,
    make: (Int) -> JSONObject,
    change: (JSONArray) -> Unit,
    extra: @Composable (JSONObject, (JSONObject) -> Unit, Int) -> Unit = { _, _, _ -> },
) {
    val list = rows.objects()
    SectionTitle(Icons.AutoMirrored.Filled.List, title)
    list.forEachIndexed { position, row ->
        val set: (JSONObject) -> Unit = { next -> change(jsonList(list.mapIndexed { at, other -> if (at == position) next else other })) }
        Panel(spacing = 8.dp) {
            Text("$title ${position + 1}")
            fields.filter { it.on(row) }.forEach { LiveInput(it, row, set) }
            extra(row, set, position)
            Row {
                TextButton(enabled = position > 0, onClick = {
                    change(jsonList(list.subList(0, position - 1) + row + list[position - 1] + list.subList(position + 1, list.size)))
                }) { ActionSign(rds("l_up"), Icons.Filled.ArrowUpward) }
                TextButton(onClick = { change(jsonList(list.filterIndexed { at, _ -> at != position })) }) { ActionSign(rds("l_remove"), Icons.Filled.Delete) }
            }
        }
    }
    IconTextButton(Icons.Filled.Add, rds("l_add") + ": " + title) { change(jsonList(list + make(list.size))) }
}

private val ALIGN = listOf("left", "center", "right")

@Composable
private fun Names(rows: JSONArray, change: (JSONArray) -> Unit) {
    val fields = listOf(
        LiveField("enabled", Kind.CHECK), LiveField("text", Kind.TEXT), LiveField("seconds", Kind.NUMBER),
        LiveField("align", Kind.SELECT, options = ALIGN.map { it to rds("l_$it") }),
    )
    LiveRows(rds("l_ps"), rows, fields, { JSONObject().put("enabled", true).put("text", "{name}").put("seconds", 5).put("align", "left") }, change) { row, _, _ ->
        // What a placeholder gives is only known on the server: the preview shows it cut.
        val text = row.optString("text")
        if ('{' !in text && letters(text) > 8) Hint(rds("l_cut"))
    }
}

@Composable
private fun RadioTexts(rows: JSONArray, change: (JSONArray) -> Unit) {
    val fields = listOf(
        LiveField("enabled", Kind.CHECK), LiveField("text", Kind.TEXT),
        LiveField("by", Kind.SELECT, options = listOf("time", "count").map { it to rds("l_$it") }),
        LiveField("amount", Kind.NUMBER), LiveField("every", Kind.NUMBER), LiveField("from", Kind.TEXT), LiveField("to", Kind.TEXT),
        LiveField("date_from", Kind.OPTIONAL_TEXT), LiveField("date_to", Kind.OPTIONAL_TEXT),
    )
    LiveRows(rds("l_radiotext"), rows, fields, { JSONObject().put("enabled", true).put("text", "{name}").put("by", "time").put("amount", 30).put("every", 1) }, change)
}

@Composable
private fun Shown(shown: RdsShown?) {
    if (shown == null) return
    if (!shown.ok) Fact(Icons.Filled.Warning, shown.error ?: rds("l_failed"), Tone.ALARM)
    shown.slot?.takeIf { it.isNotEmpty() }?.let { Text(it) }
    if (shown.ps.isNotEmpty()) GroupChips(shown.ps)
    shown.radiotext?.let { Text(it) }
}

@Composable
internal fun RdsLiveCards(view: LinkView, account: AccountController) {
    val editor = account.rds
    val nodes = view.answer?.takeIf { view.connection == Connection.CONNECTED }?.nodes?.map { it.id }?.filter(::isNodeId).orEmpty()
    var node by remember(account.session) { mutableStateOf("") }
    val live = editor.live
    val draft = editor.programme?.let { JSONObject(it) }

    fun receive(body: String) {
        val read = rdsLiveOf(body)
        editor.live = read
        editor.programme = read?.programme
    }
    fun change(key: String, value: Any?) {
        editor.programme = editor.programme?.let { edited(JSONObject(it), key, value).toString() }
    }
    fun choose(next: String) {
        node = next
        editor.live = null
        editor.programme = null
        account.clearNotice()
        if (next.isNotEmpty()) account.readRdsLive(next, ::receive)
    }

    RdsCard("live", rds("l_live"), Icons.Filled.PlayArrow) {
        Hint(rds("l_liveHint"))
        Picker(rds("l_node"), node, listOf("" to rds("l_choose")) + nodes.map { it to it }) { choose(it) }
        RdsNotice(account)
        if (live != null && draft != null) {
            SwitchRow(rds("l_liveOn"), "", draft.optBoolean("enabled"), true) { change("enabled", it) }
            Hint(rds("l_usesEditor"))
            SectionTitle(Icons.Filled.Info, rds("l_onAir"))
            Text(live.slot?.ifEmpty { null } ?: rds("l_defaultContent"))
            if (live.ps.isNotEmpty()) GroupChips(live.ps)
            live.radiotext?.let { Text(it) }
            live.nextAtMs?.let { Fact(Icons.Filled.Schedule, rds("l_next") + ": " + moment(it) + " - " + live.nextSlot.ifEmpty { rds("l_defaultContent") }) }
            live.leftSeconds?.let { Fact(Icons.Filled.Schedule, rds("l_remaining") + ": " + it + " s") }
            if (!live.clockOk) Fact(Icons.Filled.Warning, rds("l_clockOff"), Tone.WARN)
            if (live.conflicts.isNotEmpty()) Fact(Icons.Filled.Warning, rds("l_conflict") + ": " + live.conflicts.joinToString(), Tone.WARN)
            IconTextButton(Icons.Filled.Refresh, rds("l_refresh"), enabled = !account.busy) { account.readRdsLive(node, ::receive) }
            val off = draft.getJSONArray("off").let { list -> (0 until list.length()).map { list.optString(it) } }
            Hint(rds("l_switches"))
            Chips(RDS_LIVE_FEATURES.map { it to rds("l_$it") }, { it !in off }) { feature -> change("off", jsonList(if (feature in off) off - feature else off + feature)) }
        }
    }
    if (live == null || draft == null) return
    ProgrammeCards(account, node, live, draft, ::change, ::receive)
}

@Composable
private fun ProgrammeCards(account: AccountController, node: String, live: RdsLiveState, draft: JSONObject, change: (String, Any?) -> Unit, receive: (String) -> Unit) {
    val editor = account.rds
    val settings = serializeRds(editor.form)
    var shown by remember(node) { mutableStateOf<Pair<String, RdsShown>?>(null) }
    var at by remember(node) { mutableStateOf("") }
    var minutes by remember(node) { mutableStateOf("60") }
    var asking by remember(node) { mutableStateOf(false) }
    var saved by remember(node) { mutableStateOf<String?>(null) }

    RdsCard("live-texts", rds("l_ps") + " / " + rds("l_radiotext"), Icons.AutoMirrored.Filled.List) {
        Hint(rds("l_placeholders"))
        Hint(rds("l_iec"))
        Picker(rds("l_language"), draft.optString("language"), STATION_LANGUAGES) { change("language", it) }
        NumberField(rds("l_freqMhz"), if (draft.isNull("frequency_mhz")) null else draft.opt("frequency_mhz"), true) { change("frequency_mhz", it ?: JSONObject.NULL) }
        Names(draft.getJSONArray("ps")) { change("ps", it) }
        IconTextButton(Icons.Filled.Add, rds("l_example")) {
            change("ps", jsonList(listOf("{name}", "{hhmm}", "{daymonth}").map { JSONObject().put("enabled", true).put("text", it).put("seconds", 5).put("align", "center") }))
        }
        RadioTexts(draft.getJSONArray("radiotext")) { change("radiotext", it) }
    }
    RdsCard("live-sources", rds("l_sources"), Icons.Filled.Info) {
        Hint(rds("l_sourceNote"))
        fun type(row: JSONObject) = row.optString("type")
        val fields = listOf(
            LiveField("enabled", Kind.CHECK), LiveField("id", Kind.TEXT),
            LiveField("type", Kind.SELECT, options = SOURCE_TYPES.map { it to it.uppercase(Locale.ROOT) }), LiveField("priority", Kind.NUMBER),
            LiveField("url", Kind.OPTIONAL_TEXT, on = { type(it) == "http" || type(it) == "icy" }), LiveField("topic", Kind.OPTIONAL_TEXT, on = { type(it) == "mqtt" }),
            LiveField("file", Kind.OPTIONAL_TEXT, on = { type(it) == "file" }), LiveField("field", Kind.OPTIONAL_TEXT, on = { type(it) != "icy" }),
            LiveField("ps_template", Kind.TEXT), LiveField("rt_template", Kind.TEXT), LiveField("fallback", Kind.TEXT), LiveField("blocked", Kind.WORDS),
            LiveField("refresh_s", Kind.NUMBER), LiveField("max_age_s", Kind.NUMBER),
        )
        LiveRows(rds("l_sources"), draft.getJSONArray("sources"), fields, {
            JSONObject().put("id", "source-${it + 1}").put("enabled", true).put("type", "webhook").put("priority", it).put("rt_template", "{artist} - {title}")
                .put("refresh_s", 10).put("max_age_s", 600).put("blocked", JSONArray())
        }, { change("sources", it) }) { row, _, position ->
            val where = "source-$position"
            IconTextButton(Icons.Filled.PlayArrow, rds("l_test"), enabled = !account.busy) {
                account.testRdsSource(row.toString(), settings) { shown = where to rdsShownOf(it) }
            }
            Shown(shown?.takeIf { it.first == where }?.second)
            live.sources.filter { it.id == row.optString("id") }.forEach { source -> Hint(source.error ?: source.ageSeconds?.let { "$it s" }.orEmpty()) }
        }
        Picker(rds("l_text_case"), draft.optString("text_case"), listOf("keep" to rds("l_asIs"), "title" to rds("l_titleCase"), "upper" to rds("l_upper"))) {
            change("text_case", it)
        }
        NumberField(rds("l_delay_s"), draft.opt("delay_s"), false) { change("delay_s", it) }
        LiveRows(rds("l_replace"), draft.getJSONArray("replace"), listOf(LiveField("find", Kind.TEXT), LiveField("with", Kind.TEXT)), { JSONObject().put("find", "").put("with", "") }, {
            change("replace", it)
        })
    }
    RdsCard("live-slots", rds("l_slots"), Icons.Filled.Schedule) {
        val fields = listOf(
            LiveField("enabled", Kind.CHECK), LiveField("name", Kind.TEXT), LiveField("days", Kind.DAYS), LiveField("from", Kind.TEXT), LiveField("to", Kind.TEXT),
            LiveField("date_from", Kind.OPTIONAL_TEXT), LiveField("date_to", Kind.OPTIONAL_TEXT), LiveField("priority", Kind.NUMBER, "l_slotPriority"),
            LiveField("sources", Kind.WORDS, "l_sourceIds"), LiveField("pty", Kind.OPTIONAL_NUMBER), LiveField("tp", Kind.FLAG), LiveField("ta", Kind.FLAG),
        )
        val slotWord = rds("l_slotName")
        LiveRows(slotWord, draft.getJSONArray("slots"), fields, {
            JSONObject().put("name", "$slotWord ${it + 1}").put("enabled", true).put("days", JSONArray()).put("from", "08:00").put("to", "20:00")
                .put("priority", 1).put("ps", JSONArray()).put("radiotext", JSONArray()).put("sources", JSONArray())
        }, { change("slots", it) }) { row, set, _ ->
            Names(row.optJSONArray("ps") ?: JSONArray()) { set(edited(row, "ps", it)) }
            RadioTexts(row.optJSONArray("radiotext") ?: JSONArray()) { set(edited(row, "radiotext", it)) }
        }
        val override = draft.optJSONObject("override")
        val names = draft.getJSONArray("slots").objects().map { it.optString("name") }.filter { it.isNotEmpty() }
        fun until() = System.currentTimeMillis() + (minutes.toLongOrNull()?.coerceIn(1, 100_000) ?: 60) * 60_000
        Picker(rds("l_override"), override?.optString("slot") ?: "-", listOf("-" to rds("l_none"), "" to rds("l_defaultContent")) + names.map { it to it }) {
            change("override", if (it == "-") JSONObject.NULL else JSONObject().put("slot", it).put("until_ms", until()))
        }
        if (override != null) {
            RdsField(rds("x_minutes"), minutes, {
                minutes = it
                change("override", JSONObject().put("slot", override.optString("slot")).put("until_ms", until()))
            }, max = 6, number = true)
            Hint(rds("x_until") + " " + moment(override.optLong("until_ms")))
        }
    }
    RdsCard("live-interrupts", rds("l_interrupts"), Icons.Filled.Schedule) {
        val fields = listOf(
            LiveField("enabled", Kind.CHECK), LiveField("from", Kind.TEXT), LiveField("to", Kind.TEXT), LiveField("days", Kind.DAYS),
            LiveField("date_from", Kind.OPTIONAL_TEXT), LiveField("date_to", Kind.OPTIONAL_TEXT), LiveField("ps", Kind.TEXT, "l_ps"),
            LiveField("radiotext", Kind.TEXT, "l_radiotext"),
        )
        LiveRows(rds("l_interrupts"), draft.getJSONArray("interrupts"), fields, {
            JSONObject().put("enabled", true).put("from", "12:00").put("to", "12:05").put("days", JSONArray()).put("radiotext", "{name}")
        }, { change("interrupts", it) })
    }
    RdsCard("live-save", rds("l_save"), Icons.Filled.Save) {
        RdsField(rds("x_moment"), at, { at = it }, max = 16)
        val time = runCatching { LocalDateTime.parse(at, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
        IconTextButton(Icons.Filled.Visibility, rds("l_show"), enabled = time != null && !account.busy) {
            time?.let { moment -> account.previewRdsLive(edited(draft, "settings", settings).toString(), moment) { shown = "preview" to rdsShownOf(it) } }
        }
        Shown(shown?.takeIf { it.first == "preview" }?.second)
        IconTextButton(Icons.Filled.Save, rds("l_save"), Modifier.fillMaxWidth(), !account.busy) { asking = true }
        if (saved != null && saved == editor.programme) Fact(Icons.Filled.Info, rds("l_saved"), Tone.OK)
        RdsNotice(account)
    }
    if (asking) {
        Confirm(rds("x_live_question").replace("{node}", node), {
            asking = false
            account.saveRdsLive(node, edited(draft, "settings", settings).toString()) {
                receive(it)
                saved = editor.programme
            }
        }, { asking = false })
    }
}
