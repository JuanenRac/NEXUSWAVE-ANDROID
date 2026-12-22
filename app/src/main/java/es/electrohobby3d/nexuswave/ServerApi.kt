// NEXUSWAVE-ANDROID - the accounts, updates and backup of NEXUSWAVE-SERVER. Nothing here touches the radio.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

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
        "technician" -> setOf(Right.SEE_UPDATES, Right.CHECK_UPDATES)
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
