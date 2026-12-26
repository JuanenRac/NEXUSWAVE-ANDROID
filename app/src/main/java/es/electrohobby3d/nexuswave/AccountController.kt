// NEXUSWAVE-ANDROID - the account of this run of the application.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.network.Target
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.Executor

/** What the last action ended in. [detail] is the short reason the server gave, when it gave one. */
enum class Notice {
    CODE_REQUIRED, WRONG_LOGIN, TOO_MANY, NO_ACCOUNTS, UNEXPECTED, EXPIRED, FORBIDDEN, REFUSED, UNREACHABLE, CERTIFICATE, NO_NETWORK, TOO_LARGE,
    UP_TO_DATE, PLAN_READY, STARTED, DONE, ORDER_SENT,
}

/**
 * The account of this run of the application and what it asks of the server. Of it only the session is kept, and the
 * sign-in when the person asked, both sealed. An answer that arrives after signing out is dropped.
 */
class AccountController(private val api: ServerApi, private val vault: CredentialVault, private val work: Executor, private val sessions: SessionVault? = null) {
    /** Null where there is no watch to hand the session to. */
    var watch: HandoffController? = null

    var session by mutableStateOf<Session?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    /** True while the session kept from the last time is being tried. */
    var restoring by mutableStateOf(false)
        private set
    var notice by mutableStateOf<Notice?>(null)
        private set
    var detail by mutableStateOf("")
        private set
    var updates by mutableStateOf<UpdateStatus?>(null)
        private set

    /** The latest orders, as the server lists them. */
    var orders by mutableStateOf<List<Sent>?>(null)
        private set

    /** A backup received and not yet saved to a file. */
    var backup by mutableStateOf<String?>(null)
        private set

    /** The RDS editor: a draft of this run of the application, kept while the pages change. */
    val rds = RdsEditor()

    @Volatile
    private var epoch = 0

    val rights: Set<Right> get() = session?.let { api.rights(it.role) }.orEmpty()

    fun remembered(target: Target): StoredCredentials? = vault.load(target.base)

    fun forget(target: Target) = vault.forget(target.base)

    fun hasSession(target: Target): Boolean = sessions?.load(target) != null

    /**
     * Takes up the session kept for one of [targets], after asking the server whether it is still good. A server that
     * cannot be reached leaves it in place: the first answer that refuses it ends it.
     */
    fun restore(targets: List<Target>) {
        val kept = sessions?.let { vault -> targets.mapNotNull(vault::load) }.orEmpty()
        if (kept.isEmpty() || session != null || restoring) return
        restoring = true
        clearNotice()
        val mine = epoch
        work.execute {
            var good: Session? = null
            var unreached: Session? = null
            var lost: Lost? = null
            var over = false
            for (candidate in kept) {
                when (val answer = runCatching { api.resume(candidate) }.getOrNull()) {
                    is Answered.Ok -> good = answer.value
                    Answered.Expired, Answered.Forbidden -> {
                        sessions?.forget(candidate.target.base)
                        over = true
                    }
                    is Answered.None -> if (answer.reason == Lost.UNREACHABLE || answer.reason == Lost.NO_NETWORK) {
                        unreached = unreached ?: candidate
                    } else {
                        lost = answer.reason
                    }
                    else -> Unit
                }
                if (good != null) break
            }
            synchronized(this) {
                if (mine != epoch) return@execute
                restoring = false
                session = good ?: unreached
                if (session == null) notice = if (over) Notice.EXPIRED else lost?.let(::noticeOf)
            }
        }
    }

    fun clearNotice() {
        notice = null
        detail = ""
    }

    /** One thing at a time; [done] runs only when nobody signed out in the meantime. */
    private fun <T> start(ask: () -> T, done: (T) -> Unit) {
        if (busy) return
        busy = true
        clearNotice()
        val mine = epoch
        work.execute {
            val result = runCatching(ask)
            synchronized(this) {
                if (mine != epoch) return@execute
                busy = false
                result.fold(done) { notice = Notice.UNEXPECTED }
            }
        }
    }

    fun signIn(target: Target, user: String, password: String, code: String, remember: Boolean) =
        start({ api.login(target, user, password, code) }) { result ->
            when (result) {
                is Login.Ok -> {
                    session = result.session
                    sessions?.save(result.session)
                    // Only what the server accepted is kept, and the one-time code never is.
                    if (remember) vault.save(target.base, user, password) else vault.forget(target.base)
                }
                Login.CodeRequired -> notice = Notice.CODE_REQUIRED
                Login.Refused -> notice = Notice.WRONG_LOGIN
                Login.TooMany -> notice = Notice.TOO_MANY
                Login.NoAccounts -> notice = Notice.NO_ACCOUNTS
                Login.Unexpected -> notice = Notice.UNEXPECTED
                is Login.None -> notice = noticeOf(result.reason)
            }
        }

    /** Forgets the session on the phone at once, and then tells the server. */
    fun signOut() {
        val old = session ?: return
        sessions?.forget(old.target.base)
        drop()
        work.execute { runCatching { api.logout(old) } }
    }

    /** The server no longer takes the session: it is not kept either, and the sign-in says why. */
    fun expire() {
        val old = session ?: return
        sessions?.forget(old.target.base)
        drop()
        notice = Notice.EXPIRED
    }

    /** Leaves the session without forgetting it: the server configured is another one now. */
    @Synchronized
    fun drop() {
        epoch++
        if (session != null) watch?.ended()
        session = null
        updates = null
        orders = null
        backup = null
        rds.leaveServer()
        busy = false
        restoring = false
        clearNotice()
    }

    private fun <T> asked(ask: (Session) -> Answered<T>, done: (T) -> Unit) {
        val current = session ?: return
        start({ ask(current) }) { result ->
            when (result) {
                is Answered.Ok -> done(result.value)
                Answered.Expired -> expire()
                Answered.Forbidden -> notice = Notice.FORBIDDEN
                is Answered.Refused -> {
                    detail = result.reason
                    notice = Notice.REFUSED
                }
                is Answered.None -> notice = noticeOf(result.reason)
            }
        }
    }

    /** Reads the state again, keeping the word about the action just made. */
    fun refreshUpdates(after: Notice? = null) {
        if (Right.SEE_UPDATES !in rights) return
        asked({ api.updates(it) }) {
            updates = it
            notice = after
        }
    }

    fun check(component: String) {
        if (Right.CHECK_UPDATES !in rights || updates?.github != true) return
        asked({ api.check(it, component) }) { refreshUpdates(if (it == Checked.UP_TO_DATE) Notice.UP_TO_DATE else Notice.PLAN_READY) }
    }

    /** Only the plan on the screen, and only when the server still offers to install it. */
    fun install() {
        val plan = updates?.plan ?: return
        if (Right.INSTALL_UPDATES !in rights || !plan.installable) return
        asked({ api.install(it, plan) }) { refreshUpdates(Notice.STARTED) }
    }

    fun rollback(component: String) {
        if (Right.INSTALL_UPDATES !in rights || updates?.programs?.any { it.id == component && it.canRestore } != true) return
        asked({ api.rollback(it, component) }) { refreshUpdates(Notice.STARTED) }
    }

    fun upload(upload: Upload) {
        if (Right.INSTALL_UPDATES !in rights || updates?.upload != true) return
        asked({ api.upload(it, upload) }) { refreshUpdates(Notice.PLAN_READY) }
    }

    fun makeBackup(passphrase: String) {
        if (Right.BACKUP !in rights || passphrase.length < PASSPHRASE_MIN) return
        asked({ api.backup(it, passphrase) }) { backup = it }
    }

    fun backupSaved() {
        backup = null
    }

    /** Called only from the confirmation of the screen; the server decides again. */
    fun acknowledge(alarm: Alarm) {
        if (Right.ACKNOWLEDGE !in rights) return
        asked({ api.acknowledge(it, alarm) }) { notice = Notice.DONE }
    }

    fun orderChain(chain: String, order: ChainOrder) {
        if (Right.ORDER !in rights) return
        asked({ api.orderChain(it, chain, order) }) { notice = Notice.DONE }
    }

    /** [after] reads the warnings again. Ending one needs the same right as giving an order. */
    fun endWarning(node: String, after: () -> Unit) {
        if (Right.ORDER !in rights) return
        asked({ api.endWarning(it, node) }) {
            notice = Notice.ORDER_SENT
            after()
        }
    }

    fun setAlertSwitches(tmc: Boolean, ews: Boolean, operatorStart: Boolean?, after: () -> Unit) {
        if (Right.ALERT_SWITCHES !in rights) return
        asked({ api.setAlertSwitches(it, tmc, ews, operatorStart) }) {
            notice = Notice.DONE
            after()
        }
    }

    fun setSilenceLog(on: Boolean, after: () -> Unit) {
        if (Right.SILENCE_LOG !in rights) return
        asked({ api.setSilenceLog(it, on) }) {
            notice = Notice.DONE
            after()
        }
    }

    /** Only from the confirmation of the RDS editor, with settings that passed its checks; the node checks them again. */
    fun sendRds(node: String, settings: String, done: () -> Unit) {
        if (Right.ORDER !in rights || !isNodeId(node)) return
        asked({ api.sendRds(it, node, settings) }) {
            notice = Notice.ORDER_SENT
            done()
        }
    }

    /**
     * Starts a test or an alarm with the settings of the editor, after the box and the question of the screen. Administrators and
     * technicians; operators only when the server allows it. The server decides again.
     */
    fun startRdsWarning(node: String, settings: String, test: Boolean, operatorStart: Boolean, done: () -> Unit) {
        if (!mayStartWarning(operatorStart) || !isNodeId(node)) return
        asked({ api.sendRds(it, node, withAlarm(settings, test), true) }) {
            notice = Notice.ORDER_SENT
            done()
        }
    }

    fun mayStartWarning(operatorStart: Boolean): Boolean =
        Right.ORDER in rights && (Right.RDS_LIVE in rights || (operatorStart && session?.role == "operator"))

    fun readRdsLive(node: String, done: (String) -> Unit) {
        if (Right.RDS_LIVE !in rights || !isNodeId(node)) return
        asked({ api.rdsLive(it, node) }, done)
    }

    fun saveRdsLive(node: String, programme: String, done: (String) -> Unit) {
        if (Right.RDS_LIVE !in rights || !isNodeId(node)) return
        asked({ api.saveRdsLive(it, node, programme) }) {
            notice = Notice.DONE
            done(it)
        }
    }

    fun previewRdsLive(programme: String, atMs: Long, done: (String) -> Unit) {
        if (Right.RDS_LIVE !in rights) return
        asked({ api.previewRdsLive(it, programme, atMs) }, done)
    }

    fun testRdsSource(source: String, settings: String, done: (String) -> Unit) {
        if (Right.RDS_LIVE !in rights) return
        asked({ api.testRdsSource(it, source, settings) }, done)
    }

    /** [allowStart] is the switch of the orders screen: without it an order that switches RF on is never sent. */
    fun order(node: String, kind: OrderKind, allowStart: Boolean) {
        if (Right.ORDER !in rights || (kind.startsRf && !allowStart)) return
        if (kind !in ordersFor(session?.role.orEmpty())) return
        asked({ api.order(it, node, kind) }) { refreshOrders(Notice.ORDER_SENT) }
    }

    fun refreshOrders(after: Notice? = null) {
        if (Right.ORDER !in rights) return
        asked({ api.orders(it) }) {
            orders = it
            notice = after
        }
    }

    private fun noticeOf(reason: Lost): Notice = when (reason) {
        Lost.UNREACHABLE -> Notice.UNREACHABLE
        Lost.CERTIFICATE -> Notice.CERTIFICATE
        Lost.NO_NETWORK -> Notice.NO_NETWORK
        Lost.TOO_LARGE -> Notice.TOO_LARGE
    }
}
