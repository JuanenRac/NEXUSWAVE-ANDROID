// NEXUSWAVE-ANDROID - tests of the RDS editor: the text form and the rules of the node, the parity with NEXUSWAVE-STUDIO, the
// profiles, the requests and who may make them.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import es.electrohobby3d.nexuswave.network.Target
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URL
import java.security.cert.Certificate
import java.util.concurrent.Executor
import javax.net.ssl.HttpsURLConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class Store : KeyValueStore {
    val values = mutableMapOf<String, String>()
    override fun get(key: String) = values[key]
    override fun put(key: String, value: String) {
        values[key] = value
    }
    override fun remove(key: String) {
        values.remove(key)
    }
}

private class Box : SecretBox {
    override fun seal(plain: String) = plain
    override fun open(sealed: String) = sealed
}

private class Answering(url: URL, private val status: Int, private val body: String, val sent: ByteArrayOutputStream) : HttpsURLConnection(url) {
    override fun connect() = Unit
    override fun disconnect() = Unit
    override fun usingProxy() = false
    override fun getCipherSuite() = ""
    override fun getLocalCertificates(): Array<Certificate>? = null
    override fun getServerCertificates(): Array<Certificate> = emptyArray()
    override fun getResponseCode() = status
    override fun getInputStream() = ByteArrayInputStream(body.toByteArray())
    override fun getErrorStream() = ByteArrayInputStream(body.toByteArray())
    override fun getOutputStream() = sent
    override fun setRequestMethod(method: String) {
        this.method = method
    }
}

/** A server that answers every request the same and keeps what was asked. */
private class RdsServer(var status: Int = 200, var body: String = "{}", val role: String = "admin") {
    val asked = mutableListOf<Answering>()
    val api = NexuswaveApi(Http { _, url ->
        val login = """{"token":"t","name":"demo","role":"$role","totp":false}"""
        Answering(url, if (url.path == "/api/v1/login") 200 else status, if (url.path == "/api/v1/login") login else body, ByteArrayOutputStream()).also { asked.add(it) }
    })

    fun requests(): List<String> = asked.filter { it.url.path != "/api/v1/login" }.map { "${it.requestMethod} ${it.url.path}" }

    fun lastBody(): String = asked.last().sent.toString("UTF-8")

    fun signedIn(): AccountController = AccountController(api, CredentialVault(Store(), Box()), Executor { it.run() }).also {
        it.signIn(Target("https://192.0.2.10:18543"), "demo", "demo", "", false)
    }
}

private fun vector() = File("src/test/resources/station.rds").readText().replace("\r\n", "\n")

private fun small(vararg fields: Pair<String, String>): RdsForm =
    RdsForm(RDS_DEFAULTS + mapOf("pi" to "C201", "ps" to "NEXUS", "pty" to "10", "tp" to "1") + fields)

private fun codes(form: RdsForm) = validateRds(form).map { it.code }

private const val LIVE = """{"programme":{"enabled":false,"off":[],"settings":"nexuswave-rds=1\n","radiotext":[],"ps":[],"language":"en",
    "frequency_mhz":null,"slots":[],"override":null,"sources":[],"interrupts":[],"text_case":"keep","replace":[],"delay_s":0},
    "sent_ms":null,"ps":null,"radiotext":null,"sources":[],"turn":null,"clock_ok":true,"slot":null,"next":null,"conflicts":[]}"""

class RdsTest {
    @Test
    fun theSharedFileIsReadIsValidAndIsWrittenBackAsItWas() {
        val read = parseRds(vector()) as RdsParsed.Ok
        assertEquals(emptyList<RdsProblem>(), validateRds(read.form))
        assertEquals(1, read.form.networks.size)
        assertEquals(vector(), serializeRds(read.form))
    }

    @Test
    fun anUnreadableOrUnknownLineRefusesTheWholeFile() {
        val lines = listOf("colour=red", "pi=c201", "pi=C20", "tp=2", "pty=-1", "af=98", "af=98.75", "clock_offset=1.5", "eon.ps=X", "noequals", "ps_mode=fast", "ews_alarm=alarm")
        for (line in lines) assertEquals(line, RdsParsed.Refused(2), parseRds("nexuswave-rds=1\n$line\n"))
        assertEquals(RdsParsed.Refused(3), parseRds("nexuswave-rds=1\npi=C201\npi=C201\n"))
        assertEquals(RdsParsed.Refused(1), parseRds("pi=C201\n"))
        assertEquals(RdsParsed.Refused(1), parseRds(""))
        assertEquals(RdsParsed.Refused(0), parseRds("nexuswave-rds=1\n" + "\n".repeat(8192)))
    }

    @Test
    fun theRulesOfTheNodeAreAppliedWithTheSameCodes() {
        assertEquals(emptyList<String>(), codes(small()))
        assertEquals(listOf("pi_invalid"), codes(small("pi" to "")))
        assertEquals(listOf("ps_invalid"), codes(small("ps" to "NINECHARS")))
        assertEquals(listOf("ps_invalid"), codes(small("ps" to "\u2603")))
        assertEquals(listOf("scroll_text_invalid"), codes(small("ps_mode" to "scroll")))
        assertEquals(listOf("scroll_step_invalid", "scroll_repeat_invalid"), codes(small("scroll_step" to "9", "scroll_repeat" to "1")))
        assertEquals(listOf("radiotext_invalid"), codes(small("radiotext" to "a".repeat(65))))
        assertEquals(listOf("pty_invalid"), codes(small("pty" to "32")))
        assertEquals(listOf("af_invalid"), codes(small("af" to "90.0,90.0")))
        assertEquals(listOf("ta_without_tp"), codes(small("tp" to "0", "ta" to "1")))
        assertEquals(listOf(RdsProblem("format", "af")), validateRds(small("af" to "abc")))
        assertEquals(listOf("input_port_invalid"), codes(small("uecp_port" to "5402")))
        assertEquals(listOf("tmc_invalid"), codes(small("tmc" to "1")))
        assertTrue(tmcMessageValid("100:101:+1:0:0"))
        assertFalse(tmcMessageValid("0:101:+1:0:0"))
        assertTrue(ewsMessageValid("01:ABCD:0000"))
    }

    @Test
    fun theCharacterTableIsTheOneOfRds() {
        assertEquals(128 - 1, RDS_UPPER.length)
        assertEquals(listOf(0x41, 0x86, 0x9a, 0xab), rdsCodes("A\u00f3\u00f1$"))
        assertNull(rdsCodes("^"))
    }

    @Test
    fun namesAreShownInTheSameWaysAsInTheStudio() {
        assertEquals(listOf("ABC     "), psFrames(small("ps" to "ABC")))
        assertEquals(listOf("ABCDEFGH", "BCDEFGHI", "CDEFGHIJ"), psFrames(small("ps_mode" to "scroll", "scroll_text" to "ABCDEFGHIJ")))
        assertEquals(listOf("THE BEST", "HITS"), packWords("THE BEST HITS"))
        val editor = RdsEditor()
        editor.present(Presentation.WORD, "HOLA MUNDO", 3, Alignment8.CENTER)
        assertEquals(listOf("  HOLA", " MUNDO"), editor.form.frames.map { it.text })
        assertEquals("frames", editor.form["ps_mode"])
        assertEquals(Presentation.WORD, editor.presentation)
        // Read back from a file, two words that do not fit in one name are taken as a page, as the Studio does.
        assertEquals(Presentation.PAGE, presentationOf(editor.form))
        editor.node = "tx-1"
        editor.leaveServer()
        assertEquals("", editor.node)
        assertEquals("the draft stays", 2, editor.form.frames.size)
    }

    // rds_studio_contract.txt is written from the sources of NEXUSWAVE-STUDIO: the keys, their profile and default.
    @Test
    fun theKeysDefaultsAndProfilesAreThoseOfTheStudio() {
        val here = buildList {
            RDS_DEFAULTS.forEach { (key, value) -> add("field $key ${profileOf(key).wire} $value".trimEnd()) }
            NETWORK_DEFAULTS.forEach { (key, value) -> add("network $key $value".trimEnd()) }
            SLOT_DEFAULTS.keys.filter { it != "days" }.forEach { add("slot $it") }
            add("free_types " + FREE_TYPES.joinToString(","))
            add("profiles " + RdsProfile.entries.joinToString(",") { it.wire })
        }
        assertEquals(File("src/test/resources/rds_studio_contract.txt").readLines().filter { it.isNotEmpty() }, here)
    }

    @Test
    fun rds2ShowsWhatCompleteShowsAndItsOwnPart() {
        assertEquals(listOf("basic", "intermediate", "advanced", "complete", "rds2"), RdsProfile.entries.map { it.wire })
        RdsProfile.entries.filter { it != RdsProfile.RDS2 }.forEach { assertFalse(it.wire, it.shows(RdsProfile.RDS2)) }
        assertTrue(RdsProfile.entries.all { RdsProfile.RDS2.shows(it) })
        val form = small("uecp" to "1", "long_ps" to "Nexus radio")
        assertEquals(0, hiddenInUse(form, RdsProfile.RDS2))
        assertEquals(1, hiddenInUse(form, RdsProfile.ADVANCED))
        assertTrue("what a profile hides is still written", serializeRds(form).contains("long_ps=Nexus radio"))
    }

    @Test
    fun theProfileAndThePresetsAreKeptForEachUser() {
        val store = Store()
        RdsChoices(store).setProfile("ana", RdsProfile.RDS2)
        assertEquals(RdsProfile.RDS2, RdsChoices(store).profile("ana"))
        assertEquals(RdsProfile.BASIC, RdsChoices(store).profile("bo"))
        val alone = RdsChoices(null)
        alone.setProfile("ana", RdsProfile.ADVANCED)
        assertEquals("without a store it lasts for the session", RdsProfile.ADVANCED, alone.profile("ana"))
        val choices = RdsChoices(store)
        choices.save("ana", RdsPreset("one", "a"))
        assertEquals(listOf(RdsPreset("one", "b")), choices.save("ana", RdsPreset("one", "b")))
        repeat(40) { choices.save("ana", RdsPreset("p$it", "x")) }
        assertEquals(MAX_PRESETS, choices.presets("ana").size)
        assertTrue(choices.presets("bo").isEmpty())
    }

    @Test
    fun theSettingsGoToTheRoutesOfTheStudio() {
        val server = RdsServer(body = """{"request_id":"r"}""")
        val account = server.signedIn()
        var done = 0
        account.sendRds("rds-1", serializeRds(small())) { done++ }
        assertEquals(listOf("POST /api/v1/nodes/rds-1/rds"), server.requests())
        assertFalse(server.lastBody().contains("confirm"))
        account.startRdsWarning("rds-1", serializeRds(small("ews" to "1")), test = true, operatorStart = false) { done++ }
        assertTrue(server.lastBody().contains("ews_alarm=test"))
        assertTrue(server.lastBody().contains("\"confirm\":true"))
        assertEquals(2, done)
        server.body = LIVE
        var read: RdsLiveState? = null
        account.readRdsLive("rds-1") { read = rdsLiveOf(it) }
        account.saveRdsLive("rds-1", read!!.programme) {}
        account.previewRdsLive(read!!.programme, 5L) {}
        account.testRdsSource("""{"id":"a"}""", "nexuswave-rds=1\n") {}
        assertEquals(
            listOf("GET /api/v1/nodes/rds-1/rds-live", "PUT /api/v1/nodes/rds-1/rds-live", "POST /api/v1/rds-live/preview", "POST /api/v1/rds-sources/test"),
            server.requests().takeLast(4),
        )
    }

    @Test
    fun aRefusalIsToldAndNothingIsSaidToBeSent() {
        val server = RdsServer(status = 409, body = """{"error":"warning_on"}""")
        val account = server.signedIn()
        var done = false
        account.sendRds("rds-1", "nexuswave-rds=1\n") { done = true }
        assertFalse(done)
        assertEquals("warning_on", account.detail)
        account.sendRds("../x", "nexuswave-rds=1\n") { done = true }
        assertEquals("a name that is not one of a node never reaches a path", 1, server.requests().size)
    }

    @Test
    fun whoMaySendStartAndEditIsTheSameAsInTheStudio() {
        val observer = RdsServer(role = "observer")
        val watching = observer.signedIn()
        watching.sendRds("rds-1", "x") {}
        watching.readRdsLive("rds-1") {}
        watching.startRdsWarning("rds-1", "x", test = true, operatorStart = true) {}
        assertTrue(observer.requests().isEmpty())

        val operator = RdsServer(role = "operator")
        val working = operator.signedIn()
        working.readRdsLive("rds-1") {}
        working.startRdsWarning("rds-1", "x", test = false, operatorStart = false) {}
        assertTrue(operator.requests().isEmpty())
        working.sendRds("rds-1", "x") {}
        working.startRdsWarning("rds-1", "x", test = false, operatorStart = true) {}
        assertEquals(2, operator.requests().size)

        assertTrue(RdsServer(role = "technician").signedIn().mayStartWarning(false))
    }

    @Test
    fun aLiveAnswerThatIsNotOneIsNotEdited() {
        assertNotNull(rdsLiveOf(LIVE))
        assertNull(rdsLiveOf("{}"))
        assertNull(rdsLiveOf("<html>"))
        assertFalse(rdsShownOf("""{"ok":false,"error":"unreadable","ps":null,"radiotext":null}""").ok)
        assertTrue(rdsShownOf("""{"ps":["A"],"radiotext":"b","slot":null,"settings":""}""").ok)
    }

    @Test
    fun everyTextNamedByTheScreensExists() {
        val screens = File("src/main/java").walk().filter { it.name.startsWith("Rds") && it.extension == "kt" && it.name != "RdsStrings.kt" }.joinToString { it.readText() }
        val named = Regex("\"([eialx]_[A-Za-z0-9_]+)\"").findAll(screens).map { it.groupValues[1] }.filter { !it.endsWith("_") }.toSet()
        val table = File("src/main/java/es/electrohobby3d/nexuswave/RdsStrings.kt").readText()
        assertEquals(emptyList<String>(), named.filter { "\"$it\" to " !in table })
    }

    @Test
    fun theDialGivesFrequenciesOfTheBand() {
        assertEquals(87.6, frequencyAt(0f), 0.0)
        assertEquals(107.9, frequencyAt(1f), 0.0)
        assertEquals("98.0", frequencyText(98.0))
    }
}
