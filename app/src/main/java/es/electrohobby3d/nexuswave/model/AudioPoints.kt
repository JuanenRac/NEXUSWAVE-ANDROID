// NEXUSWAVE-ANDROID - the measuring points of the audio path and the listening at one of them: what the server says of
// them and the sound it gives.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import org.json.JSONException
import org.json.JSONObject

enum class ListenPoint(val route: String) { STREAM("stream"), PROCESSOR("processor"), CODER("coder") }

/** The readings of one point: left and right, or the figures of the composite after the stereo coder. */
data class PointReading(val left: ChannelLevel?, val right: ChannelLevel?, val deviationKhz: Double?, val pilotPercent: Double?, val rdsPercent: Double?)

data class AudioPoints(
    val simulated: Boolean,
    val listenEnabled: Boolean,
    val listenAvailable: Boolean,
    /** By the name of the point: `processor_input`, `processor_output`, `coder_input`, `coder_output`. */
    val points: Map<String, PointReading>,
)

private fun JSONObject.figure(name: String): Double? = optDouble(name, Double.NaN).takeIf { !it.isNaN() }

/** Null when the body is not the answer of `GET /api/v1/audio/points`. */
fun audioPointsOf(body: String): AudioPoints? {
    val root = try {
        JSONObject(body)
    } catch (_: JSONException) {
        return null
    }
    val listen = root.optJSONObject("listen") ?: return null
    val list = root.optJSONArray("points") ?: return null
    val points = (0 until list.length()).mapNotNull { list.optJSONObject(it) }.associate { point ->
        val channels = point.optJSONArray("channels")
        fun level(name: String): ChannelLevel? = (0 until (channels?.length() ?: 0)).mapNotNull { channels?.optJSONObject(it) }
            .firstOrNull { it.optString("name") == name }?.let { ChannelLevel(it.figure("peak_dbfs"), it.figure("rms_dbfs")) }
        val mpx = point.optJSONObject("mpx")
        point.optString("id") to PointReading(level("left"), level("right"), mpx?.figure("deviation_khz"), mpx?.figure("pilot_percent"), mpx?.figure("rds_percent"))
    }
    return AudioPoints(root.optBoolean("simulated"), listen.optBoolean("enabled"), listen.optBoolean("available"), points)
}

/** An account that only looks does not listen. */
fun mayListen(role: String): Boolean = role == "admin" || role == "technician" || role == "operator"

/** Who may switch listening on the server. */
fun maySwitchListening(role: String): Boolean = role == "admin" || role == "technician"

const val PIECE_MS = 2_000L

/** The largest piece that is taken. */
const val PIECE_LIMIT = 262_144

fun listenRoute(point: ListenPoint, from: Long?): String = "/api/v1/audio/listen/${point.route}" + (from?.let { "?from=$it" } ?: "")

/** Where the samples are in the file of a piece. */
data class Sound(val rate: Int, val channels: Int, val offset: Int, val length: Int)

/** Only what the server sends, a WAV file of 16-bit samples with its format right before them; anything else is not played. */
fun soundOf(file: ByteArray): Sound? {
    fun tag(at: Int, words: String) = words.indices.all { file[at + it] == words[it].code.toByte() }
    fun two(at: Int) = (file[at].toInt() and 0xff) or ((file[at + 1].toInt() and 0xff) shl 8)
    fun four(at: Int) = two(at) or (two(at + 2) shl 16)
    if (file.size < 44 || !tag(0, "RIFF") || !tag(8, "WAVEfmt ") || !tag(36, "data")) return null
    val channels = two(22)
    val rate = four(24)
    val length = four(40)
    if (four(16) != 16 || two(20) != 1 || two(34) != 16 || channels !in 1..2 || rate !in 8_000..48_000) return null
    if (length <= 0 || length > file.size - 44 || length % (channels * 2) != 0) return null
    return Sound(rate, channels, 44, length)
}
