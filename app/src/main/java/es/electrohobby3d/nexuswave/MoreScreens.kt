// NEXUSWAVE-ANDROID - the pages behind the bar at the bottom: the list of the last one, updates, backup, help and about.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
package es.electrohobby3d.nexuswave

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.heightIn
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/** The first five are on the bar at the bottom (orders only for who may give them); the rest open from the last of them. */
enum class Page { STATUS, ALARMS, AUDIO, REDUNDANCY, ORDERS, MORE, SERVER, UPDATES, BACKUP, HELP, ABOUT, HISTORY, EMISSION, APP, RDS }

internal fun noticeText(notice: Notice): Int = when (notice) {
    Notice.CODE_REQUIRED -> R.string.notice_code_required
    Notice.WRONG_LOGIN -> R.string.notice_wrong_login
    Notice.TOO_MANY -> R.string.notice_too_many
    Notice.NO_ACCOUNTS -> R.string.notice_no_accounts
    Notice.UNEXPECTED -> R.string.notice_unexpected
    Notice.EXPIRED -> R.string.notice_expired
    Notice.FORBIDDEN -> R.string.notice_forbidden
    Notice.REFUSED -> R.string.notice_refused
    Notice.UNREACHABLE -> R.string.notice_unreachable
    Notice.CERTIFICATE -> R.string.notice_certificate
    Notice.NO_NETWORK -> R.string.notice_no_network
    Notice.TOO_LARGE -> R.string.notice_too_large
    Notice.UP_TO_DATE -> R.string.notice_up_to_date
    Notice.PLAN_READY -> R.string.notice_plan_ready
    Notice.STARTED -> R.string.notice_started
    Notice.DONE -> R.string.notice_done
    Notice.ORDER_SENT -> R.string.notice_order_sent
}

internal fun noticeTone(notice: Notice): Tone = when (notice) {
    Notice.DONE, Notice.ORDER_SENT, Notice.STARTED, Notice.UP_TO_DATE, Notice.PLAN_READY -> Tone.OK
    Notice.CODE_REQUIRED, Notice.EXPIRED -> Tone.WARN
    else -> Tone.ALARM
}

@Composable
internal fun PlainField(value: String, onChange: (String) -> Unit, label: String, icon: ImageVector? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun Confirm(text: String, onYes: () -> Unit, onNo: () -> Unit, sensitive: Boolean = true) {
    val gate = LocalLockGate.current
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    val title = stringResource(R.string.lock_prompt_title)
    val subtitle = stringResource(R.string.lock_prompt_order)
    // Gone with its question, an order is not sent: the phone's answer is waited for inside the dialog.
    val yes: () -> Unit = {
        if (!sensitive || gate == null) {
            onYes()
        } else if (!asking) {
            asking = true
            scope.launch {
                val allowed = gate.allow(title, subtitle)
                asking = false
                if (allowed) onYes()
            }
        }
    }
    AlertDialog(
        onDismissRequest = onNo,
        icon = { IconBadge(if (sensitive) Icons.Filled.Warning else Icons.Filled.StopCircle, toneColor(Tone.WARN), 52.dp) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = yes) { ActionText(R.string.confirm) } },
        dismissButton = { TextButton(onClick = onNo) { ActionText(R.string.cancel) } },
    )
}

/** The saved servers: choose one, add one or delete the one in use. */
@Composable
fun ProfileRow(book: ProfileBook, onBook: (ProfileBook) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val unnamed = stringResource(R.string.profile_unnamed)
    fun label(index: Int) = book.profiles[index].name.ifBlank { "$unnamed ${index + 1}" }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            IconTextButton(Icons.Filled.Dns, stringResource(R.string.profile) + ": " + label(book.active)) { open = true }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                book.profiles.indices.forEach { index ->
                    DropdownMenuItem(
                        text = { Text((if (index == book.active) "\u2713 " else "") + label(index)) },
                        onClick = {
                            open = false
                            onBook(book.select(index))
                        },
                    )
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(enabled = book.profiles.size < PROFILES_MAX, onClick = { onBook(book.add()) }) { ActionText(R.string.profile_new) }
        TextButton(onClick = { deleting = true }) { ActionText(R.string.profile_delete) }
    }
    if (deleting) {
        Confirm(stringResource(R.string.profile_delete_confirm, label(book.active)), {
            deleting = false
            onBook(book.remove())
        }, { deleting = false })
    }
}

/** The title of a page. */
internal fun pageTitle(page: Page): Int = when (page) {
    Page.STATUS -> R.string.page_status
    Page.ALARMS -> R.string.alarms
    Page.AUDIO -> R.string.audio_rds
    Page.REDUNDANCY -> R.string.redundancy
    Page.ORDERS -> R.string.orders
    Page.MORE -> R.string.more
    Page.SERVER -> R.string.server_page
    Page.UPDATES -> R.string.updates
    Page.BACKUP -> R.string.backup
    Page.HELP -> R.string.help
    Page.ABOUT -> R.string.about
    Page.HISTORY -> R.string.page_history
    Page.EMISSION -> R.string.page_emission
    Page.APP -> R.string.page_app
    Page.RDS -> R.string.rds_x_title
}

internal fun pageIcon(page: Page): ImageVector = when (page) {
    Page.STATUS -> Icons.Filled.Home
    Page.ALARMS -> Icons.Filled.Notifications
    Page.AUDIO -> Icons.Filled.GraphicEq
    Page.REDUNDANCY -> Icons.Filled.SwapHoriz
    Page.ORDERS -> Icons.Filled.PlayArrow
    Page.MORE -> Icons.Filled.Menu
    Page.SERVER -> Icons.Filled.Dns
    Page.UPDATES -> Icons.Filled.SystemUpdate
    Page.BACKUP -> Icons.Filled.Backup
    Page.HELP -> Icons.AutoMirrored.Filled.Help
    Page.ABOUT -> Icons.Filled.Info
    Page.HISTORY -> Icons.AutoMirrored.Filled.ShowChart
    Page.EMISSION -> Icons.Filled.CellTower
    Page.APP -> Icons.Filled.Security
    Page.RDS -> Icons.Filled.Radio
}

/** The sections this account may open, in the order of the menu. */
internal fun menuPages(rights: Set<Right>, history: Boolean, emission: Boolean, main: Boolean, rds: Boolean = true): List<Page> = buildList {
    if (main) {
        add(Page.ALARMS)
        add(Page.AUDIO)
        add(Page.REDUNDANCY)
        if (Right.ORDER in rights) add(Page.ORDERS)
    }
    // Anybody may edit and keep a file; sending needs the right of the account.
    if (rds) add(Page.RDS)
    if (history) add(Page.HISTORY)
    if (emission) add(Page.EMISSION)
    add(Page.SERVER)
    if (Right.SEE_UPDATES in rights) add(Page.UPDATES)
    if (Right.BACKUP in rights) add(Page.BACKUP)
    add(Page.APP)
    add(Page.HELP)
    add(Page.ABOUT)
}

/** The large buttons of the sections; [main] includes those of the bar at the bottom. */
@Composable
internal fun SectionMenu(account: AccountController, onOpen: (Page) -> Unit, main: Boolean = true) {
    val pages = menuPages(account.rights, featureOn(Feature.HISTORY), featureOn(Feature.EMISSION), main, featureOn(Feature.RDS_EDITOR))
    TileGrid(pages.map { page ->
        val tile: @Composable (Modifier) -> Unit = { MenuTile(pageIcon(page), stringResource(pageTitle(page)), it) { onOpen(page) } }
        tile
    })
}

/** The last page of the bar. Updates and backup appear only for an account that may use them. */
@Composable
fun MorePage(account: AccountController, theme: String, onTheme: (String) -> Unit, onOpen: (Page) -> Unit, onAccount: () -> Unit) {
    val session = account.session
    Panel(onClick = onAccount) {
        Heading(
            Icons.Filled.Person, stringResource(R.string.account),
            session?.let { stringResource(R.string.signed_in_as, it.name, stringResource(roleText(it.role))) } ?: stringResource(R.string.reading_only),
            size = 48.dp,
        ) { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
    }
    SectionMenu(account, onOpen, main = false)
    Panel { ThemePicker(theme, onTheme) }
}

/** What a page that is not the list, the status or the server shows under its title. */
@Composable
fun PageBody(page: Page, view: LinkView, account: AccountController) {
    account.notice?.let { notice ->
        val tone = noticeTone(notice)
        Panel(tone = tone) { Fact(toneIcon(tone), stringResource(noticeText(notice), account.detail), tone.takeIf { it != Tone.UNKNOWN }) }
    }
    if (account.busy) {
        Text(stringResource(R.string.working))
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    when (page) {
        Page.ALARMS -> AlarmsPage(view, account)
        Page.AUDIO -> {
            AudioPage(view)
            AudioPointsSection(account)
        }
        Page.REDUNDANCY -> RedundancyPage(view, account)
        Page.ORDERS -> OrdersPage(view, account)
        Page.UPDATES -> UpdatesPage(account)
        Page.BACKUP -> BackupPage(account)
        Page.HELP -> HelpPage()
        else -> AboutPage()
    }
}

private class Picked(val uri: Uri, val name: String, val size: Long)

@Composable
private fun UpdatesPage(account: AccountController) {
    LaunchedEffect(account.session) { account.refreshUpdates() }
    IconTextButton(Icons.Filled.Refresh, stringResource(R.string.refresh), enabled = !account.busy) { account.refreshUpdates() }
    val status = account.updates ?: return
    if (!status.enabled || (!status.github && !status.upload)) EmptyState(Icons.Filled.CloudOff, stringResource(R.string.updates_off))
    if (status.busy) Fact(Icons.Filled.HourglassBottom, stringResource(R.string.updates_busy), Tone.WARN)
    val mayInstall = Right.INSTALL_UPDATES in account.rights
    val free = !account.busy && !status.busy
    var restoring by remember { mutableStateOf<Program?>(null) }
    status.programs.forEach { program ->
        Panel {
            Heading(Icons.Filled.Memory, stringResource(R.string.program_version, program.id, program.installed ?: "-"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status.github && Right.CHECK_UPDATES in account.rights) {
                    IconTextButton(Icons.Filled.CloudSync, stringResource(R.string.check_github), Modifier.weight(1f), free) { account.check(program.id) }
                }
                if (mayInstall && program.canRestore) {
                    IconTextButton(Icons.Filled.History, stringResource(R.string.roll_back), Modifier.weight(1f), free) { restoring = program }
                }
            }
        }
    }
    restoring?.let { program ->
        Confirm(stringResource(R.string.roll_back_confirm, program.id), {
            restoring = null
            account.rollback(program.id)
        }, { restoring = null })
    }
    var installing by remember { mutableStateOf(false) }
    status.plan?.let { plan ->
        Panel(tone = Tone.OK) {
            Heading(Icons.Filled.SystemUpdate, stringResource(R.string.plan, plan.component, plan.current ?: "-", plan.version))
            if (mayInstall && plan.installable) {
                Button(enabled = free, onClick = { installing = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Text("  " + stringResource(R.string.install))
                }
            }
            if (!plan.installable) Fact(Icons.Filled.Info, stringResource(R.string.not_installable))
        }
        if (installing) {
            Confirm(stringResource(R.string.install_confirm, plan.component, plan.version), {
                installing = false
                account.install()
            }, { installing = false })
        }
    }
    status.report?.let { Fact(Icons.Filled.History, stringResource(R.string.last_update, it)) }
    if (mayInstall && status.upload) PackageUpload(account, free)
}

@Composable
private fun PackageUpload(account: AccountController, free: Boolean) {
    val context = LocalContext.current
    var archive by remember { mutableStateOf<Picked?>(null) }
    var signature by remember { mutableStateOf("") }
    fun picked(uri: Uri): Picked? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst()) Picked(uri, it.getString(0).orEmpty(), it.getLong(1)) else null
        }
    }.getOrNull()
    val chooseArchive = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        archive = uri?.let(::picked)
    }
    val chooseSignature = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        signature = uri?.let { chosen ->
            runCatching {
                context.contentResolver.openInputStream(chosen)?.use { input ->
                    val buffer = ByteArray(SIGNATURE_MAX_BYTES + 1)
                    var length = 0
                    while (length < buffer.size) {
                        val read = input.read(buffer, length, buffer.size - length)
                        if (read < 0) break
                        length += read
                    }
                    if (length > SIGNATURE_MAX_BYTES) "" else String(buffer, 0, length, Charsets.UTF_8).trim()
                }
            }.getOrNull()
        }.orEmpty()
    }
    IconTextButton(Icons.Filled.FolderOpen, stringResource(R.string.choose_package), Modifier.fillMaxWidth()) { chooseArchive.launch(arrayOf("*/*")) }
    IconTextButton(Icons.Filled.VerifiedUser, stringResource(R.string.choose_signature), Modifier.fillMaxWidth()) { chooseSignature.launch(arrayOf("*/*")) }
    val file = archive ?: return
    Text(file.name)
    val component = componentOfPackage(file.name, SYSTEM_PREFIX)
    if (component == null || file.size <= 0 || file.size > PACKAGE_MAX_BYTES) {
        Fact(Icons.Filled.Warning, stringResource(R.string.wrong_package), Tone.ALARM)
        return
    }
    Button(
        enabled = free && signature.isNotEmpty(),
        onClick = {
            val resolver = context.applicationContext.contentResolver
            account.upload(Upload(component, file.name, signature, file.size) { requireNotNull(resolver.openInputStream(file.uri)) })
        },
    ) { ActionText(R.string.upload_package) }
}

@Composable
private fun BackupPage(account: AccountController) {
    val context = LocalContext.current
    var passphrase by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var saved by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = account.backup
        if (uri != null && content != null) {
            saved = runCatching {
                requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(content.toByteArray()) }
            }.isSuccess
            if (saved == true) account.backupSaved()
        }
    }
    Panel { Heading(Icons.Filled.Backup, stringResource(R.string.backup), stringResource(R.string.backup_note), size = 48.dp) }
    SecretField(passphrase, { passphrase = it.take(256) }, stringResource(R.string.passphrase), stringResource(R.string.passphrase_hint, PASSPHRASE_MIN), icon = Icons.Filled.Key)
    PassphraseMeter(passphrase.length)
    SecretField(again, { again = it.take(256) }, stringResource(R.string.passphrase_again), isError = again.isNotEmpty() && again != passphrase, icon = Icons.Filled.Key)
    Button(
        enabled = !account.busy && passphrase.length >= PASSPHRASE_MIN && passphrase == again,
        onClick = {
            saved = null
            account.makeBackup(passphrase)
            passphrase = ""
            again = ""
        },
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null)
        Text("  " + stringResource(R.string.make_backup))
    }
    if (account.backup != null) {
        Button(onClick = { save.launch("$SYSTEM_PREFIX-backup.json") }) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Text("  " + stringResource(R.string.save_backup))
        }
    }
    saved?.let { Fact(if (it) Icons.Filled.CheckCircle else Icons.Filled.Error, stringResource(if (it) R.string.backup_saved else R.string.backup_not_saved), if (it) Tone.OK else Tone.ALARM) }
}

/** One card for each subject: its icon and name, and the words when it is opened. */
@Composable
private fun HelpPage() {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    listOf(
        Triple(Icons.Filled.PersonAdd, R.string.no_user_yet, R.string.help_first_user),
        Triple(Icons.Filled.Dns, R.string.server_page, R.string.help_connect),
        Triple(Icons.AutoMirrored.Filled.Login, R.string.sign_in, R.string.help_sign_in),
        Triple(Icons.Filled.Groups, R.string.help_title_roles, R.string.help_roles),
        Triple(Icons.Filled.SystemUpdate, R.string.updates, R.string.help_updates),
        Triple(Icons.Filled.Backup, R.string.backup, R.string.help_backup),
        Triple(Icons.Filled.CellTower, R.string.orders, R.string.help_rf),
    ).forEachIndexed { index, (icon, title, words) ->
        val shown = open == index
        Panel(onClick = { open = if (shown) null else index }) {
            Heading(icon, stringResource(title)) { Icon(if (shown) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null) }
            if (shown) Text(stringResource(words))
        }
    }
}

@Composable
internal fun AboutPage() {
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    NexuswaveLogo(96)
    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.about_version, version))
    Panel {
        Fact(Icons.Filled.Person, "JuanenRac (Electro Hobby 3D)")
        Fact(Icons.Filled.Gavel, "GPL-3.0-or-later")
        Fact(Icons.Filled.Science, stringResource(R.string.about_text))
    }
}
