// NEXUSWAVE-ANDROID - accounts, roles, updates and backup as the application sees them.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.network.Target
import es.electrohobby3d.nexuswave.*
import es.electrohobby3d.nexuswave.network.*

/** What an account may be offered. The server decides again on every request. */
enum class Right {
    SEE_UPDATES, CHECK_UPDATES, INSTALL_UPDATES, BACKUP,

    /** Acknowledge an alarm. */
    ACKNOWLEDGE,

    /** Switch emergency warnings and traffic messages on or off in the server. */
    ALERT_SWITCHES,

    /** Switch the writing down of silences. */
    SILENCE_LOG,

    /** Give orders to nodes and chains, and send RDS settings to a node. */
    ORDER,

    /** Read and change the live texts of the RDS of a node. */
    RDS_LIVE,
}

/** A signed in account. [recoveryLeft] is set when it signed in with a recovery code. Kept in memory only and tied to the server it was given by. */
data class Session(val target: Target, val token: String, val name: String, val role: String, val twoFactor: Boolean, val recoveryLeft: Int? = null)

sealed interface Login {
    data class Ok(val session: Session) : Login

    /** The password was right and the account asks for a one-time code. */
    data object CodeRequired : Login

    data object Refused : Login

    data object TooMany : Login

    /** The server keeps no accounts. */
    data object NoAccounts : Login

    data object Unexpected : Login

    data class None(val reason: Lost) : Login
}

/** The answer to a request of a signed in account. */
sealed interface Answered<out T> {
    data class Ok<T>(val value: T) : Answered<T>

    /** The session is over. */
    data object Expired : Answered<Nothing>

    data object Forbidden : Answered<Nothing>

    /** The server said no, with its own short reason. */
    data class Refused(val reason: String) : Answered<Nothing>

    data class None(val reason: Lost) : Answered<Nothing>
}

data class Program(val id: String, val installed: String?, val canRestore: Boolean)

/** A package the server has checked and would install. */
data class Plan(val id: String, val component: String, val version: String, val current: String?, val installable: Boolean)

/** What the server says about updates. Anything it does not say is off. */
data class UpdateStatus(
    val enabled: Boolean,
    val github: Boolean = false,
    val upload: Boolean = false,
    val busy: Boolean = false,
    val programs: List<Program> = emptyList(),
    val plan: Plan? = null,
    val report: String? = null,
)

enum class Checked { PLAN_READY, UP_TO_DATE }

/** A package and its signature as chosen on the phone. */
class Upload(val component: String, val fileName: String, val signature: String, val length: Long, val stream: () -> java.io.InputStream)

const val PACKAGE_MAX_BYTES = 100L * 1024 * 1024
const val SIGNATURE_MAX_BYTES = 4_096
const val PASSPHRASE_MIN = 12
const val BACKUP_MAX_BYTES = 8 * 1024 * 1024

/** The program a package is for, from its name; null when it is not a package of this system. */
fun componentOfPackage(fileName: String, system: String): String? =
    Regex("^$system-(server|studio)-\\d+\\.\\d+\\.\\d+\\.tgz$").matchEntire(fileName)?.groupValues?.get(1)

interface ServerApi {
    fun rights(role: String): Set<Right>

    fun login(target: Target, user: String, password: String, code: String): Login

    fun logout(session: Session)

    /** Asks whether a kept session is still good, and reads again who it belongs to. */
    fun resume(session: Session): Answered<Session> = Answered.Ok(session)

    fun updates(session: Session): Answered<UpdateStatus>

    fun check(session: Session, component: String): Answered<Checked>

    fun install(session: Session, plan: Plan): Answered<Unit>

    fun rollback(session: Session, component: String): Answered<Unit>

    fun upload(session: Session, upload: Upload): Answered<Unit>

    /** The encrypted file, as text. */
    fun backup(session: Session, passphrase: String): Answered<String>

    fun acknowledge(session: Session, alarm: Alarm): Answered<Unit>

    fun orderChain(session: Session, chain: String, order: ChainOrder): Answered<Unit>

    fun order(session: Session, node: String, kind: OrderKind): Answered<Unit>

    fun orders(session: Session): Answered<List<Sent>>

    /** Sends the node its settings again with the alarm off. A warning is not started by this request. */
    fun endWarning(session: Session, node: String): Answered<Unit> = Answered.Refused("")

    fun setAlertSwitches(session: Session, tmc: Boolean, ews: Boolean, operatorStart: Boolean? = null): Answered<Unit> = Answered.Refused("")

    fun setSilenceLog(session: Session, on: Boolean): Answered<Unit> = Answered.Refused("")

    /** The settings text for one RDS node. [confirm] goes only with an emergency alarm or test that the person has ticked. */
    fun sendRds(session: Session, node: String, settings: String, confirm: Boolean = false): Answered<Unit> = Answered.Refused("")

    /** The live texts of a node, as the server answers them. */
    fun rdsLive(session: Session, node: String): Answered<String> = Answered.Refused("")

    fun saveRdsLive(session: Session, node: String, programme: String): Answered<String> = Answered.Refused("")

    fun previewRdsLive(session: Session, programme: String, atMs: Long): Answered<String> = Answered.Refused("")

    fun testRdsSource(session: Session, source: String, settings: String): Answered<String> = Answered.Refused("")
}
