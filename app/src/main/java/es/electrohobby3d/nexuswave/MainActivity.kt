// NEXUSWAVE-ANDROID - the activity.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import android.content.Context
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
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

private fun colorScheme(theme: NexusTheme): ColorScheme {
    val base = if (theme.dark) darkColorScheme() else lightColorScheme()
    val panel = Color(theme.panel)
    return base.copy(
        primary = Color(theme.accent),
        onPrimary = Color(theme.onAccent),
        secondary = Color(theme.accent),
        onSecondary = Color(theme.onAccent),
        background = Color(theme.bg),
        onBackground = Color(theme.text),
        surface = Color(theme.bg),
        onSurface = Color(theme.text),
        surfaceVariant = panel,
        onSurfaceVariant = Color(theme.muted),
        // Menus and cards take their ground from these.
        surfaceContainer = panel,
        surfaceContainerLow = panel,
        surfaceContainerHigh = panel,
        outline = Color(theme.line),
        outlineVariant = Color(theme.line),
        error = Color(theme.error),
        onError = Color(theme.bg),
    )
}

private const val PROBE_PERIOD_S = 3L

/** Asked from Android 17 on before an application may reach the local network. */
private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_SDK = 37

private val http = Http { _, url -> url.openConnection() }

/** One for the whole run, so turning the phone does not sign out. */
private var sharedAccount: AccountController? = null

private fun accountOf(context: Context): AccountController = sharedAccount ?: AccountController(
    NexuswaveApi(http),
    CredentialVault(PreferencesStore(context.applicationContext.getSharedPreferences("sign_in", Context.MODE_PRIVATE)), KeystoreBox("nexuswave-sign-in")),
    Executors.newSingleThreadExecutor(),
).also {
    it.watch = HandoffController(WearGateway(context.applicationContext), Executors.newSingleThreadExecutor(), System::currentTimeMillis)
    sharedAccount = it
}

private fun targetOf(profile: Profile): Target? = targetOf(profile.values["address"].orEmpty(), profile.values["fingerprint"].orEmpty())

class MainActivity : ComponentActivity() {
    private val tracker = LinkTracker()
    private var book by mutableStateOf(ProfileBook())
    private var now by mutableLongStateOf(0L)
    private var localNetworkDenied by mutableStateOf(false)
    private var worker: ScheduledExecutorService? = null
    private lateinit var account: AccountController
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        localNetworkDenied = !granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val stored = ThemeChoice(this)
        val servers = getSharedPreferences("server", Context.MODE_PRIVATE)
        book = servers.getString("book", null)?.let(ProfileBook::decode) ?: ProfileBook()
        account = accountOf(this)
        setContent {
            var choice by rememberSaveable { mutableStateOf(stored.load()) }
            var page by rememberSaveable { mutableStateOf(Page.MAIN) }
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
                Surface(modifier = Modifier.fillMaxSize()) {
                    LaunchedEffect(Unit) {
                        while (true) {
                            now = SystemClock.elapsedRealtime()
                            delay(1_000)
                        }
                    }
                    val target = targetOf(book.current)
                    if (page == Page.MAIN) {
                        ServerScreen(
                            view = tracker.view(target != null, now),
                            book = book,
                            account = account,
                            localNetworkDenied = localNetworkDenied,
                            themeChoice = choice,
                            onTheme = {
                                stored.save(it)
                                choice = it
                            },
                            onBook = { changed ->
                                servers.edit().putString("book", changed.encode()).apply()
                                // In this order, so no attempt with the old settings is taken for one with the new ones.
                                book = changed
                                tracker.reset()
                                if (account.session?.target != targetOf(changed.current)) account.drop()
                                askForLocalNetwork()
                            },
                            onOpen = { page = it },
                        )
                    } else {
                        SubPage(page, tracker.view(target != null, now), account, listOfNotNull(target)) { page = Page.MAIN }
                    }
                }
            }
        }
        if (savedInstanceState == null) askForLocalNetwork()
    }

    /** Asked only once there is somewhere to connect to. */
    private fun askForLocalNetwork() {
        if (Build.VERSION.SDK_INT < LOCAL_NETWORK_SDK || targetOf(book.current) == null) return
        if (checkSelfPermission(LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) permission.launch(LOCAL_NETWORK)
    }

    override fun onStart() {
        super.onStart()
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
        super.onStop()
    }

    private fun attempt() {
        val ticket = tracker.begin()
        val target = targetOf(book.current) ?: return
        // The session goes only to the server that gave it.
        val session = account.session?.takeIf { it.target == target }
        // An unexpected fault must not stop the following attempts.
        val result = try {
            probe(http, target, session?.token ?: ReadToken.value)
        } catch (_: RuntimeException) {
            Attempt.Failed(Failure.UNREACHABLE)
        }
        if (result is Attempt.Ok && result.answer.locked && session != null && account.session === session) account.drop()
        tracker.finished(ticket, result, SystemClock.elapsedRealtime())
    }
}
