// NEXUSWAVE-ANDROID - the pictures of the screens, taken in an emulator. The server is a stand-in that answers inside the test:
// every reading is made up and says "simulated", so every page shows the mark, once. Nothing here talks to a network or to a real installation.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import es.electrohobby3d.nexuswave.model.SIMULATED_TAG
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import es.electrohobby3d.nexuswave.network.Target
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URL
import java.security.cert.Certificate
import java.util.concurrent.Executor
import javax.net.ssl.HttpsURLConnection
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val BASE = "https://demo.invalid:18543"

private class Canned(url: URL, private val body: String) : HttpsURLConnection(url) {
    override fun connect() = Unit
    override fun disconnect() = Unit
    override fun usingProxy() = false
    override fun getCipherSuite() = ""
    override fun getLocalCertificates(): Array<Certificate>? = null
    override fun getServerCertificates(): Array<Certificate> = emptyArray()
    override fun getResponseCode() = 200
    override fun getInputStream() = ByteArrayInputStream(body.toByteArray())
    override fun getOutputStream() = ByteArrayOutputStream()
}

private fun answer(path: String, now: Long): String = when {
    path == "/healthz" -> """{"status":"ok"}"""
    path == "/api/v1/info" -> """{"name":"nexuswave-server","version":"0.0.4"}"""
    path == "/api/v1/nodes" -> """{"nodes":[{"node_id":"demo-studio","online":true,"last_message":"simulated telemetry"},
        {"node_id":"demo-site","online":true,"last_message":"simulated telemetry"},{"node_id":"demo-spare","online":false,"last_message":"simulated, silent"}]}"""
    path == "/api/v1/alarms" -> """{"active":[{"node_id":"demo-site","code":"level_silence","severity":"critical","message":"level_dbfs -70 [simulated]","since_ms":${now - 90_000}},
        {"node_id":"demo-studio","code":"report_attention","severity":"warning","message":"report [simulated]","since_ms":${now - 3_600_000},"acknowledged":true,"acknowledged_by":"demo"}],
        "history":[{"node_id":"demo-spare","code":"level_silence","severity":"critical","kind":"cleared","at_ms":${now - 100_000}},
        {"node_id":"demo-spare","code":"level_silence","severity":"critical","kind":"raised","at_ms":${now - 400_000}}]}"""
    path == "/api/v1/chain" -> """{"simulated":true,"nodes":[{"node_id":"demo-studio","simulated":true,"level_dbfs":-14.2,"clock_drift_ppm":1.4,"updated_ms":$now,
        "rtp":{"received":120000,"lost":3,"reordered":1},"peak_limiter":{"enabled":true,"active":false},"rds":{"pi":"E201","ps":"DEMO FM"},
        "meters":{"input":{"left":{"peak_dbfs":-7,"rms_dbfs":-15},"right":{"peak_dbfs":-4,"rms_dbfs":-12}},"mpx":{"deviation_khz":68.5,"pilot_percent":9.0,"rds_percent":4.5}}}]}"""
    path == "/api/v1/network" -> """{"nodes":[{"node_id":"demo-studio","simulated":true,"path_down":true,"metrics":{"path_a_up":1,"path_b_up":0,"sync_error_us":12,"path_a_missed":2,"path_b_missed":840}}]}"""
    path == "/api/v1/redundancy" -> """{"simulated":true,"chains":[{"chain_id":"demo-programme","active":"main","mode":"automatic",
        "legs":[{"leg":"main","health":"ok","usable":true},{"leg":"backup","health":"degraded","usable":true,"reasons":["level"]}]}]}"""
    path == "/api/v1/nodes/demo-studio/power-schedule" -> """{"node":{"reported_ms":$now,"simulated":true,"power_w":48.2,"setpoint_w":50,"max_w":100,"fault":false,"interlock_open":false,"muted":false,"frequency_mhz":101.5,"stale":false}}"""
    path == "/api/v1/nodes/demo-site/power-schedule" -> """{"node":{"reported_ms":$now,"simulated":true,"power_w":0,"setpoint_w":30,"max_w":100,"fault":false,"interlock_open":true,"muted":true,"frequency_mhz":93.8,"stale":false}}"""
    path.startsWith("/api/v1/redundancy/") -> """{"events":[]}"""
    path == "/api/v1/history" -> """{"retention_hours":72,"series":[{"node_id":"demo-studio"}]}"""
    path.startsWith("/api/v1/history/") -> """{"series":[{"kind":"audio","metric":"level_dbfs","simulated":true,"points":[""" +
        (0..60).joinToString(",") {
            val mean = -14 + 5 * kotlin.math.sin(it / 6.0)
            """{"t_ms":${now - (60 - it) * 1_440_000L},"min":${mean - 3},"mean":$mean,"max":${mean + 3}}"""
        } + "]}]}"
    path == "/api/v1/emission/settings" -> """{"silence_log":true}"""
    path == "/api/v1/emission" -> """{"available":true,"simulated":true,"entries":[{"start_ms":${now - 1_800_000},"source_name":"Demo programme","profile_name":"Day","by":"demo"},
        {"start_ms":${now - 9_000_000},"end_ms":${now - 1_800_000},"source_name":"Demo playlist","by":"demo"}],
        "silences":[{"node_id":"demo-site","start_ms":${now - 90_000},"simulated":true}],"warnings":[]}"""
    path == "/api/v1/rds-alerts" -> """{"tmc":false,"ews":false,"active":[],"operator_start":false}"""
    else -> "{}"
}

private const val LIVE_PROGRAMME = """{"programme":{"enabled":true,"settings":"","language":"en","text_case":"keep","delay_s":0,"off":[],
    "ps":[{"enabled":true,"text":"DEMO FM","seconds":5,"align":"center"},{"enabled":true,"text":"{hhmm}","seconds":5,"align":"center"}],
    "radiotext":[{"enabled":true,"text":"Simulated programme","by":"time","amount":30,"every":1}],"slots":[],"sources":[],"interrupts":[],"replace":[]},
    "sources":[],"conflicts":[],"ps":["DEMO FM"],"radiotext":"Simulated programme","clock_ok":true}"""

/** A made-up station for the pictures of the RDS editor. */
private fun demoStation(): RdsForm = RdsForm()
    .with("pi", "E201").with("ps", "DEMO FM").with("radiotext", "Demo song by Demo band, simulated").with("pty", "10").with("tp", "1")
    .with("clock", "1").with("af", "93.8,101.5").with("long_ps", "Demo station").with("rtplus_title", "Demo song").with("rtplus_artist", "Demo band")
    .copy(networks = listOf(NETWORK_DEFAULTS + mapOf("pi" to "E202", "ps" to "DEMO 2", "af" to "95.0")))

private class Memory : KeyValueStore {
    private val values = mutableMapOf<String, String>()
    override fun get(key: String) = values[key]
    override fun put(key: String, value: String) {
        values[key] = value
    }
    override fun remove(key: String) {
        values.remove(key)
    }
}

private class Plain : SecretBox {
    override fun seal(plain: String) = plain
    override fun open(sealed: String) = sealed
}

private class DemoApi : ServerApi {
    override fun rights(role: String): Set<Right> = Right.entries.toSet()
    override fun login(target: Target, user: String, password: String, code: String): Login = Login.Ok(Session(target, "demo", "demo", "admin", true))
    override fun logout(session: Session) = Unit
    override fun updates(session: Session): Answered<UpdateStatus> = Answered.Ok(UpdateStatus(false))
    override fun check(session: Session, component: String): Answered<Checked> = Answered.Forbidden
    override fun install(session: Session, plan: Plan): Answered<Unit> = Answered.Forbidden
    override fun rollback(session: Session, component: String): Answered<Unit> = Answered.Forbidden
    override fun upload(session: Session, upload: Upload): Answered<Unit> = Answered.Forbidden
    override fun backup(session: Session, passphrase: String): Answered<String> = Answered.Forbidden
    override fun acknowledge(session: Session, alarm: Alarm): Answered<Unit> = Answered.Forbidden
    override fun orderChain(session: Session, chain: String, order: ChainOrder): Answered<Unit> = Answered.Forbidden
    override fun order(session: Session, node: String, kind: OrderKind): Answered<Unit> = Answered.Forbidden
    override fun rdsLive(session: Session, node: String): Answered<String> = Answered.Ok(LIVE_PROGRAMME)
    override fun orders(session: Session): Answered<List<Sent>> = Answered.Ok(listOf(Sent("demo-site", "identify", "done", ""), Sent("demo-spare", "restart", "timed_out", "")))
}

@RunWith(AndroidJUnit4::class)
class ScreenshotsTest {
    @get:Rule val rule = createComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun shell(command: String) {
        // Read to the end: the command has finished then.
        android.os.ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).use { it.readBytes() }
    }

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        Thread.sleep(1_000)
        shell("mkdir -p /data/local/tmp/shots")
        shell("screencap -p /data/local/tmp/shots/$name.png")
    }

    @Test
    fun everyScreenIsDrawn() {
        val now = System.currentTimeMillis()
        val http = Http { _, url -> Canned(url, answer(url.path, now)) }
        val direct = Executor { it.run() }
        val target = Target(BASE)
        val answered = (probe(http, target, "demo") as Attempt.Ok).answer
        val view = LinkView(Connection.CONNECTED, answered, 1_000)
        val account = AccountController(DemoApi(), CredentialVault(Memory(), Plain()), direct)
        val visitor = AccountController(DemoApi(), CredentialVault(Memory(), Plain()), direct)
        account.signIn(target, "demo", "demo", "", false)
        val records = RecordsController(http, direct)
        records.use(Reader(target, "demo"))
        records.showHistory("demo-studio", 24)
        val book = ProfileBook().update(Profile("Demo", mapOf("address" to BASE, "fingerprint" to "")))
        val features = AppFeatures(Memory())
        val rdsChoices = RdsChoices(Memory()).apply { setProfile("demo", RdsProfile.RDS2) }
        account.rds.take(demoStation())
        account.rds.node = "demo-studio"
        account.readRdsLive("demo-studio") {
            account.rds.live = rdsLiveOf(it)
            account.rds.programme = account.rds.live?.programme
        }

        var page by mutableStateOf(Page.STATUS)
        var choice by mutableStateOf("nexuswave")
        var login by mutableStateOf(true)
        var splashAt by mutableStateOf<Long?>(900L)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val theme = Themes.resolve(choice, true)
            MaterialTheme(colorScheme = colorScheme(theme)) {
                CompositionLocalProvider(LocalFeatures provides features, LocalRdsChoices provides rdsChoices, LocalNexusTheme provides theme) {
                    Surface(Modifier.fillMaxSize()) {
                        val frozen = splashAt
                        if (frozen != null) {
                            NexuswaveSplash(frozen) {}
                        } else if (login) {
                            LoginScreen(LinkView(Connection.NOT_CONFIGURED), ProfileBook(), visitor, false, onBook = {}, onBrowse = {})
                        } else {
                            AppShell(ShellState(page, view, choice, book, false), account, records, ShellActions({ page = it }, {}, {}, {}), onScreen = { true })
                        }
                    }
                }
            }
        }
        shot("00-splash-1")
        splashAt = 2_300L
        shot("00-splash-2")
        splashAt = null
        shot("01-login")
        rule.onAllNodesWithTag(SIMULATED_TAG).assertCountEquals(0)
        login = false
        val pages = listOf(
            Page.STATUS to "02-status", Page.ALARMS to "03-alarms", Page.AUDIO to "04-audio", Page.REDUNDANCY to "05-redundancy",
            Page.ORDERS to "06-orders", Page.MORE to "07-menu", Page.HISTORY to "08-history", Page.EMISSION to "09-emission",
            Page.SERVER to "10-server", Page.HELP to "11-help", Page.BACKUP to "12-backup",
        )
        for (dark in listOf(true, false)) {
            choice = if (dark) "nexuswave" else "nexuswave-light"
            val tone = if (dark) "dark" else "light"
            for ((wanted, name) in pages) {
                page = wanted
                shot("$name-$tone")
                rule.onAllNodesWithTag(SIMULATED_TAG).assertCountEquals(1)
                if (wanted == Page.STATUS || wanted == Page.AUDIO || wanted == Page.HISTORY || wanted == Page.EMISSION) {
                    for (part in 2..if (wanted == Page.STATUS) 4 else 3) {
                        rule.onRoot().performTouchInput { swipeUp(startY = height * 0.75f, endY = height * 0.2f, durationMillis = 600) }
                        shot("$name-$tone-$part")
                    }
                }
            }
            page = Page.RDS
            shot("13-rds-$tone")
            rule.onAllNodesWithTag(SIMULATED_TAG).assertCountEquals(1)
            val cards = if (dark) {
                listOf("preview", "station", "codes", "frequencies", "networks", "timetable", "groups", "ews", "rds2", "check", "send", "live", "live-texts", "live-save")
            } else {
                listOf("preview", "station", "frequencies", "send")
            }
            for ((index, card) in cards.withIndex()) {
                // Scrolling is animated: the clock has to run for it.
                rule.mainClock.autoAdvance = true
                rule.onNodeWithTag(rdsCardTag(card)).performScrollTo()
                rule.waitForIdle()
                rule.mainClock.autoAdvance = false
                shot("13-rds-$tone-" + (index + 2).toString().padStart(2, '0') + "-$card")
            }
        }
    }
}
