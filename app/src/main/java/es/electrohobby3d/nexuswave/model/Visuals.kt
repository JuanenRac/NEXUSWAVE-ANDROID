// NEXUSWAVE-ANDROID - what the pictures of the screens say: the state of each stage, the gauges and the chart. No Android here.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import kotlin.math.abs

/** How something is, told by an icon, a word and a colour. [UNKNOWN] is what nothing was said about. */
enum class Tone { OK, WARN, ALARM, UNKNOWN }

enum class StageKind { AUDIO, RDS, MPX, TRANSMITTER }

data class Stage(val kind: StageKind, val tone: Tone)

/** The usual upper limit of the peak deviation of an FM broadcast, in kHz. */
const val DEVIATION_LIMIT_KHZ = 75.0

/**
 * The chain of a node: audio input, RDS, composite and transmitter. Only what the node reports is judged; without a
 * fresh report of its transmitter that stage is unknown.
 */
fun chainStages(node: AudioNode, transmitter: Transmitter? = null): List<Stage> {
    val meters = node.meters
    val audio = when {
        meters?.silence == true -> Tone.ALARM
        meters?.clipped == true -> Tone.WARN
        else -> Tone.OK
    }
    val rds = if (node.pi.isBlank() && node.ps.isBlank()) Tone.UNKNOWN else Tone.OK
    val deviation = meters?.deviationKhz
    val mpx = when {
        deviation == null && meters?.pilotPercent == null && meters?.rdsPercent == null -> Tone.UNKNOWN
        deviation != null && deviation > DEVIATION_LIMIT_KHZ -> Tone.WARN
        else -> Tone.OK
    }
    return listOf(Stage(StageKind.AUDIO, audio), Stage(StageKind.RDS, rds), Stage(StageKind.MPX, mpx), Stage(StageKind.TRANSMITTER, transmitterTone(transmitter)))
}

fun severityTone(severity: Severity): Tone = when (severity) {
    Severity.INFO -> Tone.UNKNOWN
    Severity.WARNING -> Tone.WARN
    Severity.CRITICAL -> Tone.ALARM
}

fun healthTone(health: String): Tone = when (health) {
    "ok" -> Tone.OK
    "degraded" -> Tone.WARN
    "failed" -> Tone.ALARM
    else -> Tone.UNKNOWN
}

/** A network path as the node reports it: up is any value but zero; not reported is unknown. */
fun pathTone(up: Double?): Tone = when {
    up == null -> Tone.UNKNOWN
    up != 0.0 -> Tone.OK
    else -> Tone.ALARM
}

/** The worst of several states; a state that is known weighs more than an unknown one. */
fun worstOf(tones: List<Tone>): Tone = when {
    Tone.ALARM in tones -> Tone.ALARM
    Tone.WARN in tones -> Tone.WARN
    Tone.OK in tones -> Tone.OK
    else -> Tone.UNKNOWN
}

/** How much of a gauge from 0 to [max] a value fills; nothing fills nothing. */
fun gaugeFraction(value: Double?, max: Double): Float =
    if (value == null || max <= 0 || value.isNaN()) 0f else (value / max).coerceIn(0.0, 1.0).toFloat()

/** The point whose time is nearest to [fraction] of the width of the chart; null when there is none. */
fun nearestPoint(points: List<Point>, fraction: Float): Int? {
    if (points.isEmpty()) return null
    val first = points.first().atMs
    val at = first + (points.last().atMs - first) * fraction.coerceIn(0f, 1f).toDouble()
    return points.indices.minByOrNull { abs(points[it].atMs - at) }
}

const val TRAIL_POINTS = 60

/** The last readings seen of a level, oldest first. A reading with the same [stamp] as the last is the same reading. */
data class Trail(val stamp: String = "", val values: List<Double> = emptyList()) {
    fun add(stamp: String, value: Double): Trail =
        if (stamp == this.stamp) this else Trail(stamp, (values + value).takeLast(TRAIL_POINTS))
}
