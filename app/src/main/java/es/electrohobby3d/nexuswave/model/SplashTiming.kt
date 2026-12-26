// NEXUSWAVE-ANDROID - the movements of the mark at the start, as figures of the time that has passed. No Android here.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import kotlin.math.PI
import kotlin.math.cos

/** How long the start stays before it leaves, and how long leaving takes. A touch ends it at once. */
const val SPLASH_MS = 2_600L
const val SPLASH_LEAVE_MS = 300L

/** How often a radio wave leaves the mark, and the delay between the three of them. */
const val ARC_PERIOD_MS = 2_800L
const val ARC_STEP_MS = 900L

/** Where in its cycle something is, from 0 to 1. */
fun cycle(timeMs: Long, periodMs: Long): Float = ((timeMs % periodMs + periodMs) % periodMs).toFloat() / periodMs

/** A breath: 0 at the start of the cycle, 1 halfway, 0 at the end. */
fun breath(timeMs: Long, periodMs: Long): Float = ((1 - cos(2 * PI * cycle(timeMs, periodMs))) / 2).toFloat()

/** How much of a radio wave is seen at a point of its cycle: it comes, stays and fades. */
fun arcAlpha(at: Float): Float = when {
    at <= 0f || at >= 1f -> 0f
    at < 0.18f -> at / 0.18f * 0.95f
    at < 0.85f -> 0.95f - (at - 0.18f) / 0.67f * 0.10f
    else -> (1f - at) / 0.15f * 0.85f
}

/** The whole picture fades as the start leaves. */
fun splashAlpha(timeMs: Long): Float = (1f - (timeMs - SPLASH_MS).toFloat() / SPLASH_LEAVE_MS).coerceIn(0f, 1f)
