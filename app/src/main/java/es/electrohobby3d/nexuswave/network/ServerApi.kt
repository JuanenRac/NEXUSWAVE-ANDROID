// NEXUSWAVE-ANDROID - the requests of a signed in account to NEXUSWAVE-SERVER. Only an order to start a transmitter switches RF on.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.network

import es.electrohobby3d.nexuswave.*
import es.electrohobby3d.nexuswave.model.*
import org.json.JSONException
import org.json.JSONObject
import java.util.Base64

const val SYSTEM_PREFIX = "nexuswave"

fun roleText(role: String): Int = when (role) {
    "admin" -> R.string.role_admin
    "technician" -> R.string.role_technician
    "operator" -> R.string.role_operator
    "observer" -> R.string.role_observer
    else -> R.string.role_unknown
}

private const val UPDATE = "/api/v1/update"
private const val RDS_LIVE_LIMIT = 262_144
private const val DOWNLOAD_MS = 180_000

private fun json(text: String): JSONObject? = try {
    JSONObject(text)
} catch (_: JSONException) {
    null
}

private fun JSONObject.text(name: String): String? = if (isNull(name)) null else optString(name).ifEmpty { null }

private fun reasonOf(body: String): String = json(body)?.text("error").orEmpty()

internal fun statusOf(data: JSONObject): UpdateStatus {
    if (!data.optBoolean("enabled")) return UpdateStatus(false)
    val keyed = data.optBoolean("keyConfigured")
    val sources = data.optJSONObject("sources")
    val components = data.optJSONObject("components")
    val programs = components?.keys()?.asSequence()?.sorted()?.map { id ->
        val entry = components.optJSONObject(id)
        val installed = entry?.text("installed")
        val previous = entry?.text("previous")
        Program(id, installed, previous != null && previous != installed)
    }?.toList().orEmpty()
    val plan = data.optJSONObject("plan")?.let {
        Plan(it.optString("id"), it.optString("component"), it.optString("version"), it.text("current"), true)
    }
    val job = data.optJSONObject("job")
    val last = job ?: data.optJSONArray("history")?.optJSONObject(0)
    val report = last?.let { entry ->
        val names = if (job != null) listOf("kind", "component", "version", "state", "error") else listOf("kind", "component", "to", "result", "error")
        names.mapNotNull { entry.text(it) }.joinToString(" ")
    }
    return UpdateStatus(
        enabled = true,
        github = keyed && sources?.optBoolean("github") == true,
        upload = keyed && sources?.optBoolean("package") == true,
        busy = job?.optString("state") == "running",
        programs = programs,
        plan = plan,
        report = report,
    )
}

class NexuswaveApi(private val http: Http) : ServerApi {
    override fun rights(role: String): Set<Right> = when (role) {
        "admin" -> Right.entries.toSet()
        "technician" -> setOf(Right.SEE_UPDATES, Right.CHECK_UPDATES, Right.ACKNOWLEDGE, Right.ORDER, Right.SILENCE_LOG, Right.RDS_LIVE)
        "operator" -> setOf(Right.ACKNOWLEDGE, Right.ORDER)
        else -> emptySet()
    }

    override fun login(target: Target, user: String, password: String, code: String): Login {
        val body = JSONObject().put("name", user).put("password", password)
        if (code.isNotEmpty()) body.put("code", code)
        val reply = http.send(target, "POST", "/api/v1/login", payload = Payload.json(body.toString()))
        if (reply is Reply.None) return Login.None(reply.reason)
        val got = reply as Reply.Got
        if (got.status == 429) return Login.TooMany
        if (got.status == 503) return Login.NoAccounts
        if (got.status == 401) return if (reasonOf(got.body) == "code_required") Login.CodeRequired else Login.Refused
        val data = json(got.body)
        if (got.status != 200 || data == null) return Login.Unexpected
        val token = data.text("token") ?: return Login.Unexpected
        val left = if (data.has("recovery_codes_left")) data.optInt("recovery_codes_left") else null
        return Login.Ok(Session(target, token, data.optString("name"), data.optString("role"), data.optBoolean("totp"), left))
    }

    override fun resume(session: Session): Answered<Session> =
        call(session, "GET", "/api/v1/me") {
            session.copy(name = it.optString("name"), role = it.optString("role"), twoFactor = it.optBoolean("totp"))
        }

    override fun logout(session: Session) {
        http.send(session.target, "POST", "/api/v1/logout", session.token, Payload.json("{}"))
    }

    override fun updates(session: Session): Answered<UpdateStatus> = call(session, "GET", UPDATE, read = ::statusOf)

    override fun check(session: Session, component: String): Answered<Checked> =
        call(session, "POST", "$UPDATE/check", Payload.json(JSONObject().put("component", component).toString()), readMs = DOWNLOAD_MS) {
            if (it.optBoolean("upToDate")) Checked.UP_TO_DATE else Checked.PLAN_READY
        }

    override fun install(session: Session, plan: Plan): Answered<Unit> =
        call(session, "POST", "$UPDATE/apply", Payload.json(JSONObject().put("plan", plan.id).put("confirm", plan.component).toString())) {}

    override fun rollback(session: Session, component: String): Answered<Unit> =
        call(session, "POST", "$UPDATE/rollback", Payload.json(JSONObject().put("component", component).put("confirm", component).toString())) {}

    override fun upload(session: Session, upload: Upload): Answered<Unit> = call(
        session, "POST", "$UPDATE/package?component=${upload.component}", Payload("application/octet-stream", upload.length, upload.stream),
        mapOf("x-nexuswave-signature" to Base64.getEncoder().encodeToString(upload.signature.toByteArray())), DOWNLOAD_MS,
    ) {}

    override fun backup(session: Session, passphrase: String): Answered<String> =
        call(session, "POST", "/api/v1/backup", Payload.json(JSONObject().put("passphrase", passphrase).toString()), limit = BACKUP_MAX_BYTES) { it.toString() }

    override fun acknowledge(session: Session, alarm: Alarm): Answered<Unit> =
        call(session, "POST", "/api/v1/alarms/acknowledge", Payload.json(JSONObject().put("node_id", alarm.node).put("code", alarm.code).toString())) {}

    // The identifiers come from the answers of the server and have been checked to be plain path segments.
    override fun orderChain(session: Session, chain: String, order: ChainOrder): Answered<Unit> {
        val (action, body) = when (order) {
            is ChainOrder.Select -> "override" to JSONObject().put("leg", order.leg.wire)
            ChainOrder.Release -> "release" to JSONObject()
            ChainOrder.Unlock -> "unlock" to JSONObject()
        }
        return call(session, "POST", "/api/v1/redundancy/$chain/$action", Payload.json(body.toString())) {}
    }

    override fun order(session: Session, node: String, kind: OrderKind): Answered<Unit> {
        val body = JSONObject().put("name", kind.wire)
        if (kind.startsRf) body.put("confirm", true)
        return call(session, "POST", "/api/v1/nodes/$node/commands", Payload.json(body.toString())) {}
    }

    override fun orders(session: Session): Answered<List<Sent>> =
        call(session, "GET", "/api/v1/commands", limit = 262_144) { commandsOf(it.toString()).orEmpty() }

    override fun endWarning(session: Session, node: String): Answered<Unit> =
        call(session, "POST", "/api/v1/nodes/$node/rds-warning/end", Payload.json("{}")) {}

    override fun setAlertSwitches(session: Session, tmc: Boolean, ews: Boolean, operatorStart: Boolean?): Answered<Unit> {
        val body = JSONObject().put("tmc", tmc).put("ews", ews)
        if (operatorStart != null) body.put("operator_start", operatorStart)
        return call(session, "PUT", "/api/v1/rds-alerts", Payload.json(body.toString())) {}
    }

    override fun setSilenceLog(session: Session, on: Boolean): Answered<Unit> =
        call(session, "PUT", "/api/v1/emission/settings", Payload.json(JSONObject().put("silence_log", on).toString())) {}

    override fun sendRds(session: Session, node: String, settings: String, confirm: Boolean): Answered<Unit> {
        val body = JSONObject().put("settings", settings)
        if (confirm) body.put("confirm", true)
        return call(session, "POST", "/api/v1/nodes/$node/rds", Payload.json(body.toString())) {}
    }

    override fun rdsLive(session: Session, node: String): Answered<String> =
        call(session, "GET", "/api/v1/nodes/$node/rds-live", limit = RDS_LIVE_LIMIT) { it.toString() }

    override fun saveRdsLive(session: Session, node: String, programme: String): Answered<String> =
        call(session, "PUT", "/api/v1/nodes/$node/rds-live", Payload.json(programme), limit = RDS_LIVE_LIMIT) { it.toString() }

    override fun previewRdsLive(session: Session, programme: String, atMs: Long): Answered<String> = call(
        session, "POST", "/api/v1/rds-live/preview", Payload.json(JSONObject().put("at_ms", atMs).put("programme", JSONObject(programme)).toString()),
    ) { it.toString() }

    override fun testRdsSource(session: Session, source: String, settings: String): Answered<String> = call(
        session, "POST", "/api/v1/rds-sources/test", Payload.json(JSONObject().put("source", JSONObject(source)).put("settings", settings).toString()),
        readMs = 60_000,
    ) { it.toString() }

    private fun <T> call(
        session: Session,
        method: String,
        route: String,
        payload: Payload? = null,
        headers: Map<String, String> = emptyMap(),
        readMs: Int = 30_000,
        limit: Int = 65_536,
        read: (JSONObject) -> T,
    ): Answered<T> = when (val reply = http.send(session.target, method, route, session.token, payload, headers, limit, readMs)) {
        is Reply.None -> Answered.None(reply.reason)
        is Reply.Got -> when {
            reply.status == 401 -> Answered.Expired
            reply.status == 403 && reasonOf(reply.body) == "forbidden" -> Answered.Forbidden
            reply.status !in 200..299 -> Answered.Refused(reasonOf(reply.body))
            else -> json(reply.body)?.let { Answered.Ok(read(it)) } ?: Answered.Refused("")
        }
    }
}
