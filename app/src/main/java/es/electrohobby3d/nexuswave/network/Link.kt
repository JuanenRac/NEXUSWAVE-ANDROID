// NEXUSWAVE-ANDROID - the link with the server and what it reads. Orders are sent only by ServerApi.kt, after a confirmation.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.network

import es.electrohobby3d.nexuswave.*
import es.electrohobby3d.nexuswave.model.*
import org.json.JSONException
import org.json.JSONObject
import java.net.URI

/** The HTTPS port of an installed server. */
const val DEFAULT_PORT = 18543

/** An address as typed (`host`, `host:port` or `https://host:port`) as `https://host:port`; null when it is not one. Only HTTPS. */
fun baseOf(text: String): String? {
    val typed = text.trim()
    if (typed.isEmpty() || typed.any { it.isWhitespace() }) return null
    val full = if ("://" in typed) typed else "https://$typed"
    if (!full.startsWith("https://", ignoreCase = true) || !ServerAddress.isAccepted(full)) return null
    val uri = runCatching { URI(full) }.getOrNull() ?: return null
    val host = uri.host ?: return null
    if (uri.rawQuery != null || uri.rawFragment != null || !(uri.rawPath.isNullOrEmpty() || uri.rawPath == "/")) return null
    if (uri.port == -1 && uri.rawAuthority.endsWith(":")) return null
    val port = if (uri.port == -1) DEFAULT_PORT else uri.port
    return if (port in 1..65535) "https://$host:$port" else null
}

/** The SHA-256 of a certificate as 64 lower-case hexadecimal digits; colons and spaces are accepted. */
fun parseFingerprint(text: String): String? {
    val digits = text.filterNot { it == ':' || it.isWhitespace() }.lowercase()
    return digits.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
}

/** A fingerprint that cannot be read leaves no target, so a mistake never weakens the check. */
fun targetOf(address: String, fingerprint: String): Target? {
    val pin = if (fingerprint.isBlank()) null else parseFingerprint(fingerprint) ?: return null
    return baseOf(address)?.let { Target(it, pin) }
}

private val TOKEN = Regex("[!-~]{1,512}")

fun isToken(text: String): Boolean = TOKEN.matches(text)

/** The read token of this run of the application, in memory only. */
object ReadToken {
    @Volatile
    var value: String = ""
}

data class Node(val id: String, val online: Boolean, val lastMessage: String)

enum class Connection { NOT_CONFIGURED, CONNECTING, CONNECTED, STALE, NOT_CONNECTED }

enum class Failure { UNREACHABLE, CERTIFICATE, NOT_NEXUSWAVE }

/** [nodes] is null when the server did not let them be read: [locked] then says it asks for a sign-in. */
data class Answer(
    val version: String?,
    val nodes: List<Node>?,
    val locked: Boolean,
    /** Null when the server did not answer them, as one older than these routes does. */
    val alarms: Alarms? = null,
    val audio: AudioChain? = null,
    val redundancy: Redundancy? = null,
    /** The two network paths of the nodes; null with a server that does not offer them. */
    val network: List<PathNode>? = null,
)

sealed interface Attempt {
    data class Ok(val answer: Answer) : Attempt

    data class Failed(val reason: Failure) : Attempt
}

private fun json(text: String): JSONObject? = try {
    JSONObject(text)
} catch (_: JSONException) {
    null
}

fun nodesOf(body: String): List<Node>? {
    val list = json(body)?.optJSONArray("nodes") ?: return null
    return (0 until list.length()).mapNotNull { list.optJSONObject(it) }
        .map { Node(it.optString("node_id"), it.optBoolean("online"), it.optString("last_message")) }
}

private fun failureOf(reason: Lost) = if (reason == Lost.CERTIFICATE) Failure.CERTIFICATE else Failure.UNREACHABLE

private const val ALARMS_LIMIT = 524_288
private const val CHAINS_WITH_EVENTS = 4
private val ALARM_LANGUAGES = setOf("en", "es", "de", "fr", "it", "ja", "zh", "pt")

/** The list of alarms in the language of the app; a server older than this answers it as it always did. */
fun alarmsRoute(language: String): String = if (language in ALARM_LANGUAGES) "/api/v1/alarms?lang=$language" else "/api/v1/alarms"

private fun get(http: Http, target: Target, route: String, secret: String?, limit: Int = 65_536): String? =
    (http.send(target, "GET", route, secret, limit = limit, readMs = 4_000) as? Reply.Got)?.takeIf { it.status == 200 }?.body

private fun redundancyWithEvents(http: Http, target: Target, secret: String?): Redundancy? {
    val state = get(http, target, "/api/v1/redundancy", secret)?.let(::redundancyOf) ?: return null
    return state.copy(chains = state.chains.mapIndexed { index, chain ->
        if (index >= CHAINS_WITH_EVENTS) return@mapIndexed chain
        chain.copy(events = get(http, target, "/api/v1/redundancy/${chain.id}/events", secret, 262_144)?.let { eventsOf(it) }.orEmpty())
    })
}

/** The health route gets no secret; the others get the session or the read token, when there is one. */
fun probe(http: Http, target: Target, bearer: String?, language: String = ""): Attempt {
    val health = http.send(target, "GET", "/healthz", limit = 4_096, readMs = 4_000)
    if (health is Reply.None) return Attempt.Failed(failureOf(health.reason))
    val alive = health as Reply.Got
    if (alive.status != 200 || json(alive.body)?.optString("status") != "ok") return Attempt.Failed(Failure.NOT_NEXUSWAVE)
    val secret = bearer?.takeIf(::isToken)
    val info = http.send(target, "GET", "/api/v1/info", secret, limit = 4_096, readMs = 4_000)
    if (info is Reply.None) return Attempt.Failed(failureOf(info.reason))
    val said = info as Reply.Got
    if (said.status == 401 || said.status == 429) return Attempt.Ok(Answer(null, null, true))
    val name = json(said.body)
    if (said.status != 200 || name?.optString("name")?.contains("nexuswave", ignoreCase = true) != true) return Attempt.Failed(Failure.NOT_NEXUSWAVE)
    val nodes = get(http, target, "/api/v1/nodes", secret)?.let(::nodesOf)
    // Without the nodes there is no permission to read; the other routes are not tried.
    if (nodes == null) return Attempt.Ok(Answer(name.optString("version").take(32), null, false))
    val alarms = get(http, target, alarmsRoute(language), secret, ALARMS_LIMIT)?.let(::alarmsOf)
    val audio = get(http, target, "/api/v1/chain?detail=meters", secret)?.let(::audioOf)
    val network = get(http, target, "/api/v1/network", secret)?.let(::networkOf)
    return Attempt.Ok(Answer(name.optString("version").take(32), nodes, false, alarms, audio, redundancyWithEvents(http, target, secret), network))
}

/** An answer older than this is no longer the current state. */
const val STALE_AFTER_MS = 10_000L

data class LinkView(val connection: Connection, val answer: Answer? = null, val ageMs: Long? = null, val failure: Failure? = null)

/** The state of the link from the attempts. Times are of a monotonic clock; a result of before the last [reset] is dropped. */
class LinkTracker {
    private var generation = 0
    private var answer: Answer? = null
    private var answeredAt = 0L
    private var failure: Failure? = null

    @Synchronized
    fun reset() {
        generation++
        answer = null
        failure = null
    }

    @Synchronized
    fun begin(): Int = generation

    @Synchronized
    fun finished(ticket: Int, attempt: Attempt, now: Long) {
        if (ticket != generation) return
        when (attempt) {
            is Attempt.Ok -> {
                answer = attempt.answer
                answeredAt = now
                failure = null
            }
            is Attempt.Failed -> failure = attempt.reason
        }
    }

    @Synchronized
    fun view(configured: Boolean, now: Long): LinkView {
        if (!configured) return LinkView(Connection.NOT_CONFIGURED)
        val age = answer?.let { (now - answeredAt).coerceAtLeast(0) }
        val connection = when {
            failure != null -> Connection.NOT_CONNECTED
            age == null -> Connection.CONNECTING
            age > STALE_AFTER_MS -> Connection.STALE
            else -> Connection.CONNECTED
        }
        return LinkView(connection, answer, age, failure)
    }
}
