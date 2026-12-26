// NEXUSWAVE-ANDROID - what the node of a transmitter reports, as the server keeps it, and the figures of its pictures. No Android here.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import org.json.JSONException
import org.json.JSONObject

/** The two ends of the FM broadcast band, in MHz. */
const val FM_LOW_MHZ = 87.5
const val FM_HIGH_MHZ = 108.0

/** How many nodes are asked for the report of their transmitter. */
const val TRANSMITTERS_MAX = 6

/** A figure the node does not report is null. [stale] is the server saying the report is old. */
data class Transmitter(
    val node: String,
    val simulated: Boolean,
    val powerW: Double?,
    val setpointW: Double?,
    val maxW: Double?,
    val fault: Boolean,
    val interlockOpen: Boolean,
    val muted: Boolean,
    val frequencyMhz: Double?,
    val stale: Boolean,
)

private fun JSONObject.amount(name: String): Double? = if (isNull(name)) null else optDouble(name).takeIf { !it.isNaN() && !it.isInfinite() && it >= 0 }

/** Null when the answer holds no report of the node: it is then no transmitter, or one that never said anything. */
fun transmitterOf(node: String, body: String): Transmitter? {
    val report = try {
        JSONObject(body).optJSONObject("node")
    } catch (_: JSONException) {
        null
    } ?: return null
    return Transmitter(
        node, report.optBoolean("simulated"), report.amount("power_w"), report.amount("setpoint_w"), report.amount("max_w"),
        report.optBoolean("fault"), report.optBoolean("interlock_open"), report.optBoolean("muted"), report.amount("frequency_mhz"),
        report.optBoolean("stale"),
    )
}

/** How the transmitter is; an old report or none says nothing. */
fun transmitterTone(transmitter: Transmitter?): Tone = when {
    transmitter == null || transmitter.stale -> Tone.UNKNOWN
    transmitter.fault || transmitter.interlockOpen -> Tone.ALARM
    transmitter.muted -> Tone.WARN
    else -> Tone.OK
}

/** Where a frequency falls on the dial, from 0 to 1; null outside the band, where no needle is drawn. */
fun dialFraction(mhz: Double?): Float? =
    mhz?.takeIf { it in FM_LOW_MHZ..FM_HIGH_MHZ }?.let { ((it - FM_LOW_MHZ) / (FM_HIGH_MHZ - FM_LOW_MHZ)).toFloat() }
