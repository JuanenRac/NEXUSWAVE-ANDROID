// NEXUSWAVE-ANDROID - the live texts of the RDS of a node, as the server keeps them. No Android here.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
//
// The programme is edited as the JSON object the server answered, so what this application does not know is kept.

package es.electrohobby3d.nexuswave.model

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** The parts of a programme that can be switched off while they keep what they hold. */
val RDS_LIVE_FEATURES = listOf("ps", "radiotext", "sources", "interrupts", "slots", "replace", "clock", "frequency")

private val LISTS = listOf("radiotext", "ps", "slots", "sources", "interrupts", "replace", "off")

data class RdsSourceState(val id: String, val ageSeconds: Long?, val error: String?)

/** What the server says of the node besides its programme. */
data class RdsLiveState(
    val programme: String,
    val slot: String?,
    val ps: List<String>,
    val radiotext: String?,
    val nextAtMs: Long?,
    val nextSlot: String,
    val leftSeconds: Long?,
    val clockOk: Boolean,
    val sources: List<RdsSourceState>,
    val conflicts: List<String>,
)

/** A preview or the test of a source. */
data class RdsShown(val ok: Boolean, val error: String?, val slot: String?, val ps: List<String>, val radiotext: String?)

private fun JSONObject.word(name: String): String? = if (isNull(name)) null else optString(name)

private fun strings(list: JSONArray?): List<String> = list?.let { (0 until it.length()).map { index -> it.optString(index) } }.orEmpty()

fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

fun rdsLiveOf(body: String): RdsLiveState? = try {
    val all = JSONObject(body)
    val programme = all.optJSONObject("programme")
    val sources = all.optJSONArray("sources")
    val conflicts = all.optJSONArray("conflicts")
    if (programme == null || sources == null || conflicts == null || programme.opt("enabled") !is Boolean || programme.opt("settings") !is String ||
        LISTS.any { programme.optJSONArray(it) == null }
    ) {
        null
    } else {
        val next = all.optJSONObject("next")
        RdsLiveState(
            programme = programme.toString(),
            slot = all.word("slot"),
            ps = strings(all.optJSONArray("ps")),
            radiotext = all.word("radiotext"),
            nextAtMs = next?.optLong("at_ms"),
            nextSlot = next?.optString("slot").orEmpty(),
            leftSeconds = all.optJSONObject("turn")?.optLong("left_s"),
            clockOk = all.optBoolean("clock_ok", true),
            sources = sources.objects().map { RdsSourceState(it.optString("id"), if (it.isNull("age_s")) null else it.optLong("age_s"), it.word("error")) },
            conflicts = (0 until conflicts.length()).mapNotNull { conflicts.optJSONArray(it) }.map { strings(it).joinToString(" / ") },
        )
    }
} catch (_: JSONException) {
    null
}

fun rdsShownOf(body: String): RdsShown = try {
    val all = JSONObject(body)
    RdsShown(
        ok = !all.has("ok") || all.optBoolean("ok"),
        error = all.word("error"),
        slot = all.word("slot"),
        ps = strings(all.optJSONArray("ps")),
        radiotext = all.word("radiotext"),
    )
} catch (_: JSONException) {
    RdsShown(false, null, null, emptyList(), null)
}

/** A copy of [from] with [key] set; a null value leaves the object without it. */
fun edited(from: JSONObject, key: String, value: Any?): JSONObject = JSONObject(from.toString()).also { copy ->
    if (value == null) copy.remove(key) else copy.put(key, value)
}

fun jsonList(rows: List<Any>): JSONArray = JSONArray().also { list -> rows.forEach { list.put(it) } }
