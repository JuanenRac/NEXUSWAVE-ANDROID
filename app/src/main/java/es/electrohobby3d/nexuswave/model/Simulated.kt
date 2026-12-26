// NEXUSWAVE-ANDROID - whether anything the application holds is simulated; one mark in the corner says it for every page.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.network.Connection
import es.electrohobby3d.nexuswave.network.LinkView

/** The identifier of the mark in the corner, for the tests. */
const val SIMULATED_TAG = "simulated-mark"

/** What the link answered counts while the server is connected, the only time it is shown. */
fun anySimulated(view: LinkView, series: List<Series>?, emission: Emission?, alerts: Alerts?, transmitters: Collection<Transmitter> = emptyList()): Boolean {
    val answer = view.answer?.takeIf { view.connection == Connection.CONNECTED }
    return answer?.audio?.let { chain -> chain.simulated || chain.nodes.any { it.simulated } } == true ||
        answer?.redundancy?.simulated == true ||
        answer?.network?.any { it.simulated } == true ||
        answer?.alarms?.active?.any { readingOf(it.message).simulated } == true ||
        series?.any { it.simulated } == true ||
        emission?.let { log -> log.simulated || log.silences.any { it.simulated } || log.warnings.any { it.simulated } } == true ||
        alerts?.active?.any { it.simulated } == true ||
        answer != null && transmitters.any { it.simulated }
}
