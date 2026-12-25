// NEXUSWAVE-ANDROID - looking for servers on the local network.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.network

import es.electrohobby3d.nexuswave.model.*
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.security.SecureRandom

private const val ANSWER_MAX = 1_024
private const val FOUND_MAX = 16

/** Where the question goes: everybody on each network of the phone. */
fun broadcastAddresses(): List<InetAddress> {
    val own = runCatching {
        NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }
            .flatMap { it.interfaceAddresses }.mapNotNull { it.broadcast }
    }.getOrDefault(emptyList())
    return (own + InetAddress.getByName("255.255.255.255")).distinct()
}

/** Asks once and collects the answers for [waitMs]. Blocking: call it off the main thread. */
fun searchServers(targets: List<InetAddress> = broadcastAddresses(), port: Int = DISCOVERY_PORT, waitMs: Int = 2_000): List<Found> {
    val nonce = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    val question = discoveryQuestion(nonce).toByteArray()
    val found = LinkedHashMap<String, Found>()
    try {
        DatagramSocket().use { socket ->
            socket.broadcast = true
            targets.forEach { runCatching { socket.send(DatagramPacket(question, question.size, it, port)) } }
            val end = System.nanoTime() + waitMs * 1_000_000L
            val buffer = ByteArray(ANSWER_MAX)
            while (found.size < FOUND_MAX) {
                val left = ((end - System.nanoTime()) / 1_000_000L).toInt()
                if (left <= 0) break
                socket.soTimeout = left
                val packet = DatagramPacket(buffer, buffer.size)
                socket.receive(packet)
                val from = packet.address.hostAddress ?: continue
                foundOf(String(packet.data, 0, packet.length, Charsets.UTF_8), nonce, from)?.let { found[it.address] = it }
            }
        }
    } catch (_: SocketTimeoutException) {
        // The time is up.
    } catch (_: IOException) {
        // No network: nothing is found.
    } catch (_: SecurityException) {
        // The local network is not allowed.
    }
    return found.values.toList()
}
