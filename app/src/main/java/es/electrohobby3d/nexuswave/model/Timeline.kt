// NEXUSWAVE-ANDROID - the pictures of the emission log and of the alarms: what was on air over the last hours and how many of each severity.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import kotlin.math.abs

enum class Lane { ON_AIR, SILENCE, WARNING }

/** A bar of one lane; [from] and [to] are fractions of the window, [index] its place in the list of its lane. */
data class Span(val lane: Lane, val from: Float, val to: Float, val index: Int)

const val TIMELINE_MS = 24L * 3_600_000L

private fun span(lane: Lane, start: Long, end: Long?, now: Long, window: Long, index: Int): Span? {
    val first = now - window
    val from = ((start - first).toDouble() / window).toFloat().coerceIn(0f, 1f)
    val to = (((end ?: now) - first).toDouble() / window).toFloat().coerceIn(0f, 1f)
    // What ended before the window, or starts after now, is not drawn.
    return if ((end ?: now) <= first || start >= now || to < from) null else Span(lane, from, to, index)
}

fun timelineOf(log: Emission, now: Long, window: Long = TIMELINE_MS): List<Span> =
    log.entries.mapIndexedNotNull { i, it -> span(Lane.ON_AIR, it.startMs, it.endMs, now, window, i) } +
        log.silences.mapIndexedNotNull { i, it -> span(Lane.SILENCE, it.startMs, it.endMs, now, window, i) } +
        log.warnings.mapIndexedNotNull { i, it -> span(Lane.WARNING, it.startMs, it.endMs, now, window, i) }

/** The bar of a lane that was touched: the one under [at], or the nearest within [reach] of it, so that a short one can be hit. */
fun spanAt(spans: List<Span>, lane: Lane, at: Float, reach: Float = 0.03f): Span? {
    fun far(span: Span) = if (at in span.from..span.to) 0f else minOf(abs(span.from - at), abs(span.to - at))
    return spans.filter { it.lane == lane }.minByOrNull(::far)?.takeIf { far(it) <= reach }
}

/** The alarms of the chosen severity; with none chosen, or none left of it, all of them. */
fun shownAlarms(alarms: List<Alarm>, chosen: Severity?): List<Alarm> =
    alarms.filter { it.severity == chosen }.ifEmpty { alarms }
