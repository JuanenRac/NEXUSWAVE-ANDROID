// NEXUSWAVE-ANDROID - the settings of the RDS of a station: form, text form and strict validation. No Android here.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
//
// The same keys, rules and codes as the editor of NEXUSWAVE-STUDIO and core/rds_config.hpp of NEXUSWAVE-NODE-RDS; the file
// app/src/test/resources/station.rds is read and written back by all of them. Nothing here sends anything.

package es.electrohobby3d.nexuswave.model

import java.text.Normalizer
import java.util.Locale

private val INPUT_DEFAULTS = linkedMapOf(
    "uecp" to "0", "uecp_port" to "5401", "uecp_allow" to "", "uecp_pi" to "0", "uecp_site" to "0", "uecp_encoder" to "0", "uecp_psn" to "0",
    "now_playing" to "0", "now_playing_port" to "5402", "now_playing_allow" to "", "now_playing_format" to "{artist} - {title}",
    "now_playing_rtplus" to "0", "now_playing_hold" to "600",
)

private val ALERT_DEFAULTS = linkedMapOf(
    "tmc" to "0", "tmc_ltn" to "", "tmc_sid" to "0", "tmc_afi" to "0", "tmc_scope" to "N", "tmc_gap" to "5", "tmc_repeat" to "2",
    "tmc_provider" to "", "ews" to "0", "ews_id" to "", "ews_max_min" to "30",
)

/** The keys of the station, in the order they are written, with their default. */
val RDS_DEFAULTS: Map<String, String> = linkedMapOf(
    "pi" to "", "ps" to "", "ps_mode" to "static", "scroll_text" to "", "scroll_step" to "1", "scroll_repeat" to "2", "radiotext" to "",
    "pty" to "0", "tp" to "0", "ta" to "0", "music" to "1", "stereo" to "1", "artificial_head" to "0", "compressed" to "0",
    "dynamic_pty" to "0", "af" to "", "clock" to "0", "clock_offset" to "0", "ptyn" to "", "ecc" to "", "lic" to "", "long_ps" to "",
    "rtplus_title" to "", "rtplus_artist" to "", "sequence" to "", "rt_ab" to "", "schedule" to "0",
) + INPUT_DEFAULTS + ALERT_DEFAULTS

/** The keys of another network, without the "eon." prefix; "pi" starts it. */
val NETWORK_DEFAULTS: Map<String, String> = linkedMapOf("pi" to "", "ps" to "", "tp" to "0", "ta" to "0", "pty" to "0", "af" to "", "map" to "")

/** The keys of one entry of the timetable; "days" starts it. */
val SLOT_DEFAULTS: Map<String, String> = linkedMapOf(
    "days" to "1234567", "from" to "00:00", "to" to "00:00", "on" to "1", "ps" to "", "radiotext" to "", "ptyn" to "", "long_ps" to "",
    "pty" to "", "tp" to "", "ta" to "", "music" to "",
)

const val MAX_FILE_BYTES = 8192
const val MAX_NETWORKS = 8
const val MAX_AF = 25
const val MAX_MAPPED = 4
const val MAX_LONG_PS_BYTES = 32
const val MAX_SEQUENCE = 32
const val MAX_FRAMES = 40
const val MAX_FREE_GROUPS = 16
const val MAX_ODA = 4
const val MAX_SLOTS = 16
const val MAX_TMC_MESSAGES = 16
const val MAX_EWS_MESSAGES = 8
val TMC_GAPS = listOf("3", "5", "8", "11")
val FREE_TYPES = listOf("1A", "1B", "5A", "5B", "6A", "6B", "7A", "7B", "8A", "8B", "9A", "9B", "11A", "11B", "12A", "12B", "13A", "13B")

private const val HEADER = "nexuswave-rds=1"

/** One name of the list of names, with the complete transmissions it stays. */
data class RdsFrame(val repeat: String, val text: String)

/** A group the station writes itself; block C is not used by version B. */
data class FreeGroup(val type: String, val bits: String, val c: String, val d: String)

/** An open data application announced by group 3A. */
data class Oda(val type: String, val aid: String, val message: String)

data class RdsForm(
    val fields: Map<String, String> = RDS_DEFAULTS,
    val frames: List<RdsFrame> = emptyList(),
    val networks: List<Map<String, String>> = emptyList(),
    val freeGroups: List<FreeGroup> = emptyList(),
    val oda: List<Oda> = emptyList(),
    val slots: List<Map<String, String>> = emptyList(),
    val tmcMessages: List<String> = emptyList(),
    val ewsMessages: List<String> = emptyList(),
) {
    operator fun get(key: String): String = fields[key] ?: RDS_DEFAULTS.getValue(key)

    fun with(key: String, value: String): RdsForm = copy(fields = fields + (key to value))
}

internal fun nfc(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)

internal fun letters(text: String): Int = text.codePointCount(0, text.length)

/** At most [count] characters, never half of one. */
internal fun firstLetters(text: String, count: Int): String =
    if (letters(text) <= count) text else text.substring(0, text.offsetByCodePoints(0, count))

private val rdsTable: Map<Int, Int> = buildMap {
    val lower = mapOf(0x24 to '¤', 0x5e to '―', 0x60 to '‖', 0x7e to '¯')
    for (code in 0x20 until 0x7f) put((lower[code] ?: code.toChar()).code, code)
    RDS_UPPER.forEachIndexed { index, character -> put(character.code, 0x80 + index) }
    // The sharp s is drawn like a Greek beta and some decoders read it as one.
    put('β'.code, 0x8d)
}

/** One code per character, or null when a character is not in the table: nothing is ever replaced. */
fun rdsCodes(text: String): List<Int>? = text.codePoints().toArray().map { rdsTable[it] ?: return null }

private fun coded(text: String): String? = rdsCodes(nfc(text))?.joinToString("") { it.toChar().toString() }

private fun fits(text: String, maximum: Int): Boolean = rdsCodes(nfc(text)).let { it != null && it.size <= maximum }

private val NUMBER = Regex("-?[0-9]{1,4}")
private val WHOLE = Regex("-?[0-9]{1,5}")
private val DIGITS = Regex("[0-9]{1,5}")
private val PI = Regex("[0-9A-F]{4}")
private val FREQUENCY = Regex("[0-9]{2,3}\\.[0-9]")
private val HEX_BYTE = Regex("[0-9A-F]{2}")
private val HEX_WORD = Regex("[0-9A-F]{4}")
private val GROUP = Regex("[0-9]{1,4}A")
private val GROUP_TYPE = Regex("([0-9]{1,2})([AB])")
private val TIME = Regex("([01][0-9]|2[0-3]):[0-5][0-9]")
private val SEQUENCE_TYPES = setOf(0, 1, 2, 3, 10, 11, 14, 15)

private fun within(value: String, lowest: Int, highest: Int, shape: Regex = NUMBER): Boolean =
    shape.matches(value) && value.toInt() in lowest..highest

private fun inRange(value: String, lowest: Int, highest: Int): Boolean = within(value, lowest, highest, WHOLE)

private fun unsigned(value: String, lowest: Int, highest: Int): Boolean = within(value, lowest, highest, DIGITS)

private fun flag(value: String) = value == "0" || value == "1"

internal fun listOfCommas(value: String): List<String> = if (value.isEmpty()) emptyList() else value.split(",")

private fun tenths(frequency: String): Int = Math.round(frequency.toDouble() * 10).toInt()

private fun sequenceReadable(value: String): Boolean =
    listOfCommas(value).let { items -> items.size <= MAX_SEQUENCE + 1 && items.all { GROUP.matches(it) && it.dropLast(1).toInt() <= 15 } }

private fun frequencyList(value: String): Boolean =
    listOfCommas(value).let { items -> items.size <= MAX_AF + 1 && items.all { FREQUENCY.matches(it) } }

private fun mappedList(value: String): Boolean = listOfCommas(value).let { items ->
    items.size <= MAX_MAPPED + 1 && items.all { item -> item.split(">").let { sides -> sides.size == 2 && sides.all { FREQUENCY.matches(it) } } }
}

private val WHOLE_KEYS = setOf(
    "uecp_port", "uecp_site", "uecp_encoder", "uecp_psn", "now_playing_port", "now_playing_hold", "tmc_sid", "tmc_gap", "tmc_repeat", "ews_max_min",
)
private val FLAG_KEYS = setOf(
    "tp", "ta", "music", "stereo", "artificial_head", "compressed", "dynamic_pty", "clock", "schedule", "uecp", "uecp_pi", "now_playing",
    "now_playing_rtplus", "tmc", "tmc_afi", "ews",
)

/** Whether a value can be read at all; its range is judged afterwards by [validateRds]. */
private fun readable(key: String, v: String): Boolean = when {
    key in FLAG_KEYS -> flag(v)
    key in WHOLE_KEYS -> WHOLE.matches(v)
    key == "pi" -> PI.matches(v)
    key == "ps_mode" -> v == "static" || v == "scroll" || v == "frames"
    key == "scroll_step" || key == "scroll_repeat" || key == "clock_offset" -> within(v, -999, 999)
    key == "pty" -> within(v, 0, 255)
    key == "af" -> frequencyList(v)
    key == "ecc" || key == "lic" -> v.isEmpty() || HEX_BYTE.matches(v)
    key == "sequence" -> sequenceReadable(v)
    key == "rt_ab" -> v.isEmpty() || v == "change" || v == "keep"
    else -> true
}

private fun networkReadable(key: String, v: String): Boolean = when (key) {
    "pi" -> PI.matches(v)
    "tp", "ta" -> flag(v)
    "pty" -> within(v, 0, 255)
    "af" -> frequencyList(v)
    "map" -> mappedList(v)
    else -> true
}

private fun slotReadable(key: String, v: String): Boolean = when (key) {
    "from", "to" -> TIME.matches(v)
    "pty" -> inRange(v, 0, 255)
    "on", "tp", "ta", "music" -> flag(v)
    else -> true
}

private fun typeOf(text: String): String? {
    val found = GROUP_TYPE.matchEntire(text) ?: return null
    val number = found.groupValues[1].toInt()
    return if (number > 15) null else "$number${found.groupValues[2]}"
}

private fun freeReadable(group: FreeGroup): Boolean =
    typeOf(group.type) != null && HEX_BYTE.matches(group.bits) && group.bits.toInt(16) <= 31 &&
        (group.type.endsWith("B") || HEX_WORD.matches(group.c)) && HEX_WORD.matches(group.d)

private fun freeValue(group: FreeGroup): String =
    (if (group.type.endsWith("B")) listOf(group.type, group.bits, group.d) else listOf(group.type, group.bits, group.c, group.d)).joinToString(":")

private fun parseFree(value: String): FreeGroup? {
    val parts = value.split(":")
    val type = typeOf(parts[0]) ?: return null
    val b = type.endsWith("B")
    if (parts.size != if (b) 3 else 4) return null
    return FreeGroup(type, parts[1], if (b) "0000" else parts[2], parts.last()).takeIf(::freeReadable)
}

private fun odaReadable(oda: Oda): Boolean = typeOf(oda.type) != null && HEX_WORD.matches(oda.aid) && HEX_WORD.matches(oda.message)

private fun parseOda(value: String): Oda? {
    val parts = value.split(":")
    val type = typeOf(parts[0]) ?: return null
    if (parts.size != 3) return null
    return Oda(type, parts[1], parts[2]).takeIf(::odaReadable)
}

private fun freeTypeAllowed(form: RdsForm, type: String): Boolean = when {
    type !in FREE_TYPES -> false
    type == "1A" -> form["ecc"].isEmpty() && form["lic"].isEmpty() && !(form["ews"] == "1" && form["ews_id"].isNotEmpty())
    // Traffic messages travel in 8A, emergency warnings in 9A and RadioText Plus in 11A.
    type == "8A" && form["tmc"] == "1" -> false
    type == "9A" && form["ews"] == "1" -> false
    type == "11A" -> form["rtplus_title"].isEmpty() && form["rtplus_artist"].isEmpty() && form["now_playing_rtplus"] != "1"
    else -> true
}

private fun slotLines(slot: Map<String, String>): List<String> = buildList {
    add("slot.days=${slot["days"].orEmpty()}")
    for (key in SLOT_DEFAULTS.keys) {
        if (key == "days") continue
        val value = slot[key].orEmpty()
        val written = if (key == "on") value != "1" else value.isNotEmpty()
        if (written) add("slot.$key=${nfc(value)}")
    }
}

// Written only when they hold something: a node with an older engine refuses a text that has them.
private val OPTIONAL = setOf("ptyn", "ecc", "lic", "long_ps", "rtplus_title", "rtplus_artist", "sequence", "rt_ab")

// The same for the switches of the live inputs: written only when they are not as from the factory.
private val WHEN_CHANGED = setOf("schedule") + INPUT_DEFAULTS.keys

/** A key of traffic messages or warnings is written only while its feature is on. */
private fun alertWritten(key: String, form: RdsForm): Boolean {
    val feature = if (key.startsWith("tmc")) "tmc" else "ews"
    return form[feature] == "1" && (key == feature || form[key] != ALERT_DEFAULTS[key])
}

fun serializeRds(form: RdsForm): String {
    val lines = mutableListOf(HEADER)
    for ((key, factory) in RDS_DEFAULTS) {
        val value = form[key]
        if (key in ALERT_DEFAULTS) {
            if (alertWritten(key, form)) lines.add("$key=${nfc(value)}")
            continue
        }
        if (key in WHEN_CHANGED && value == factory) continue
        // A PI that is not there is not written as an empty one, which could not be read back.
        if (!(key in OPTIONAL || key == "pi") || value.isNotEmpty()) lines.add("$key=${nfc(value)}")
    }
    if (form["ps_mode"] == "frames") form.frames.forEach { lines.add("ps_frame=${it.repeat}:${nfc(it.text)}") }
    form.freeGroups.forEach { lines.add("free_group=${freeValue(it)}") }
    form.oda.forEach { lines.add("oda=${it.type}:${it.aid}:${it.message}") }
    form.slots.forEach { lines.addAll(slotLines(it)) }
    if (form["tmc"] == "1") form.tmcMessages.filter { it.isNotEmpty() }.forEach { lines.add("tmc_message=$it") }
    if (form["ews"] == "1") form.ewsMessages.filter { it.isNotEmpty() }.forEach { lines.add("ews_message=$it") }
    for (network in form.networks) {
        NETWORK_DEFAULTS.keys.forEach { lines.add("eon.$it=${nfc(network[it].orEmpty())}") }
    }
    return lines.joinToString("\n") + "\n"
}

sealed interface RdsParsed {
    data class Ok(val form: RdsForm) : RdsParsed

    data class Refused(val line: Int) : RdsParsed
}

private val FRAME_LINE = Regex("([0-9]{1,3}):(.*)")

/** Reads the text form. An unknown or repeated key, or a value that cannot be read, refuses the whole text. */
fun parseRds(text: String): RdsParsed {
    if (text.toByteArray().size > MAX_FILE_BYTES) return RdsParsed.Refused(0)
    val fields = LinkedHashMap(RDS_DEFAULTS)
    val frames = mutableListOf<RdsFrame>()
    val networks = mutableListOf<LinkedHashMap<String, String>>()
    val groups = mutableListOf<FreeGroup>()
    val oda = mutableListOf<Oda>()
    val slots = mutableListOf<LinkedHashMap<String, String>>()
    val tmc = mutableListOf<String>()
    val ews = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    var inNetwork = mutableSetOf<String>()
    var inSlot = mutableSetOf<String>()
    var header = false
    text.split("\n").forEachIndexed { index, raw ->
        val line = raw.removeSuffix("\r")
        val refused = RdsParsed.Refused(index + 1)
        if (line.isEmpty()) return@forEachIndexed
        if (!header) {
            if (line != HEADER) return refused
            header = true
            return@forEachIndexed
        }
        val equals = line.indexOf('=')
        if (equals < 0) return refused
        val key = line.substring(0, equals)
        val value = line.substring(equals + 1)
        when {
            key == "tmc_message" || key == "ews_message" -> {
                val list = if (key == "tmc_message") tmc else ews
                if (value.isEmpty() || list.size >= if (key == "tmc_message") MAX_TMC_MESSAGES else MAX_EWS_MESSAGES) return refused
                list.add(value)
            }
            // A file never carries an alarm: it is started by a person.
            key == "ews_alarm" -> if (value != "off") return refused
            key == "ps_frame" -> {
                val found = FRAME_LINE.matchEntire(value)
                if (found == null || frames.size >= MAX_FRAMES) return refused
                frames.add(RdsFrame(found.groupValues[1], found.groupValues[2]))
            }
            key == "free_group" -> {
                val group = parseFree(value)
                if (group == null || groups.size >= MAX_FREE_GROUPS) return refused
                groups.add(group)
            }
            key == "oda" -> {
                val application = parseOda(value)
                if (application == null || oda.size >= MAX_ODA) return refused
                oda.add(application)
            }
            // Starts an entry of the timetable; the "slot." keys after it belong to it.
            key == "slot.days" -> {
                if (slots.size >= MAX_SLOTS) return refused
                slots.add(LinkedHashMap(SLOT_DEFAULTS).also { it["days"] = value })
                inSlot = mutableSetOf()
            }
            key.startsWith("slot.") -> {
                val name = key.removePrefix("slot.")
                val slot = slots.lastOrNull()
                if (slot == null || name in inSlot || name == "days" || name !in SLOT_DEFAULTS || !slotReadable(name, value)) return refused
                inSlot.add(name)
                slot[name] = value
            }
            key == "eon.pi" -> {
                if (networks.size >= MAX_NETWORKS || !PI.matches(value)) return refused
                networks.add(LinkedHashMap(NETWORK_DEFAULTS).also { it["pi"] = value })
                inNetwork = mutableSetOf()
            }
            key.startsWith("eon.") -> {
                val name = key.removePrefix("eon.")
                val network = networks.lastOrNull()
                if (network == null || name in inNetwork || name !in NETWORK_DEFAULTS || !networkReadable(name, value)) return refused
                inNetwork.add(name)
                network[name] = value
            }
            else -> {
                if (key in seen || key !in RDS_DEFAULTS || !readable(key, value)) return refused
                seen.add(key)
                fields[key] = value
            }
        }
    }
    if (!header) return RdsParsed.Refused(1)
    // What belongs to a feature that is off is not kept: it would not be written back.
    for ((key, factory) in ALERT_DEFAULTS) {
        if (fields[if (key.startsWith("tmc")) "tmc" else "ews"] != "1") fields[key] = factory
    }
    return RdsParsed.Ok(
        RdsForm(
            fields, frames, networks, groups, oda, slots,
            if (fields["tmc"] == "1") tmc else emptyList(), if (fields["ews"] == "1") ews else emptyList(),
        ),
    )
}

/** [code] is that of the node, or "format" with the [key] that cannot be read. */
data class RdsProblem(val code: String, val key: String = "")

private fun ipv4OrEmpty(value: String): Boolean =
    value.isEmpty() || value.split(".").let { parts -> parts.size == 4 && parts.all { it.length in 1..9 && it.all { c -> c in '0'..'9' } && it.toInt() <= 255 } }

private fun longNameValid(text: String): Boolean {
    val name = nfc(text)
    return name.toByteArray().size <= MAX_LONG_PS_BYTES && name.none { it < ' ' || it == '\u007f' }
}

private fun inputProblems(f: RdsForm): List<String> = buildList {
    if (!inRange(f["uecp_port"], 1, 65535) || !inRange(f["now_playing_port"], 1, 65535) || f["uecp_port"].toIntOrNull() == f["now_playing_port"].toIntOrNull()) {
        add("input_port_invalid")
    }
    if (!ipv4OrEmpty(f["uecp_allow"]) || !ipv4OrEmpty(f["now_playing_allow"])) add("input_allow_invalid")
    if (!inRange(f["uecp_site"], 0, 1023) || !inRange(f["uecp_encoder"], 0, 63) || !inRange(f["uecp_psn"], 0, 255)) add("uecp_address_invalid")
    if (f["now_playing_format"].isEmpty() || !longNameValid(f["now_playing_format"]) || !inRange(f["now_playing_hold"], 0, 86400)) add("now_playing_invalid")
}

private val FIELD_BITS = intArrayOf(3, 3, 5, 5, 5, 8, 8, 8, 8, 11, 16, 16, -1, 16, 0, -1)
private val EXTENT = Regex("[+-][0-7]")

/** "LOCATION:EVENT:+EXTENT:DURATION:DIVERSION" and then ":LABEL=VALUE", with at most four groups of optional fields. */
fun tmcMessageValid(text: String): Boolean {
    val parts = text.split(":")
    fun at(index: Int) = parts.getOrElse(index) { "" }
    if (!unsigned(at(0), 1, 65535) || !unsigned(at(1), 1, 2047) || !EXTENT.matches(at(2)) || !unsigned(at(3), 0, 7) || (at(4) != "0" && at(4) != "1")) return false
    val fields = parts.drop(5)
    if (fields.isEmpty()) return true
    var bits = (if (at(3).toInt() > 0) 7 else 0) + (if (at(4) == "1") 7 else 0)
    for (field in fields) {
        val pair = field.split("=")
        if (pair.size > 2 || !unsigned(pair[0], 0, 15)) return false
        val size = FIELD_BITS[pair[0].toInt()]
        if (size < 0 || !unsigned(pair.getOrElse(1) { "" }, 0, (1 shl size) - 1)) return false
        bits += 4 + size
    }
    return bits <= 4 * 28
}

private val EWS_MESSAGE = Regex("[01][0-9A-F]:[0-9A-F]{4}:[0-9A-F]{4}")

fun ewsMessageValid(text: String): Boolean = EWS_MESSAGE.matches(text) && text.substring(0, 2).toInt(16) <= 31

private fun alertProblems(f: RdsForm): List<String> = buildList {
    val tmc = f.tmcMessages.filter { it.isNotEmpty() }
    val ews = f.ewsMessages.filter { it.isNotEmpty() }
    if (f["tmc"] == "1") {
        val scope = f["tmc_scope"]
        if (!unsigned(f["tmc_ltn"], 1, 63) || !unsigned(f["tmc_sid"], 0, 63) || f["tmc_gap"] !in TMC_GAPS || !unsigned(f["tmc_repeat"], 1, 3) ||
            !Regex("[INRU]{1,4}").matches(scope) || scope.toSet().size != scope.length || letters(f["tmc_provider"]) > 8
        ) {
            add("tmc_invalid")
        }
        if (tmc.size > MAX_TMC_MESSAGES || !tmc.all(::tmcMessageValid)) add("tmc_message_invalid")
    }
    if (f["ews"] == "1") {
        if (!Regex("([0-9A-F]{3})?").matches(f["ews_id"]) || !unsigned(f["ews_max_min"], 0, 1440) || ews.size > MAX_EWS_MESSAGES || !ews.all(::ewsMessageValid)) {
            add("ews_invalid")
        }
    }
}

private fun slotValid(slot: Map<String, String>): Boolean {
    fun at(key: String) = slot[key].orEmpty()
    val days = at("days")
    return days.isNotEmpty() && days.all { it in '1'..'7' } && days.toSet().size == days.length && TIME.matches(at("from")) && TIME.matches(at("to")) &&
        fits(at("ps"), 8) && fits(at("radiotext"), 64) && fits(at("ptyn"), 8) && longNameValid(at("long_ps")) && (at("pty").isEmpty() || inRange(at("pty"), 0, 31))
}

private fun piValid(pi: String) = PI.matches(pi) && pi[0] != '0'

private fun inBand(frequency: String) = tenths(frequency) in 876..1079

private fun afValid(value: String): Boolean =
    listOfCommas(value).let { items -> items.size <= MAX_AF && items.all(::inBand) && items.map(::tenths).toSet().size == items.size }

/** A RadioText Plus tag names a part of the RadioText. */
private fun tagValid(tag: String, radiotext: String): Boolean {
    if (tag.isEmpty()) return true
    val part = coded(tag)
    val whole = coded(radiotext)
    return part != null && whole != null && part.length <= 64 && part in whole
}

// Keys whose unreadable value is told with the code of the node instead of as a format error.
private val JUDGED = setOf("pi", "ecc", "lic", "sequence", "uecp_port", "now_playing_port", "uecp_site", "uecp_encoder", "uecp_psn", "now_playing_hold")

/** Everything that stops the settings from being sent; empty means they can be. */
fun validateRds(form: RdsForm): List<RdsProblem> {
    val problems = LinkedHashSet<RdsProblem>()
    fun add(code: String, key: String = "") {
        problems.add(RdsProblem(code, key))
    }
    // A missing PI is told as an invalid one, not as a format error.
    for (key in RDS_DEFAULTS.keys) if (key !in JUDGED && !readable(key, form[key])) add("format", key)
    for (network in form.networks) {
        for (key in NETWORK_DEFAULTS.keys) if (key != "pi" && !networkReadable(key, network[key].orEmpty())) add("format", "eon.$key")
    }
    if (problems.isNotEmpty()) return problems.toList()

    inputProblems(form).forEach { add(it) }
    alertProblems(form).forEach { add(it) }
    if (form.freeGroups.size > MAX_FREE_GROUPS || !form.freeGroups.all { freeReadable(it) && freeTypeAllowed(form, it.type) }) add("free_group_invalid")
    if (form.oda.size > MAX_ODA || !form.oda.all { odaReadable(it) && it.aid != "0000" && freeTypeAllowed(form, it.type) }) add("oda_invalid")
    if (form.slots.size > MAX_SLOTS || !form.slots.all(::slotValid)) add("slot_invalid")
    // The node does not read a text of more than this.
    if (serializeRds(form).toByteArray().size > MAX_FILE_BYTES) add("file_too_long")

    if (!piValid(form["pi"])) add("pi_invalid")
    if (!fits(form["ps"], 8)) add("ps_invalid")
    if (!fits(form["scroll_text"], 64) || (form["ps_mode"] == "scroll" && form["scroll_text"].isEmpty())) add("scroll_text_invalid")
    if (form["ps_mode"] == "frames" && (form.frames.isEmpty() || form.frames.size > MAX_FRAMES || !form.frames.all { within(it.repeat, 2, 99) && fits(it.text, 8) })) {
        add("ps_frame_invalid")
    }
    if (!within(form["scroll_step"], 1, 8)) add("scroll_step_invalid")
    if (!within(form["scroll_repeat"], 2, 16)) add("scroll_repeat_invalid")
    if (!fits(form["radiotext"], 64)) add("radiotext_invalid")
    if (!within(form["pty"], 0, 31)) add("pty_invalid")
    if (!afValid(form["af"])) add("af_invalid")
    if (!within(form["clock_offset"], -24, 28)) add("clock_offset_invalid")
    if (form.networks.size > MAX_NETWORKS) add("eon_too_many")
    if (!fits(form["ptyn"], 8)) add("ptyn_invalid")
    if (!readable("ecc", form["ecc"])) add("ecc_invalid")
    val lic = form["lic"]
    if (!readable("lic", lic) || (lic.isNotEmpty() && lic.toInt(16) > 127)) add("lic_invalid")
    if (!longNameValid(form["long_ps"])) add("long_ps_invalid")
    if (!tagValid(form["rtplus_title"], form["radiotext"])) add("rtplus_title_invalid")
    if (!tagValid(form["rtplus_artist"], form["radiotext"])) add("rtplus_artist_invalid")
    // Two tags travel together: the artist has to fit in the shorter place.
    if (form["rtplus_title"].isNotEmpty() && (coded(form["rtplus_artist"])?.length ?: 0) > 32) add("rtplus_artist_invalid")
    val sequence = form["sequence"]
    if (sequence.isNotEmpty()) {
        val items = listOfCommas(sequence)
        val known = sequenceReadable(sequence) && items.size <= MAX_SEQUENCE && items.all { item ->
            val number = item.dropLast(1).toInt()
            number in SEQUENCE_TYPES || form.freeGroups.any { it.type == "${number}A" }
        }
        if (!known) add("sequence_invalid")
        // The name, the traffic flags and the frequencies travel in 0A: it keeps at least two groups in five.
        if (sequenceReadable(sequence) && items.count { it.dropLast(1).toInt() == 0 } * 5 < items.size * 2) add("sequence_needs_0a")
    }
    val seen = mutableSetOf<String>()
    for (other in form.networks) {
        fun at(key: String) = other[key].orEmpty()
        if (!piValid(at("pi")) || at("pi") == form["pi"] || at("pi") in seen) add("eon_pi_invalid")
        seen.add(at("pi"))
        if (!fits(at("ps"), 8)) add("eon_ps_invalid")
        if (!within(at("pty"), 0, 31)) add("eon_pty_invalid")
        if (at("ta") == "1" && at("tp") != "1") add("eon_ta_without_tp")
        if (!afValid(at("af"))) add("eon_af_invalid")
        val map = listOfCommas(at("map"))
        if (map.size > MAX_MAPPED || !map.all { pair -> pair.split(">").all(::inBand) }) add("eon_map_invalid")
    }
    // TA without TP says "I carry information about a station with traffic announcements": there must be one.
    if (form["ta"] == "1" && form["tp"] != "1" && form.networks.none { it["tp"] == "1" }) add("ta_without_tp")
    return problems.toList()
}

/** The eight character names a receiver is sent, in order. */
fun psFrames(form: RdsForm): List<String> {
    fun eight(text: String) = firstLetters(text, 8).let { it + " ".repeat(8 - letters(it)) }
    if (form["ps_mode"] == "frames" && form.frames.isNotEmpty()) return form.frames.map { eight(nfc(it.text)) }
    val scroll = form["ps_mode"] == "scroll"
    val text = nfc(form[if (scroll) "scroll_text" else "ps"])
    val length = letters(text)
    if (length <= 8 || !scroll) return listOf(eight(text))
    val last = length - 8
    val step = maxOf(1, form["scroll_step"].toIntOrNull() ?: 1)
    fun window(at: Int) = firstLetters(text.substring(text.offsetByCodePoints(0, at)), 8)
    return (0 until last step step).map(::window) + window(last)
}

/** The group types that carry what the settings hold, besides 0A. */
fun contentGroups(form: RdsForm): List<String> {
    val plus = form["rtplus_title"].isNotEmpty() || form["rtplus_artist"].isNotEmpty()
    val wanted = listOf(
        "1A" to (form["ecc"].isNotEmpty() || form["lic"].isNotEmpty()), "2A" to form["radiotext"].isNotEmpty(), "3A" to (plus || form.oda.isNotEmpty()),
        "10A" to form["ptyn"].isNotEmpty(), "11A" to plus, "14A" to form.networks.isNotEmpty(), "15A" to form["long_ps"].isNotEmpty(),
    )
    return (wanted.filter { it.second }.map { it.first } + form.freeGroups.map { it.type }).distinct()
}

/** With a sequence of its own, what it leaves out is not sent. */
fun missingFromSequence(form: RdsForm): List<String> {
    if (form["sequence"].isEmpty()) return emptyList()
    val sent = listOfCommas(form["sequence"]).mapNotNull { item -> item.dropLast(1).toIntOrNull()?.let { "${it}A" } }.toSet()
    return contentGroups(form).filter { it !in sent }
}

/** The RadioText cut into what RadioText Plus names as "title" and as "artist", and the rest (null). */
fun radiotextParts(form: RdsForm): List<Pair<String, String?>> {
    val whole = nfc(form["radiotext"])
    val marks = listOf("title", "artist")
        .map { tag -> nfc(form["rtplus_$tag"]).let { part -> Triple(tag, if (part.isEmpty()) -1 else whole.indexOf(part), part.length) } }
        .filter { it.second >= 0 }
        .sortedBy { it.second }
    val parts = mutableListOf<Pair<String, String?>>()
    var done = 0
    for ((tag, at, length) in marks) {
        if (at < done) continue
        if (at > done) parts.add(whole.substring(done, at) to null)
        done = at + length
        parts.add(whole.substring(at, done) to tag)
    }
    if (done < whole.length) parts.add(whole.substring(done) to null)
    return parts
}

/** The settings with an alarm or a test added. An alarm is never part of the form or of a file. */
fun withAlarm(settings: String, test: Boolean): String = "${settings}ews_alarm=${if (test) "test" else "alarm"}\n"

// ------------------------------------------------------------------------------------------- the ways of showing the name

enum class Presentation { STATIC, DYNAMIC, SCROLL, WORD, PAGE }

enum class Alignment8 { LEFT, CENTER, RIGHT }

/** About one and a half complete names are sent each second. */
private const val NAMES_PER_S = 1.4

fun repeatOf(seconds: Int): Int = Math.round(seconds * NAMES_PER_S).toInt().coerceIn(2, 99)

fun secondsOf(repeat: Int): Int = Math.round(repeat / NAMES_PER_S).toInt()

/** A name in its eight places; what does not fit is cut. */
fun aligned(text: String, align: Alignment8): String {
    val name = firstLetters(text, 8).trim()
    val free = 8 - letters(name)
    val before = when (align) {
        Alignment8.LEFT -> 0
        Alignment8.RIGHT -> free
        Alignment8.CENTER -> free / 2
    }
    return " ".repeat(before) + name
}

private fun cut(word: String): List<String> = word.codePoints().toArray().toList().chunked(8).map { String(it.toIntArray(), 0, it.size) }

/** Words packed into blocks of at most eight characters. */
fun packWords(text: String): List<String> {
    val blocks = mutableListOf<String>()
    var open = false
    for (word in text.split(" ").filter { it.isNotEmpty() }) {
        val last = blocks.lastOrNull()
        if (open && last != null && letters(last) + 1 + letters(word) <= 8) {
            blocks[blocks.lastIndex] = "$last $word"
            continue
        }
        blocks.addAll(cut(word))
        open = letters(word) <= 8
    }
    return blocks
}

fun messageFrames(mode: Presentation, text: String, seconds: Int, align: Alignment8): List<RdsFrame> =
    (if (mode == Presentation.WORD) text.split(" ").filter { it.isNotEmpty() }.flatMap(::cut) else packWords(text))
        .take(MAX_FRAMES)
        .map { RdsFrame(repeatOf(seconds).toString(), aligned(it, align)) }

/** Which presentation a list of names was made with, so that a file read back shows the same choice. */
fun presentationOf(form: RdsForm): Presentation {
    val mode = form["ps_mode"]
    if (mode == "static") return Presentation.STATIC
    if (mode == "scroll") return Presentation.SCROLL
    val message = form["scroll_text"]
    fun same(made: List<RdsFrame>) = made.map { it.text.trim() } == form.frames.map { it.text.trim() }
    return when {
        message.isNotEmpty() && same(messageFrames(Presentation.PAGE, message, 3, Alignment8.LEFT)) -> Presentation.PAGE
        message.isNotEmpty() && same(messageFrames(Presentation.WORD, message, 3, Alignment8.LEFT)) -> Presentation.WORD
        else -> Presentation.DYNAMIC
    }
}

/** A frequency typed or touched on the dial, as the settings write it. */
fun frequencyText(mhz: Double): String = String.format(Locale.ROOT, "%.1f", mhz)
