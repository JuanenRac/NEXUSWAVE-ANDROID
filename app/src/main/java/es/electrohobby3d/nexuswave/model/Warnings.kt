// NEXUSWAVE-ANDROID - emergency warnings (EWS) and the switches of warnings and traffic messages, as the server answers them.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import org.json.JSONException
import org.json.JSONObject

private val NODE = Regex("^[a-z0-9][a-z0-9-]{0,62}$")

/**
 * A warning a person started on a node. [endMs] is null while it is on; [maxSeconds] is 0 when it has no time limit.
 * It says what the server sent, not what is on the air.
 */
data class Warning(
    val node: String,
    val test: Boolean,
    val startMs: Long,
    val endMs: Long?,
    val endReason: String,
    val maxSeconds: Long,
    val by: String,
    val endedBy: String,
    val answered: Boolean,
    val simulated: Boolean,
)

/** The switches of the server, off from the factory, and the warnings that are on. [operatorStart] is null on a server without it. */
data class Alerts(val tmc: Boolean, val ews: Boolean, val active: List<Warning>, val operatorStart: Boolean? = null)

private fun parse(body: String): JSONObject? = try {
    JSONObject(body)
} catch (_: JSONException) {
    null
}

/** Entries that do not follow the contract are left out; a server from before the warnings has no list. */
fun warningsIn(data: JSONObject?, name: String): List<Warning> {
    val list = data?.optJSONArray(name) ?: return emptyList()
    return (0 until list.length()).mapNotNull { index ->
        val item = list.optJSONObject(index) ?: return@mapNotNull null
        val node = item.optString("node_id").takeIf(NODE::matches) ?: return@mapNotNull null
        val state = item.optString("state")
        if (state != "test" && state != "alarm") return@mapNotNull null
        Warning(
            node, state == "test", item.optLong("start_ms"),
            if (item.has("end_ms") && !item.isNull("end_ms")) item.optLong("end_ms") else null,
            item.optString("end_reason").take(16), item.optLong("max_s").coerceAtLeast(0),
            item.optString("by").take(64), item.optString("ended_by").take(64),
            item.optBoolean("answered"), item.optBoolean("simulated"),
        )
    }
}

fun alertsOf(body: String): Alerts? {
    val data = parse(body) ?: return null
    if (data.opt("tmc") !is Boolean || data.opt("ews") !is Boolean || data.optJSONArray("active") == null) return null
    return Alerts(data.optBoolean("tmc"), data.optBoolean("ews"), warningsIn(data, "active"), data.opt("operator_start") as? Boolean)
}

/** Whether the nodes' silences are being written down; null when the answer does not say. */
fun silenceLogOf(body: String): Boolean? = parse(body)?.opt("silence_log") as? Boolean
