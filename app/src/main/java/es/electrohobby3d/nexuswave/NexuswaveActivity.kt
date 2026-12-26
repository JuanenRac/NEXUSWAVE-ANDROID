// NEXUSWAVE-ANDROID - the activity: the splash, the sign-in and the shell with the bar at the bottom.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.lifecycle.Lifecycle
import es.electrohobby3d.nexuswave.network.Target
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import android.content.pm.PackageManager
import android.graphics.Color as SystemColor
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

private const val PROBE_PERIOD_S = 3L

/** Asked from Android 17 on before an application may reach the local network. */
private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_SDK = 37

internal val http = Http { _, url -> url.openConnection() }

/** One for the whole run, so turning the phone does not sign out. */
private var sharedAccount: AccountController? = null

private var sharedRecords: RecordsController? = null

/** The lock of the phone: the rules of the run, the screen over everything and the phone's question of this activity. */
private var sharedPolicy: LockPolicy? = null
private var currentPhone: PhoneLock? = null
private var appLocked by mutableStateOf(false)

private fun recordsOf(): RecordsController = sharedRecords ?: RecordsController(http, Executors.newSingleThreadExecutor()).also { sharedRecords = it }

/** The splash is shown once for each start of the application. */
private var splashShown = false

private fun accountOf(context: Context): AccountController = sharedAccount ?: AccountController(
    NexuswaveApi(http),
    CredentialVault(PreferencesStore(context.applicationContext.getSharedPreferences("sign_in", Context.MODE_PRIVATE)), KeystoreBox("nexuswave-sign-in")),
    Executors.newSingleThreadExecutor(),
    SessionVault(PreferencesStore(context.applicationContext.getSharedPreferences("sessions", Context.MODE_PRIVATE)), KeystoreBox("nexuswave-session")),
).also {
    it.watch = HandoffController(WearGateway(context.applicationContext), Executors.newSingleThreadExecutor(), System::currentTimeMillis)
    sharedAccount = it
}

private fun targetOf(profile: Profile): Target? = targetOf(profile.values["address"].orEmpty(), profile.values["fingerprint"].orEmpty())

class NexuswaveActivity : ComponentActivity() {
    private val tracker = LinkTracker()
    private var book by mutableStateOf(ProfileBook())
    private var now by mutableLongStateOf(0L)
    private var localNetworkDenied by mutableStateOf(false)
    private var worker: ScheduledExecutorService? = null
    private lateinit var account: AccountController
    private lateinit var gate: LockGate
    private lateinit var features: AppFeatures
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        localNetworkDenied = !granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val stored = ThemeChoice(this)
        val servers = getSharedPreferences("server", Context.MODE_PRIVATE)
        book = servers.getString("book", null)?.let(ProfileBook::decode) ?: ProfileBook()
        account = accountOf(this)
        val choices = PreferencesStore(getSharedPreferences("app_choices", Context.MODE_PRIVATE))
        features = AppFeatures(choices)
        val rdsChoices = RdsChoices(choices)
        val settingsOfLock = LockSettings(choices)
        val phone = PhoneLock(this)
        currentPhone = phone
        val first = sharedPolicy == null
        val policy = sharedPolicy ?: LockPolicy(settingsOfLock, { currentPhone?.availability() ?: LockAvailability.None }, SystemClock::elapsedRealtime).also { sharedPolicy = it }
        gate = LockGate(policy, settingsOfLock, phone)
        // A new run of the application starts locked when the person chose so, also when the activity is being restored.
        if (first) appLocked = policy.openRequired()
        if (savedInstanceState == null) restoreSession()
        setContent {
            var choice by rememberSaveable { mutableStateOf(stored.load()) }
            var page by rememberSaveable { mutableStateOf(Page.STATUS) }
            // Reading without an account: with a token, or with none.
            var browsing by rememberSaveable { mutableStateOf(false) }
            var splash by remember { mutableStateOf(!splashShown) }
            val theme = Themes.resolve(choice, isSystemInDarkTheme())
            // The icons of the system bars follow the theme, not the system.
            LaunchedEffect(theme.dark) {
                val bars = if (theme.dark) {
                    SystemBarStyle.dark(SystemColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(SystemColor.TRANSPARENT, SystemColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            MaterialTheme(colorScheme = colorScheme(theme)) {
                CompositionLocalProvider(LocalLockGate provides gate, LocalFeatures provides features, LocalRdsChoices provides rdsChoices, LocalNexusTheme provides theme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LaunchedEffect(Unit) {
                        while (true) {
                            now = SystemClock.elapsedRealtime()
                            delay(1_000)
                        }
                    }
                    val view = tracker.view(targetOf(book.current) != null, now)
                    val entry = account.session == null && !browsing
                    // Each sign-in and each sign-out starts on the first page.
                    LaunchedEffect(entry) { if (entry) page = Page.STATUS }
                    if (account.session != null && browsing) browsing = false
                    val onBook: (ProfileBook) -> Unit = { useBook(servers, it) }
                    when {
                        appLocked -> LockScreen(gate, onUnlocked = { appLocked = false }, onPasswordInstead = {
                            passwordInstead()
                            browsing = false
                        })
                        account.restoring -> RestoringScreen()
                        entry -> LoginScreen(view, book, account, localNetworkDenied, onBook = onBook, onBrowse = { browsing = true })
                        else -> Shell(
                            page = page,
                            onPage = {
                                account.clearNotice()
                                page = it
                            },
                            view = view,
                            theme = choice,
                            onTheme = {
                                stored.save(it)
                                choice = it
                            },
                            onBook = onBook,
                            onSignIn = { browsing = false },
                        )
                    }
                    if (splash) {
                        NexuswaveSplash {
                            splashShown = true
                            splash = false
                        }
                    }
                }
                }
            }
        }
        if (savedInstanceState == null) askForLocalNetwork()
    }

    @Composable
    private fun Shell(page: Page, onPage: (Page) -> Unit, view: LinkView, theme: String, onTheme: (String) -> Unit, onBook: (ProfileBook) -> Unit, onSignIn: () -> Unit) {
        AppShell(
            ShellState(page, view, theme, book, localNetworkDenied), account, recordsOf(),
            ShellActions(onPage, onTheme, onBook, onSignIn),
            // Nothing is asked while the application is not on the screen.
            onScreen = { lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) },
        )
    }

    /** The person cannot give the phone's lock: everything that would sign in by itself is forgotten and the sign-in asks for the password. */
    private fun passwordInstead() {
        account.signOut()
        account.drop()
        listOf("sessions", "sign_in").forEach { getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().apply() }
        ReadToken.value = ""
        appLocked = false
    }

    /** The saved servers changed: who was signed in belongs to the old one. */
    private fun useBook(servers: SharedPreferences, changed: ProfileBook) {
        servers.edit().putString("book", changed.encode()).apply()
        val other = changed.active != book.active || changed.profiles.size != book.profiles.size
        // In this order, so no attempt with the old settings is taken for one with the new ones.
        book = changed
        tracker.reset()
        if (account.session?.target != targetOf(changed.current)) account.drop()
        // A saved server with a kept session goes straight in.
        if (other && account.session == null) restoreSession()
        askForLocalNetwork()
    }

    private fun restoreSession() {
        if (account.session == null) account.restore(listOfNotNull(targetOf(book.current)))
    }

    /** Asked only once there is somewhere to connect to. */
    private fun askForLocalNetwork() {
        if (Build.VERSION.SDK_INT < LOCAL_NETWORK_SDK || targetOf(book.current) == null) return
        if (checkSelfPermission(LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) permission.launch(LOCAL_NETWORK)
    }

    override fun onStart() {
        super.onStart()
        if (sharedPolicy?.returned() == true) appLocked = true
        if (Build.VERSION.SDK_INT >= LOCAL_NETWORK_SDK && checkSelfPermission(LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED) {
            localNetworkDenied = false
        }
        // Only while the application is on screen: nothing is kept open in the background.
        worker = Executors.newSingleThreadScheduledExecutor().also {
            it.scheduleWithFixedDelay(::attempt, 0, PROBE_PERIOD_S, TimeUnit.SECONDS)
        }
    }

    override fun onStop() {
        worker?.shutdownNow()
        worker = null
        if (!isChangingConfigurations) {
            ListenPlayer.stop()
            sharedPolicy?.left()
        }
        super.onStop()
    }

    private fun attempt() {
        val ticket = tracker.begin()
        val target = targetOf(book.current) ?: return
        // The session goes only to the server that gave it.
        val session = account.session?.takeIf { it.target == target }
        // An unexpected fault must not stop the following attempts.
        val result = try {
            probe(http, target, session?.token ?: ReadToken.value, resources.configuration.locales[0].language)
        } catch (_: RuntimeException) {
            Attempt.Failed(Failure.UNREACHABLE)
        }
        if (result is Attempt.Ok && result.answer.locked && session != null && account.session === session) account.expire()
        tracker.finished(ticket, result, SystemClock.elapsedRealtime())
    }
}
