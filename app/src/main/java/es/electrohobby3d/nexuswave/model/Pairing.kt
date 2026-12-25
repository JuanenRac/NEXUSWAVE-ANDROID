// NEXUSWAVE-ANDROID - what a pairing QR, a server that reads it back and a server found on the network say.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.network.baseOf
import org.json.JSONException
import org.json.JSONObject
import java.net.URI

/** The UDP port where servers answer the apps that look for them. */
const val DISCOVERY_PORT = 18545
private const val PAIRING_PREFIX = "nexuswave-pair:"
private const val PAIRING_TEXT_MAX = 420
private const val SERVICE = "nexuswave"
private val CODE = Regex("^[A-Za-z0-9_-]{16,64}$")
private val FINGERPRINT = Regex("^[0-9a-f]{64}$")

/** What the QR of the server holds; [fingerprint] is null when the server names none. */
data class PairingCode(val origin: String, val code: String, val fingerprint: String?) {
    /** The address with its port written, as the application keeps it: one without a port is 443, not the port of the application. */
    val address: String?
        get() {
            val uri = runCatching { URI(origin) }.getOrNull() ?: return null
            return baseOf(if (uri.port == -1) "$origin:443" else origin)
        }
}

private fun objectOf(text: String): JSONObject? = try {
    JSONObject(text)
} catch (_: JSONException) {
    null
}

/** `https://host[:port]` and nothing else, or null. */
private fun originOf(value: String): String? {
    if (value.length > 200 || value.any { it.code < 33 || it.code == 127 }) return null
    val uri = runCatching { URI(value) }.getOrNull() ?: return null
    if (uri.scheme != "https" || uri.host.isNullOrEmpty() || uri.userInfo != null || uri.rawQuery != null || uri.rawFragment != null) return null
    if (!uri.rawPath.isNullOrEmpty() || (uri.port != -1 && uri.port !in 1..65535)) return null
    return value
}

/** Reads a scanned text; null when it is not exactly what Studio writes. */
fun pairingCodeOf(text: String?): PairingCode? {
    if (text == null || !text.startsWith(PAIRING_PREFIX) || text.length > PAIRING_TEXT_MAX) return null
    val body = objectOf(text.substring(PAIRING_PREFIX.length)) ?: return null
    if (body.keys().asSequence().toSet() != setOf("cert", "code", "origin", "v") || body.opt("v") != 1) return null
    val origin = originOf(body.opt("origin") as? String ?: return null) ?: return null
    val code = body.opt("code") as? String ?: return null
    val cert = body.opt("cert") as? String ?: return null
    if (!CODE.matches(code) || (cert.isNotEmpty() && !FINGERPRINT.matches(cert))) return null
    return PairingCode(origin, code, cert.ifEmpty { null })
}

/** True when what the server answers for the code is what the code says. */
fun agrees(code: PairingCode, answer: String): Boolean {
    val body = objectOf(answer) ?: return false
    val cert = if (body.isNull("cert_fingerprint")) null else body.opt("cert_fingerprint") as? String
    return body.opt("origin") == code.origin && cert == code.fingerprint
}

/** A server that answered on the network. [fingerprint] is what it says about itself: the person compares it. */
data class Found(val name: String, val address: String, val version: String, val fingerprint: String?)

fun discoveryQuestion(nonce: String): String = JSONObject().put("service", SERVICE).put("v", 1).put("discover", nonce).toString()

/** An answer to the question with this [nonce] sent from [from]; only an address of a private network is taken. */
fun foundOf(answer: String, nonce: String, from: String): Found? {
    val body = objectOf(answer) ?: return null
    if (body.opt("service") != SERVICE || body.opt("v") != 1 || body.opt("reply") != nonce) return null
    val port = body.opt("port") as? Int ?: return null
    if (port !in 1..65535 || !ServerAddress.isAccepted("http://$from")) return null
    val cert = body.optString("cert")
    val name = body.optString("name").filter { it.code >= 32 }.take(63)
    return Found(name.ifEmpty { from }, "https://$from:$port", body.optString("version").take(20), cert.takeIf { FINGERPRINT.matches(it) })
}
