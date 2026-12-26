// NEXUSWAVE-ANDROID - alarms, audio and RDS, main and backup chains and orders, as the server answers them. No Android here.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.*
import es.electrohobby3d.nexuswave.network.*
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private val ID = Regex("^[a-z0-9][a-z0-9-]{0,62}$")

/** A node name that may be written into the path of a request. */
fun isNodeId(text: String): Boolean = ID.matches(text)
private val CODE = Regex("^[a-z0-9_]{1,64}$")

enum class Severity { INFO, WARNING, CRITICAL }

data class Alarm(
    val node: String,
    val code: String,
    val severity: Severity,
    val message: String,
    val acknowledged: Boolean,
    val acknowledgedBy: String,
    val sinceMs: Long = 0,
)

/** [actor] is who acknowledged it; empty for the other kinds. */
data class AlarmChange(val node: String, val code: String, val severity: Severity, val kind: String, val atMs: Long = 0, val actor: String = "")

data class Alarms(val active: List<Alarm>, val history: List<AlarmChange>)

/** [levelDbfs] and the other figures of a node of the audio chain, with what it says of its RDS. */
data class AudioNode(
    val node: String,
    val levelDbfs: Double,
    val driftPpm: Double,
    val received: Long,
    val lost: Long,
    val reordered: Long,
    val limiterEnabled: Boolean,
    val limiterActive: Boolean,
    val pi: String,
    val ps: String,
    /** Null when the node or the server gives none. */
    val meters: Meters? = null,
    val updatedMs: Long = 0,
    val simulated: Boolean = false,
)

data class AudioChain(val simulated: Boolean, val nodes: List<AudioNode>)

enum class Leg(val wire: String) { MAIN("main"), BACKUP("backup") }

data class LegState(val leg: Leg, val health: String, val usable: Boolean, val reasons: List<String>)

data class SwitchEvent(val sequence: Long, val kind: String, val reason: String, val leg: Leg?, val by: String)

/** A main and backup chain. [locks] are the reasons that stop automatic switching. */
data class Chain(val id: String, val active: Leg, val manual: Boolean, val locks: List<String>, val legs: List<LegState>, val events: List<SwitchEvent> = emptyList())

data class Redundancy(val simulated: Boolean, val chains: List<Chain>)

private fun parse(body: String): JSONObject? = try {
    JSONObject(body)
} catch (_: JSONException) {
    null
}

internal fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

private fun JSONArray.words(): List<String> = (0 until length()).map { optString(it).take(64) }

private fun severityOf(text: String): Severity? = Severity.entries.firstOrNull { it.name.equals(text, ignoreCase = true) }

private fun legOf(text: String): Leg? = Leg.entries.firstOrNull { it.wire == text }

/** Entries that do not follow the contract are left out; null when the answer is not one of the alarms. */
fun alarmsOf(body: String): Alarms? {
    val data = parse(body) ?: return null
    val active = data.optJSONArray("active") ?: return null
    val history = data.optJSONArray("history") ?: return null
    return Alarms(
        active.objects().mapNotNull {
            val severity = severityOf(it.optString("severity")) ?: return@mapNotNull null
            val node = it.optString("node_id")
            val code = it.optString("code")
            if (!ID.matches(node) || !CODE.matches(code)) return@mapNotNull null
            Alarm(node, code, severity, it.optString("message").take(256), it.optBoolean("acknowledged"), it.optString("acknowledged_by").take(64), it.optLong("since_ms"))
        },
        history.objects().mapNotNull {
            val severity = severityOf(it.optString("severity")) ?: return@mapNotNull null
            AlarmChange(it.optString("node_id"), it.optString("code"), severity, it.optString("kind"), it.optLong("at_ms"), it.optString("actor").take(64))
        },
    )
}

/** The network readings of one node; a metric that is not there does not apply and is never read as zero. */
data class PathNode(val node: String, val simulated: Boolean, val pathDown: Boolean, val metrics: Map<String, Double>)

val NETWORK_METRICS = listOf("sync_error_us", "path_a_up", "path_b_up", "path_a_missed", "path_b_missed", "path_differential_ms")

/** Null when the answer is not one of the network readings. */
fun networkOf(body: String): List<PathNode>? {
    val nodes = parse(body)?.optJSONArray("nodes") ?: return null
    return nodes.objects().mapNotNull {
        val id = it.optString("node_id")
        val metrics = it.optJSONObject("metrics") ?: return@mapNotNull null
        if (!ID.matches(id)) return@mapNotNull null
        val values = NETWORK_METRICS.mapNotNull { name -> metrics.optDouble(name).takeIf { v -> !v.isNaN() && !v.isInfinite() }?.let { v -> name to v } }
        PathNode(id, it.optBoolean("simulated"), it.optBoolean("path_down"), values.toMap())
    }
}

/** NEXUSWAVE-MONITORING ends the message of an alarm of simulated readings with this mark. */
private const val SIMULATED_MARK = "[simulated]"

data class Reading(val text: String, val simulated: Boolean)

/** The reading a message holds, without the mark, and whether it had it. */
fun readingOf(message: String): Reading {
    val text = message.trim()
    return if (text.endsWith(SIMULATED_MARK)) Reading(text.removeSuffix(SIMULATED_MARK).trim(), true) else Reading(text, false)
}

/** "8 s", "2 min 5 s" or "3 h 20 min": the unit symbols are the same in the eight languages. */
fun durationText(ms: Long): String {
    val seconds = (maxOf(0L, ms) + 500) / 1000
    return when {
        seconds < 60 -> "$seconds s"
        seconds < 3600 -> "${seconds / 60} min ${seconds % 60} s"
        else -> "${seconds / 3600} h ${seconds / 60 % 60} min"
    }
}

/**
 * For the "cleared" entry at [index] of a history that is newest first: how long the alarm was active. A change of severity
 * raises it again, so the oldest "raised" since the previous "cleared" counts. Null when the entry is not a clearing or its
 * beginning is no longer in the history.
 */
fun lastedMs(history: List<AlarmChange>, index: Int): Long? {
    val end = history.getOrNull(index)?.takeIf { it.kind == "cleared" } ?: return null
    val before = history.drop(index + 1).filter { it.node == end.node && it.code == end.code }.takeWhile { it.kind != "cleared" }
    val began = before.lastOrNull { it.kind == "raised" } ?: return null
    return end.atMs - began.atMs
}

fun audioOf(body: String): AudioChain? {
    val data = parse(body) ?: return null
    val nodes = data.optJSONArray("nodes") ?: return null
    return AudioChain(
        data.optBoolean("simulated"),
        nodes.objects().mapNotNull {
            val level = it.optDouble("level_dbfs")
            if (level.isNaN()) return@mapNotNull null
            val rtp = it.optJSONObject("rtp")
            val limiter = it.optJSONObject("peak_limiter")
            val rds = it.optJSONObject("rds")
            AudioNode(
                it.optString("node_id"), level, it.optDouble("clock_drift_ppm", 0.0),
                rtp?.optLong("received") ?: 0, rtp?.optLong("lost") ?: 0, rtp?.optLong("reordered") ?: 0,
                limiter?.optBoolean("enabled") == true, limiter?.optBoolean("active") == true,
                rds?.optString("pi").orEmpty().take(4), rds?.optString("ps").orEmpty().take(8),
                metersOf(it), it.optLong("updated_ms"), it.optBoolean("simulated"),
            )
        },
    )
}

/** A chain without an identifier or with a leg that is neither main nor backup is not shown: nothing could be ordered of it safely. */
private fun chainOf(data: JSONObject): Chain? {
    val id = data.optString("chain_id")
    val active = legOf(data.optString("active"))
    if (!ID.matches(id) || active == null) return null
    val legs = data.optJSONArray("legs")?.objects()?.mapNotNull {
        val leg = legOf(it.optString("leg")) ?: return@mapNotNull null
        LegState(leg, it.optString("health"), it.optBoolean("usable"), it.optJSONArray("reasons")?.words().orEmpty())
    }.orEmpty()
    return Chain(id, active, data.optString("mode") == "manual", data.optJSONArray("locks")?.words().orEmpty(), legs)
}

fun redundancyOf(body: String): Redundancy? {
    val data = parse(body) ?: return null
    val chains = data.optJSONArray("chains") ?: return null
    return Redundancy(data.optBoolean("simulated"), chains.objects().mapNotNull(::chainOf))
}

/** The newest [keep] events, newest first. */
fun eventsOf(body: String, keep: Int = 5): List<SwitchEvent> {
    val events = parse(body)?.optJSONArray("events") ?: return emptyList()
    return events.objects().map {
        SwitchEvent(it.optLong("sequence"), it.optString("kind"), it.optString("reason").take(64), legOf(it.optString("leg")), it.optString("by").take(64))
    }.sortedByDescending { it.sequence }.take(keep)
}

/** The orders a node takes. [startsRf] switches RF on and is only sent with the confirmation the server asks for. */
enum class OrderKind(val wire: String, val startsRf: Boolean = false) {
    IDENTIFY("identify"),
    RESTART("restart"),
    START("transmitter.start", startsRf = true),
    STOP("transmitter.stop"),
}

/** The orders the account of [role] is offered: the server refuses [OrderKind.RESTART] to an operator. */
fun ordersFor(role: String): List<OrderKind> = OrderKind.entries.filter { it != OrderKind.RESTART || role != "operator" }

/** An order about the chains: it changes which leg is selected and nothing else. */
sealed interface ChainOrder {
    data class Select(val leg: Leg) : ChainOrder

    data object Release : ChainOrder

    data object Unlock : ChainOrder
}

data class Sent(val node: String, val name: String, val status: String, val reason: String)

fun commandsOf(body: String, keep: Int = 10): List<Sent>? {
    val commands = parse(body)?.optJSONArray("commands") ?: return null
    return commands.objects().take(keep).map { Sent(it.optString("node_id"), it.optString("name"), it.optString("status"), it.optString("reason").take(128)) }
}
