// NEXUSWAVE-ANDROID - the activity: the splash, the sign-in and the shell with the bar at the bottom.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.lifecycle.Lifecycle
import es.electrohobby3d.nexuswave.network.Target
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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

private val http = Http { _, url -> url.openConnection() }

/** One for the whole run, so turning the phone does not sign out. */
private var sharedAccount: AccountController? = null
private const val ALERTS_EVERY_MS = 10_000L

private var sharedRecords: RecordsController? = null

/** The lock of the phone: the rules of the run, the screen over everything and the phone's question of this activity. */
private var sharedPolicy: LockPolicy? = null
private var currentPhone: PhoneLock? = null
private var appLocked by mutableStateOf(false)

private fun recordsOf(): RecordsController = sharedRecords ?: RecordsController(http, Executors.newSingleThreadExecutor()).also { sharedRecords = it }

/** The splash is shown once for each start of the application. */
private var splashShown = false

/** The pages on the bar at the bottom. */
private val TABS = setOf(Page.STATUS, Page.ALARMS, Page.AUDIO, Page.REDUNDANCY, Page.ORDERS, Page.MORE)

private class Section(val page: Page, val label: Int, val icon: ImageVector)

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
                CompositionLocalProvider(LocalLockGate provides gate, LocalFeatures provides features) {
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

    /** The bar at the top, the page in the middle and the bar of the sections at the bottom. */
    @Composable
    private fun Shell(page: Page, onPage: (Page) -> Unit, view: LinkView, theme: String, onTheme: (String) -> Unit, onBook: (ProfileBook) -> Unit, onSignIn: () -> Unit) {
        var profile by rememberSaveable { mutableStateOf(false) }
        val sections = listOf(
            Section(Page.STATUS, R.string.page_status, Icons.Filled.Home),
            Section(Page.ALARMS, R.string.alarms, Icons.Filled.Notifications),
            Section(Page.AUDIO, R.string.audio_rds, Icons.Filled.GraphicEq),
            Section(Page.REDUNDANCY, R.string.redundancy, Icons.Filled.SwapHoriz),
            Section(Page.ORDERS, R.string.orders, Icons.Filled.PlayArrow),
            Section(Page.MORE, R.string.more, Icons.Filled.Menu),
        ).filter { it.page != Page.ORDERS || Right.ORDER in account.rights }
        val below = page !in TABS
        BackHandler(enabled = below || page != Page.STATUS) { onPage(if (below) Page.MORE else Page.STATUS) }
        if (profile) {
            ProfileDialog(account, onSignIn = {
                profile = false
                onSignIn()
            }, onDismiss = { profile = false })
        }
        Scaffold(
            topBar = {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NexuswaveLogo(32)
                    Column(Modifier.weight(1f)) {
                        Text("NEXUSWAVE", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text(stringResource(stateText(view.connection)), style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { profile = true }) { Icon(Icons.Filled.Person, contentDescription = stringResource(R.string.account)) }
                }
            },
            bottomBar = {
                NavigationBar {
                    sections.forEach { section ->
                        NavigationBarItem(
                            selected = page == section.page || (section.page == Page.MORE && below),
                            onClick = { onPage(section.page) },
                            alwaysShowLabel = false,
                            icon = { Icon(section.icon, contentDescription = stringResource(section.label)) },
                            label = { Text(stringResource(section.label), maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            },
        ) { padding ->
            // Each page has its own place in its own scroll.
            key(page) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (below) TextButton(onClick = { onPage(Page.MORE) }) { Text(stringResource(R.string.back)) }
                    val records = recordsOf()
                    val session = account.session
                    val reader = session?.let { Reader(it.target, it.token) } ?: targetOf(book.current)?.let { Reader(it, ReadToken.value.takeIf(::isToken)) }
                    SideEffect { records.use(reader) }
                    LaunchedEffect(reader) {
                        while (true) {
                            // Nothing is asked while the application is not on the screen.
                            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) records.refreshAlerts()
                            delay(ALERTS_EVERY_MS)
                        }
                    }
                    WarningBanner(records, account)
                    Text(stringResource(pageTitle(page)), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    when (page) {
                        Page.STATUS -> ConnectionCard(view, localNetworkDenied)
                        Page.MORE -> MorePage(account, theme, onTheme, onOpen = onPage, onAccount = { profile = true })
                        Page.SERVER -> ServerPage(book, onBook)
                        Page.APP -> AppPage()
                        Page.HISTORY -> HistoryPage(records)
                        Page.EMISSION -> EmissionPage(records, account)
                        else -> PageBody(page, view, account)
                    }
                }
            }
        }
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
        if (!isChangingConfigurations) sharedPolicy?.left()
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
        if (result is Attempt.Ok && result.answer.locked && session != null && account.session === session) account.expire()
        tracker.finished(ticket, result, SystemClock.elapsedRealtime())
    }
}
