// NEXUSWAVE-ANDROID - reads the history, the emission log and the warnings that are on. It only reads.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import es.electrohobby3d.nexuswave.network.Target
import java.net.URLEncoder
import java.util.concurrent.Executor

private const val POINTS = 200
private const val EMISSION_LIMIT = 100
private const val ANSWER_LIMIT = 1024 * 1024

/** Where to read from and with which secret: the session of the account or the token typed for reading. */
data class Reader(val target: Target, val bearer: String?)

class RecordsController(private val http: Http, private val work: Executor, private val now: () -> Long = System::currentTimeMillis) {
    var index by mutableStateOf<HistoryIndex?>(null)
        private set
    var series by mutableStateOf<List<Series>?>(null)
        private set
    var emission by mutableStateOf<Emission?>(null)
        private set

    /** Null when the server has no warnings or none has been read. */
    var alerts by mutableStateOf<Alerts?>(null)
        private set

    /** The last reading of the warnings failed, so [alerts] is what was known before. */
    var alertsOld by mutableStateOf(false)
        private set
    var silenceLog by mutableStateOf<Boolean?>(null)
        private set

    /** The nodes that reported a transmitter, by node; a reading that fails takes its node out. */
    var transmitters by mutableStateOf<Map<String, Transmitter>>(emptyMap())
        private set
    var busy by mutableStateOf(false)
        private set

    /** Why the last reading failed; null when it did not. */
    var notice by mutableStateOf<Notice?>(null)
        private set

    private var reader: Reader? = null

    @Volatile
    private var epoch = 0

    /** Another server or account: what was read belongs to the old one. */
    @Synchronized
    fun use(next: Reader?) {
        if (next == reader) return
        reader = next
        epoch++
        busy = false
        index = null
        series = null
        emission = null
        alerts = null
        alertsOld = false
        silenceLog = null
        transmitters = emptyMap()
        notice = null
    }

    private fun <T> ask(route: String, read: (String) -> T?, into: (T) -> Unit) {
        val at: Reader
        val mine: Int
        synchronized(this) {
            at = reader ?: return
            mine = epoch
            busy = true
            notice = null
        }
        work.execute {
            val reply = runCatching { http.send(at.target, "GET", route, at.bearer, limit = ANSWER_LIMIT) }.getOrNull()
            synchronized(this) {
                if (mine != epoch) return@execute
                busy = false
                val got = reply as? Reply.Got
                val value = got?.takeIf { it.status == 200 }?.let { read(it.body) }
                if (value != null) {
                    into(value)
                } else {
                    notice = when {
                        got == null -> Notice.UNREACHABLE
                        got.status == 401 || got.status == 403 -> Notice.FORBIDDEN
                        got.status == 404 -> Notice.REFUSED
                        else -> Notice.UNEXPECTED
                    }
                }
            }
        }
    }

    /** Read without a word on the screen: it runs behind the other pages. */
    private fun <T> peek(route: String, read: (String) -> T?, into: (T?) -> Unit) {
        val at: Reader
        val mine: Int
        synchronized(this) {
            at = reader ?: return
            mine = epoch
        }
        work.execute {
            val reply = runCatching { http.send(at.target, "GET", route, at.bearer, limit = ANSWER_LIMIT) }.getOrNull()
            synchronized(this) {
                if (mine != epoch) return@execute
                into((reply as? Reply.Got)?.takeIf { it.status == 200 }?.let { read(it.body) })
            }
        }
    }

    fun refreshAlerts() = peek("/api/v1/rds-alerts", ::alertsOf) {
        alertsOld = it == null && alerts != null
        if (it != null) alerts = it
    }

    fun refreshTransmitters(nodes: List<String>) {
        val wanted = nodes.take(TRANSMITTERS_MAX)
        synchronized(this) { transmitters = transmitters.filterKeys { it in wanted } }
        wanted.forEach { node ->
            peek("/api/v1/nodes/${URLEncoder.encode(node, "UTF-8")}/power-schedule", { transmitterOf(node, it) }) {
                transmitters = if (it == null) transmitters - node else transmitters + (node to it)
            }
        }
    }

    fun refreshIndex() = ask("/api/v1/history", ::historyIndexOf) { index = it }

    fun showHistory(node: String, hours: Int) {
        series = null
        val end = now()
        val from = maxOf(0L, end - hours * 3_600_000L)
        ask("/api/v1/history/${URLEncoder.encode(node, "UTF-8")}?from_ms=$from&to_ms=$end&max_points=$POINTS", ::historyOf) { series = it }
    }

    fun refreshEmission() {
        ask("/api/v1/emission?limit=$EMISSION_LIMIT", ::emissionOf) { emission = it }
        peek("/api/v1/emission/settings", ::silenceLogOf) { silenceLog = it }
        refreshAlerts()
    }
}
