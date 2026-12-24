// NEXUSWAVE-ANDROID - tests of the account, the remembered sign-in and the saved servers.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.network.Target
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executor

private class Memory : KeyValueStore {
    val values = mutableMapOf<String, String>()
    override fun get(key: String) = values[key]
    override fun put(key: String, value: String) {
        values[key] = value
    }
    override fun remove(key: String) {
        values.remove(key)
    }
}

/** Not real cryptography: enough to tell that nothing is written without going through the box. */
private class Reversing : SecretBox {
    override fun seal(plain: String) = "sealed:" + plain.reversed()
    override fun open(sealed: String) = if (sealed.startsWith("sealed:")) sealed.removePrefix("sealed:").reversed() else null
}

private val TARGET = Target("https://192.0.2.10:443")

private class Fake(var role: String) : ServerApi {
    var login: Login? = null
    var status = UpdateStatus(true, github = true, upload = true, programs = listOf(Program("server", "0.0.1", false)))
    var answer: Answered<Unit> = Answered.Ok(Unit)
    val asked = mutableListOf<String>()

    override fun rights(role: String) = if (role == "boss" || role == "operator") Right.entries.toSet() else emptySet()
    override fun login(target: Target, user: String, password: String, code: String): Login {
        asked.add("login $code")
        return login ?: Login.Ok(Session(target, "token", user, role, false))
    }
    override fun logout(session: Session) {
        asked.add("logout")
    }
    override fun updates(session: Session): Answered<UpdateStatus> = Answered.Ok(status)
    override fun check(session: Session, component: String): Answered<Checked> {
        asked.add("check $component")
        return Answered.Ok(Checked.UP_TO_DATE)
    }
    override fun install(session: Session, plan: Plan): Answered<Unit> {
        asked.add("install ${plan.id}")
        return answer
    }
    override fun rollback(session: Session, component: String): Answered<Unit> {
        asked.add("rollback $component")
        return answer
    }
    override fun upload(session: Session, upload: Upload) = answer
    override fun backup(session: Session, passphrase: String): Answered<String> = Answered.Ok("{}")
    override fun acknowledge(session: Session, alarm: Alarm): Answered<Unit> {
        asked.add("acknowledge ${alarm.node} ${alarm.code}")
        return answer
    }
    override fun orderChain(session: Session, chain: String, order: ChainOrder): Answered<Unit> {
        asked.add("chain $chain $order")
        return answer
    }
    override fun order(session: Session, node: String, kind: OrderKind): Answered<Unit> {
        asked.add("order $node ${kind.wire}")
        return answer
    }
    override fun orders(session: Session): Answered<List<Sent>> = Answered.Ok(listOf(Sent("tx-1", "identify", "sent", "")))
}

class AccountControllerTest {
    private val store = Memory()
    private val vault = CredentialVault(store, Reversing())
    private val now = Executor { it.run() }

    private fun controller(api: Fake) = AccountController(api, vault, now)

    @Test
    fun aSignInIsRememberedOnlyWhenAskedAndNeverInClear() {
        val account = controller(Fake("boss"))
        account.signIn(TARGET, "maria", "a long password", "123456", false)
        assertTrue(store.values.isEmpty())
        account.signOut()
        account.signIn(TARGET, "maria", "a long password", "123456", true)
        assertTrue(store.values.values.none { "a long password" in it || "123456" in it })
        assertEquals("a long password", account.remembered(TARGET)?.password)
        assertNull(account.remembered(Target("https://192.0.2.99:443")))
    }

    @Test
    fun aRefusedSignInKeepsNothing() {
        val api = Fake("boss")
        api.login = Login.CodeRequired
        val account = controller(api)
        account.signIn(TARGET, "maria", "a long password", "", true)
        assertNull(account.session)
        assertEquals(Notice.CODE_REQUIRED, account.notice)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun whatTheRoleMayNotDoIsNeverAsked() {
        val api = Fake("reader")
        val account = controller(api)
        account.signIn(TARGET, "pedro", "a long password", "", false)
        account.refreshUpdates()
        account.check("server")
        account.rollback("server")
        account.install()
        account.makeBackup("a long passphrase")
        assertEquals(listOf("login "), api.asked)
        assertNull(account.backup)
    }

    @Test
    fun startingATransmissionNeedsTheSwitchOfTheScreen() {
        val api = Fake("boss")
        val account = controller(api)
        account.signIn(TARGET, "maria", "a long password", "", false)
        account.order("tx-1", OrderKind.START, false)
        assertEquals(listOf("login "), api.asked)
        account.order("tx-1", OrderKind.STOP, false)
        assertEquals("order tx-1 transmitter.stop", api.asked.last())
        assertEquals(Notice.ORDER_SENT, account.notice)
        assertEquals(1, account.orders?.size)
        account.order("tx-1", OrderKind.START, true)
        assertEquals("order tx-1 transmitter.start", api.asked.last())
        account.signOut()
        assertNull(account.orders)
    }

    @Test
    fun anOperatorNeverAsksToRestartANode() {
        val api = Fake("operator")
        val account = controller(api)
        account.signIn(TARGET, "luis", "a long password", "", false)
        account.order("tx-1", OrderKind.RESTART, true)
        account.order("tx-1", OrderKind.IDENTIFY, false)
        assertEquals(listOf("login ", "order tx-1 identify"), api.asked)
        assertEquals(OrderKind.entries - OrderKind.RESTART, ordersFor("operator"))
        assertEquals(OrderKind.entries, ordersFor("technician"))
        assertEquals(OrderKind.entries, ordersFor("admin"))
    }

    @Test
    fun withoutARightNothingIsOrderedOrAcknowledged() {
        val api = Fake("reader")
        val account = controller(api)
        val alarm = Alarm("tx-1", "level_silence", Severity.CRITICAL, "", false, "")
        account.acknowledge(alarm)
        account.signIn(TARGET, "pedro", "a long password", "", false)
        account.acknowledge(alarm)
        account.orderChain("program", ChainOrder.Unlock)
        account.order("tx-1", OrderKind.IDENTIFY, true)
        account.refreshOrders()
        assertEquals(listOf("login "), api.asked)
    }

    @Test
    fun installingNeedsAPlanTheServerOffers() {
        val api = Fake("boss")
        val account = controller(api)
        account.signIn(TARGET, "maria", "a long password", "", false)
        account.refreshUpdates()
        account.install()
        account.rollback("server")
        assertEquals(listOf("login "), api.asked)
        api.status = api.status.copy(plan = Plan("p1", "server", "0.0.2", "0.0.1", true))
        account.refreshUpdates()
        account.install()
        assertEquals("install p1", api.asked.last())
        assertEquals(Notice.STARTED, account.notice)
    }

    @Test
    fun anEndedSessionIsForgotten() {
        val api = Fake("boss")
        val account = controller(api)
        account.signIn(TARGET, "maria", "a long password", "", false)
        api.status = api.status.copy(plan = Plan("p1", "server", "0.0.2", "0.0.1", true))
        account.refreshUpdates()
        api.answer = Answered.Expired
        account.install()
        assertNull(account.session)
        assertNull(account.updates)
        assertEquals(Notice.EXPIRED, account.notice)
    }

    @Test
    fun anAnswerAfterSigningOutIsDropped() {
        val waiting = mutableListOf<Runnable>()
        val account = AccountController(Fake("boss"), vault, { waiting.add(it) })
        account.signIn(TARGET, "maria", "a long password", "", false)
        account.drop()
        waiting.forEach { it.run() }
        assertNull(account.session)
    }

    @Test
    fun endingASessionTellsTheWatchToEraseIt() {
        val revoked = mutableListOf<Long>()
        val gateway = object : WatchGateway {
            override fun watches(): List<Watch> = emptyList()
            override fun send(watch: Watch, message: ByteArray) = false
            override fun revoke(at: Long) {
                revoked.add(at)
            }
        }
        val account = controller(Fake("boss"))
        account.watch = HandoffController(gateway, now, { 7L })
        account.drop()
        assertTrue(revoked.isEmpty())
        account.signIn(TARGET, "maria", "a long password", "", false)
        account.signOut()
        assertEquals(listOf(7L), revoked)
    }

    @Test
    fun aBackupNeedsALongPassphrase() {
        val account = controller(Fake("boss"))
        account.signIn(TARGET, "maria", "a long password", "", false)
        account.makeBackup("short")
        assertNull(account.backup)
        account.makeBackup("a long passphrase")
        assertNotNull(account.backup)
        account.signOut()
        assertNull(account.backup)
    }

    @Test
    fun profilesAreKeptAndTheLastOneIsOnlyEmptied() {
        val book = ProfileBook().update(Profile(" Site ", mapOf("address" to "radio.local"))).add().update(Profile("Lab"))
        val read = ProfileBook.decode(book.encode())!!
        assertEquals(book, read)
        assertEquals("Lab", read.current.name)
        assertEquals("Site", read.remove().current.name)
        assertEquals(ProfileBook(), read.remove().remove())
        assertNull(ProfileBook.decode("nonsense"))
        var full = ProfileBook()
        repeat(20) { full = full.add() }
        assertEquals(PROFILES_MAX, full.profiles.size)
    }

    @Test
    fun packageNamesSayWhichProgramTheyAre() {
        assertEquals("server", componentOfPackage("$SYSTEM_PREFIX-server-1.2.3.tgz", SYSTEM_PREFIX))
        assertEquals("studio", componentOfPackage("$SYSTEM_PREFIX-studio-0.0.2.tgz", SYSTEM_PREFIX))
        assertNull(componentOfPackage("other-server-1.2.3.tgz", SYSTEM_PREFIX))
        assertNull(componentOfPackage("$SYSTEM_PREFIX-server-1.2.3.zip", SYSTEM_PREFIX))
    }
}
