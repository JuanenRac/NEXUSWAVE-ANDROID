// NEXUSWAVE-ANDROID - which server addresses are accepted.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.*
import es.electrohobby3d.nexuswave.network.*
import java.net.URI

/** HTTPS is accepted anywhere; plain HTTP only inside a private network. */
object ServerAddress {
    private val privateHost = Regex("^(localhost|127\\.\\d+\\.\\d+\\.\\d+|10\\.\\d+\\.\\d+\\.\\d+|192\\.168\\.\\d+\\.\\d+|172\\.(1[6-9]|2\\d|3[01])\\.\\d+\\.\\d+)$")

    fun isAccepted(address: String): Boolean {
        val uri = runCatching { URI(address.trim()) }.getOrNull() ?: return false
        val host = uri.host ?: return false
        if (uri.userInfo != null) return false
        return when (uri.scheme?.lowercase()) {
            "https" -> true
            "http" -> privateHost.matches(host)
            else -> false
        }
    }
}
