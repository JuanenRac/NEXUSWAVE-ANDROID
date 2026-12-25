// NEXUSWAVE-ANDROID - the history of readings, the emission log and the meters of the audio chain, as the server answers them.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private fun objects(body: JSONObject?, name: String): List<JSONObject> {
    val list: JSONArray = body?.optJSONArray(name) ?: return emptyList()
    return (0 until list.length()).mapNotNull { list.optJSONObject(it) }
}

private fun json(body: String): JSONObject? = try {
    JSONObject(body)
} catch (_: JSONException) {
    null
}

private fun JSONObject.figure(name: String): Double? = if (!has(name) || isNull(name)) null else optDouble(name).takeIf { !it.isNaN() }

/** A level of one channel in dB relative to full scale; null where the node gave none. */
data class ChannelLevel(val peak: Double?, val rms: Double?)

/** What a node says it measures now. Parts it does not have are null: nothing is made up. */
data class Meters(
    val left: ChannelLevel?,
    val right: ChannelLevel?,
    val silence: Boolean,
    val clipped: Boolean,
    val deviationKhz: Double?,
    val pilotPercent: Double?,
    val rdsPercent: Double?,
)

private fun channelOf(data: JSONObject?): ChannelLevel? = data?.let { ChannelLevel(it.figure("peak_dbfs"), it.figure("rms_dbfs")) }

fun metersOf(node: JSONObject): Meters? {
    val meters = node.optJSONObject("meters") ?: return null
    val input = meters.optJSONObject("input")
    val mpx = meters.optJSONObject("mpx")
    return Meters(
        channelOf(input?.optJSONObject("left")), channelOf(input?.optJSONObject("right")),
        input?.optBoolean("silence") == true,
        (input?.optLong("clipped_samples") ?: 0L) + (mpx?.optLong("clipped_samples") ?: 0L) > 0,
        mpx?.figure("deviation_khz"), mpx?.figure("pilot_percent"), mpx?.figure("rds_percent"),
    )
}

data class HistoryIndex(val retentionHours: Long, val nodes: List<String>)

private val ID = Regex("^[a-z0-9][a-z0-9-]{0,62}$")

fun historyIndexOf(body: String): HistoryIndex? {
    val data = json(body) ?: return null
    if (data.optJSONArray("series") == null) return null
    return HistoryIndex(
        data.optLong("retention_hours"),
        objects(data, "series").map { it.optString("node_id") }.filter(ID::matches).distinct().sorted(),
    )
}

data class Point(val atMs: Long, val min: Double, val mean: Double, val max: Double)

/** One reading of a node over time; simulated when the server or any of its points says so. */
data class Series(val kind: String, val metric: String, val simulated: Boolean, val points: List<Point>) {
    val low: Double? get() = points.minOfOrNull { it.min }
    val high: Double? get() = points.maxOfOrNull { it.max }
}

fun historyOf(body: String): List<Series>? {
    val data = json(body) ?: return null
    if (data.optJSONArray("series") == null) return null
    return objects(data, "series").mapNotNull { series ->
        val points = objects(series, "points")
        val read = points.mapNotNull {
            val min = it.figure("min") ?: return@mapNotNull null
            val mean = it.figure("mean") ?: return@mapNotNull null
            val max = it.figure("max") ?: return@mapNotNull null
            Point(it.optLong("t_ms"), min, mean, max)
        }
        val kind = series.optString("kind").take(32)
        val metric = series.optString("metric").take(64)
        if (read.isEmpty()) null else Series(kind, metric, series.optBoolean("simulated") || points.any { it.optBoolean("simulated") }, read)
    }
}

data class Entry(
    val startMs: Long,
    val endMs: Long?,
    val source: String,
    val profile: String,
    val reason: String,
    val by: String,
    val interrupted: Boolean,
    val simulated: Boolean,
)

/** A silence a node reported; [endMs] is null while it goes on. */
data class Silence(val node: String, val startMs: Long, val endMs: Long?, val interrupted: Boolean, val simulated: Boolean)

data class Emission(
    val available: Boolean,
    val simulated: Boolean,
    val entries: List<Entry>,
    val silences: List<Silence> = emptyList(),
    val warnings: List<Warning> = emptyList(),
)

fun emissionOf(body: String): Emission? {
    val data = json(body) ?: return null
    if (data.optJSONArray("entries") == null) return null
    val entries = objects(data, "entries").map {
        Entry(
            it.optLong("start_ms"), if (it.has("end_ms") && !it.isNull("end_ms")) it.optLong("end_ms") else null,
            it.optString("source_name").ifEmpty { it.optString("source") }.take(64),
            it.optString("profile_name").ifEmpty { it.optString("profile") }.take(64),
            it.optString("reason").take(32), it.optString("by").take(64), it.optBoolean("interrupted"), it.optBoolean("simulated"),
        )
    }.sortedByDescending { it.startMs }
    // A server from before the silences has none.
    val silences = if (data.optJSONArray("silences") == null) emptyList() else objects(data, "silences").map {
        Silence(
            it.optString("node_id").take(64), it.optLong("start_ms"), if (it.has("end_ms") && !it.isNull("end_ms")) it.optLong("end_ms") else null,
            it.optBoolean("interrupted"), it.optBoolean("simulated"),
        )
    }.sortedByDescending { it.startMs }
    val warnings = warningsIn(data, "warnings").sortedByDescending { it.startMs }
    return Emission(data.optBoolean("available"), data.optBoolean("simulated") || entries.any { it.simulated }, entries, silences, warnings)
}
