// NEXUSWAVE-ANDROID - the frame of the application: the bar at the top, the page in the middle and the sections at the bottom.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import kotlinx.coroutines.delay

private const val ALERTS_EVERY_MS = 10_000L

/** The bar is narrow: two of its pages have a shorter name there. The icon still says the full one. */
private fun barLabel(page: Page): Int = when (page) {
    Page.AUDIO -> R.string.bar_audio
    Page.REDUNDANCY -> R.string.bar_chains
    else -> pageTitle(page)
}

/** The pages on the bar at the bottom. */
private val TABS = listOf(Page.STATUS, Page.ALARMS, Page.AUDIO, Page.REDUNDANCY, Page.ORDERS, Page.MORE)

internal class ShellState(val page: Page, val view: LinkView, val theme: String, val book: ProfileBook, val localNetworkDenied: Boolean)

internal class ShellActions(
    val onPage: (Page) -> Unit,
    val onTheme: (String) -> Unit,
    val onBook: (ProfileBook) -> Unit,
    val onSignIn: () -> Unit,
)

@Composable
internal fun AppShell(state: ShellState, account: AccountController, records: RecordsController, actions: ShellActions, onScreen: () -> Boolean) {
    var profile by rememberSaveable { mutableStateOf(false) }
    val page = state.page
    val view = state.view
    val tabs = TABS.filter { it != Page.ORDERS || Right.ORDER in account.rights }
    val below = page !in tabs
    BackHandler(enabled = below || page != Page.STATUS) { actions.onPage(if (below) Page.MORE else Page.STATUS) }
    if (profile) {
        ProfileDialog(account, onSignIn = {
            profile = false
            actions.onSignIn()
        }, onDismiss = { profile = false })
    }
    val pending = view.answer?.takeIf { view.connection == Connection.CONNECTED }?.alarms?.active?.count { !it.acknowledged } ?: 0
    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (below) {
                    IconButton(onClick = { actions.onPage(Page.MORE) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                }
                NexuswaveLogo(36)
                Column(Modifier.weight(1f)) {
                    Text("NEXUSWAVE", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    val tone = stateTone(view.connection)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(stateIcon(view.connection), contentDescription = null, tint = toneColor(tone), modifier = Modifier.size(16.dp))
                        Text(stringResource(stateText(view.connection)), style = MaterialTheme.typography.bodySmall)
                    }
                }
                // The one mark of simulated data, in the corner of every page.
                if (anySimulated(view, records.series, records.emission, records.alerts, records.transmitters.values) || ListenPlayer.simulated) SimulatedMark()
                IconButton(onClick = { profile = true }) { Icon(Icons.Filled.AccountCircle, contentDescription = stringResource(R.string.account)) }
            }
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = page == tab || (tab == Page.MORE && below),
                        onClick = { actions.onPage(tab) },
                        alwaysShowLabel = false,
                        icon = {
                            if (tab == Page.ALARMS && pending > 0) {
                                BadgedBox(badge = { Badge { Text("$pending") } }) { Icon(pageIcon(tab), contentDescription = stringResource(pageTitle(tab))) }
                            } else {
                                Icon(pageIcon(tab), contentDescription = stringResource(pageTitle(tab)))
                            }
                        },
                        label = { Text(stringResource(barLabel(tab)), maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        },
    ) { padding ->
        // Each page has its own place in its own scroll.
        key(page) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val session = account.session
                val reader = session?.let { Reader(it.target, it.token) } ?: targetOf(state.book.current.values["address"].orEmpty(), state.book.current.values["fingerprint"].orEmpty())
                    ?.let { Reader(it, ReadToken.value.takeIf(::isToken)) }
                SideEffect { records.use(reader) }
                LaunchedEffect(reader) {
                    while (true) {
                        if (onScreen()) records.refreshAlerts()
                        delay(ALERTS_EVERY_MS)
                    }
                }
                // Only the status page draws the transmitters, so only there they are asked for.
                val asked = view.answer?.takeIf { view.connection == Connection.CONNECTED }?.nodes?.map { it.id }.orEmpty()
                LaunchedEffect(reader, page, asked) {
                    while (page == Page.STATUS && asked.isNotEmpty()) {
                        if (onScreen()) records.refreshTransmitters(asked)
                        delay(ALERTS_EVERY_MS)
                    }
                }
                WarningBanner(records, account)
                ScreenTitle(pageIcon(page), stringResource(pageTitle(page)))
                when (page) {
                    Page.STATUS -> StatusPage(view, state.localNetworkDenied, account, actions.onPage, records.transmitters)
                    Page.MORE -> MorePage(account, state.theme, actions.onTheme, onOpen = actions.onPage, onAccount = { profile = true })
                    Page.SERVER -> ServerPage(view, state.book, actions.onBook)
                    Page.APP -> AppPage()
                    Page.HISTORY -> HistoryPage(records)
                    Page.RDS -> RdsPage(view, account, records)
                    Page.EMISSION -> EmissionPage(records, account)
                    else -> PageBody(page, view, account)
                }
            }
        }
    }
}
