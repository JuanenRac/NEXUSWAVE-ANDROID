// NEXUSWAVE-ANDROID - tests of the link and of the requests, against a TLS server on this computer.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.network.Target
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import org.json.JSONObject
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.security.KeyStore
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import kotlin.concurrent.thread

private data class Seen(val line: String, val headers: List<String>, val body: String) {
    fun header(name: String) = headers.firstOrNull { it.startsWith("$name:", ignoreCase = true) }?.substringAfter(':')?.trim()
}

class LinkTest {
    companion object {
        private const val PASSWORD = "only-for-this-test"
        private lateinit var folder: File
        private lateinit var server: SSLServerSocket
        private lateinit var pin: String

        private val seen = mutableListOf<Seen>()

        @Volatile
        private var answers: (Seen) -> Pair<Int, String> = { 404 to "{}" }

        private fun readLine(input: InputStream): String {
            val out = StringBuilder()
            while (true) {
                val next = input.read()
                if (next < 0 || next == '\n'.code) return out.toString().trimEnd('\r')
                out.append(next.toChar())
            }
        }

        @BeforeClass
        @JvmStatic
        fun start() {
            folder = Files.createTempDirectory("nexuswave-tls").toFile()
            val store = File(folder, "server.p12")
            val keytool = File(System.getProperty("java.home"), "bin/keytool").path
            val made = ProcessBuilder(
                keytool, "-genkeypair", "-keystore", store.path, "-storetype", "PKCS12", "-storepass", PASSWORD,
                "-alias", "server", "-keyalg", "RSA", "-keysize", "2048", "-validity", "2", "-dname", "CN=nexuswave-test",
            ).inheritIO().start().waitFor()
            check(made == 0) { "keytool failed" }
            val keys = KeyStore.getInstance("PKCS12")
            store.inputStream().use { keys.load(it, PASSWORD.toCharArray()) }
            pin = fingerprintOf(keys.getCertificate("server").encoded)
            val managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
            managers.init(keys, PASSWORD.toCharArray())
            val context = SSLContext.getInstance("TLS")
            context.init(managers.keyManagers, null, null)
            server = context.serverSocketFactory.createServerSocket(0) as SSLServerSocket
            thread(isDaemon = true) {
                while (!server.isClosed) {
                    try {
                        server.accept().use { socket ->
                            val input = socket.getInputStream().buffered()
                            val line = readLine(input)
                            val headers = generateSequence { readLine(input) }.takeWhile { it.isNotEmpty() }.toList()
                            val length = Seen("", headers, "").header("Content-Length")?.toInt() ?: 0
                            val body = ByteArray(length)
                            var got = 0
                            while (got < length) got += input.read(body, got, length - got).also { check(it >= 0) }
                            val request = Seen(line, headers, String(body))
                            synchronized(seen) { seen.add(request) }
                            val (status, answer) = answers(request)
                            val bytes = answer.toByteArray()
                            val head = "HTTP/1.1 $status X\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                            socket.getOutputStream().apply {
                                write(head.toByteArray())
                                write(bytes)
                                flush()
                            }
                        }
                    } catch (_: IOException) {
                        // A client that refused the certificate, or the end of the run.
                    }
                }
            }
        }

        @AfterClass
        @JvmStatic
        fun stop() {
            server.close()
            folder.deleteRecursively()
        }
    }

    private val http = Http { _, url -> url.openConnection() }
    private val api = NexuswaveApi(http)

    private fun target(fingerprint: String = pin) = Target("https://127.0.0.1:${server.localPort}", fingerprint)

    private fun serve(answer: (Seen) -> Pair<Int, String>) {
        synchronized(seen) { seen.clear() }
        answers = answer
    }

    @Test
    fun addresses() {
        assertEquals("https://radio.local:$DEFAULT_PORT", baseOf(" radio.local "))
        assertEquals("https://192.168.1.10:8443", baseOf("HTTPS://192.168.1.10:8443/"))
        listOf("", "http://192.168.1.10", "radio.local/path", "a b", "radio.local:", "user@radio.local").forEach { assertNull(it, baseOf(it)) }
        assertNull(targetOf("radio.local", "1234"))
        assertEquals("ab".repeat(32), targetOf("radio.local", List(32) { "AB" }.joinToString(":"))?.pin)
    }

    @Test
    fun theAlarmsAreAskedForInTheLanguageOfTheApp() {
        assertEquals("/api/v1/alarms?lang=es", alarmsRoute("es"))
        assertEquals("/api/v1/alarms?lang=ja", alarmsRoute("ja"))
        assertEquals("/api/v1/alarms", alarmsRoute("sv"))
        assertEquals("/api/v1/alarms", alarmsRoute(""))
    }

    @Test
    fun aServerThatAsksForASignInShowsNoData() {
        serve { if ("/healthz" in it.line) 200 to """{"status":"ok"}""" else 401 to """{"error":"unauthorized"}""" }
        assertEquals(Attempt.Ok(Answer(null, null, true)), probe(http, target(), null))
    }

    @Test
    fun theTokenReadsTheNodesAndTheHealthRouteNeverGetsIt() {
        serve {
            when {
                "/healthz" in it.line -> 200 to """{"status":"ok"}"""
                "/info" in it.line -> 200 to """{"name":"nexuswave-server","version":"0.0.2"}"""
                else -> 200 to """{"nodes":[{"node_id":"rds-1","online":true,"last_message":"status"}]}"""
            }
        }
        // A server that does not have the newer routes: they are left unknown, not invented.
        val answer = (probe(http, target(), "a-token") as Attempt.Ok).answer
        assertEquals(listOf(Node("rds-1", true, "status")), answer.nodes)
        assertEquals("0.0.2", answer.version)
        synchronized(seen) {
            assertNull(seen.first().header("Authorization"))
            assertEquals("Bearer a-token", seen.last().header("Authorization"))
        }
    }

    @Test
    fun theStateOfAlarmsAudioAndChainsIsRead() {
        serve {
            val route = it.line.split(" ")[1]
            200 to when (route) {
                "/healthz" -> """{"status":"ok"}"""
                "/api/v1/info" -> """{"name":"nexuswave-server","version":"0.0.2"}"""
                "/api/v1/nodes" -> """{"nodes":[]}"""
                "/api/v1/alarms" -> """{"active":[{"node_id":"tx-1","code":"level_silence","severity":"critical","acknowledged":false}],"history":[]}"""
                "/api/v1/chain?detail=meters" -> """{"simulated":true,"nodes":[]}"""
                "/api/v1/redundancy" -> """{"simulated":true,"chains":[{"chain_id":"program-sim","active":"backup","mode":"automatic","locks":[],"legs":[]}]}"""
                "/api/v1/redundancy/program-sim/events" -> """{"events":[{"sequence":1,"kind":"switch","reason":"link","leg":"backup"}]}"""
                else -> "{}"
            }
        }
        val answer = (probe(http, target(), "a-token") as Attempt.Ok).answer
        assertEquals("level_silence", answer.alarms?.active?.single()?.code)
        assertEquals(true, answer.audio?.simulated)
        assertEquals(Leg.BACKUP, answer.redundancy?.chains?.single()?.active)
        assertEquals("switch", answer.redundancy?.chains?.single()?.events?.single()?.kind)
    }

    @Test
    fun ordersCarryTheConfirmationOnlyWhenTheySwitchRfOn() {
        val session = Session(target(), "t", "maria", "operator", false)
        serve { 202 to "{}" }
        api.order(session, "tx-1", OrderKind.STOP)
        api.order(session, "tx-1", OrderKind.START)
        api.orderChain(session, "program", ChainOrder.Select(Leg.BACKUP))
        api.orderChain(session, "program", ChainOrder.Release)
        api.acknowledge(session, Alarm("tx-1", "level_silence", Severity.CRITICAL, "", false, ""))
        synchronized(seen) {
            assertEquals(
                listOf(
                    "/api/v1/nodes/tx-1/commands", "/api/v1/nodes/tx-1/commands", "/api/v1/redundancy/program/override",
                    "/api/v1/redundancy/program/release", "/api/v1/alarms/acknowledge",
                ),
                seen.map { it.line.split(" ")[1] },
            )
            assertFalse(JSONObject(seen[0].body).has("confirm"))
            assertTrue(JSONObject(seen[1].body).getBoolean("confirm"))
            assertEquals("backup", JSONObject(seen[2].body).getString("leg"))
            assertTrue(seen.all { it.header("Authorization") == "Bearer t" })
        }
        serve { 503 to """{"error":"no_broker"}""" }
        assertEquals(Answered.Refused("no_broker"), api.order(session, "tx-1", OrderKind.IDENTIFY))
    }

    @Test
    fun anotherCertificateIsRefusedBeforeAnythingIsSent() {
        serve { 200 to """{"status":"ok"}""" }
        assertEquals(Attempt.Failed(Failure.CERTIFICATE), probe(http, target("00".repeat(32)), "a-token"))
        assertEquals(Login.None(Lost.CERTIFICATE), api.login(target("00".repeat(32)), "maria", "a long password", ""))
        synchronized(seen) { assertTrue(seen.isEmpty()) }
    }

    @Test
    fun theAnswersOfASignIn() {
        serve { 401 to """{"error":"code_required"}""" }
        assertEquals(Login.CodeRequired, api.login(target(), "maria", "a long password", ""))
        synchronized(seen) { assertFalse("code" in JSONObject(seen.single().body).keys().asSequence().toList()) }
        serve { 401 to """{"error":"unauthorized"}""" }
        assertEquals(Login.Refused, api.login(target(), "maria", "a long password", "000000"))
        serve { 503 to """{"error":"no_storage"}""" }
        assertEquals(Login.NoAccounts, api.login(target(), "maria", "a long password", ""))
        serve { 200 to """{"token":"t","name":"maria","role":"technician","totp":true}""" }
        val session = (api.login(target(), "maria", "a long password", "123456") as Login.Ok).session
        assertEquals(Session(target(), "t", "maria", "technician", true), session)
        assertEquals(setOf(Right.SEE_UPDATES, Right.CHECK_UPDATES, Right.ACKNOWLEDGE, Right.ORDER, Right.SILENCE_LOG, Right.RDS_LIVE), api.rights(session.role))
        assertEquals(setOf(Right.ACKNOWLEDGE, Right.ORDER), api.rights("operator"))
        assertTrue(api.rights("observer").isEmpty())
        serve { 200 to """{"token":"t","name":"maria","role":"admin","totp":true,"recovery_codes_left":9}""" }
        val recovered = (api.login(target(), "maria", "a long password", "AAAA-BBBB-CCCC-DDDD") as Login.Ok).session
        assertEquals(9, recovered.recoveryLeft)
        synchronized(seen) { assertEquals("AAAA-BBBB-CCCC-DDDD", JSONObject(seen.single().body).getString("code")) }
    }

    @Test
    fun updatesAreReadAsTheServerSaysAndConfirmedByName() {
        val session = Session(target(), "t", "maria", "admin", false)
        serve { 200 to """{"enabled":false}""" }
        assertEquals(Answered.Ok(UpdateStatus(false)), api.updates(session))
        serve {
            200 to """{"enabled":true,"keyConfigured":true,"sources":{"github":true,"package":false},
                "components":{"server":{"installed":"0.0.2","previous":"0.0.1"}},"plan":{"id":"p1","component":"server","version":"0.0.3","current":"0.0.2"},"job":null}"""
        }
        val status = (api.updates(session) as Answered.Ok).value
        assertTrue(status.github && !status.upload && !status.busy)
        assertEquals(listOf(Program("server", "0.0.2", true)), status.programs)
        serve { 202 to """{"job":{}}""" }
        api.install(session, status.plan!!)
        synchronized(seen) {
            assertEquals("server", JSONObject(seen.single().body).getString("confirm"))
            assertEquals("Bearer t", seen.single().header("Authorization"))
        }
        serve { 401 to """{"error":"unauthorized"}""" }
        assertEquals(Answered.Expired, api.updates(session))
        serve { 403 to """{"error":"forbidden"}""" }
        assertEquals(Answered.Forbidden, api.updates(session))
        serve { 403 to """{"error":"source_off"}""" }
        assertEquals(Answered.Refused("source_off"), api.check(session, "server"))
    }

    @Test
    fun aPackageTravelsWithItsSignature() {
        serve { 200 to """{"plan":{}}""" }
        val bytes = "package".toByteArray()
        api.upload(Session(target(), "t", "maria", "admin", false), Upload("server", "nexuswave-server-0.0.3.tgz", "{}", bytes.size.toLong()) { bytes.inputStream() })
        synchronized(seen) {
            assertTrue("component=server" in seen.single().line)
            assertEquals("e30=", seen.single().header("x-nexuswave-signature"))
            assertEquals("package", seen.single().body)
        }
    }

    @Test
    fun oldDataIsNotTheStateOfNow() {
        val tracker = LinkTracker()
        tracker.finished(tracker.begin(), Attempt.Ok(Answer("0.0.2", emptyList(), false)), 0)
        assertEquals(Connection.CONNECTED, tracker.view(true, STALE_AFTER_MS).connection)
        assertEquals(Connection.STALE, tracker.view(true, STALE_AFTER_MS + 1).connection)
        val before = tracker.begin()
        tracker.reset()
        tracker.finished(before, Attempt.Failed(Failure.UNREACHABLE), 0)
        assertEquals(Connection.CONNECTING, tracker.view(true, 0).connection)
        assertEquals(Connection.NOT_CONFIGURED, tracker.view(false, 0).connection)
    }
}
