// NEXUSWAVE-ANDROID - title and action of an alarm code. alarm_codes.json is a copy of the one of NEXUSWAVE-CORE: change it there.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.*
import es.electrohobby3d.nexuswave.network.*
import org.json.JSONObject

data class AlarmText(val title: String, val action: String)

object AlarmCatalogue {
    private val catalogue: JSONObject by lazy {
        val stream = requireNotNull(AlarmCatalogue::class.java.getResourceAsStream("/alarm_codes.json"))
        JSONObject(stream.use { it.readBytes().toString(Charsets.UTF_8) })
    }

    val codes: List<String> get() = catalogue.keys().asSequence().toList()

    /** A code that is not in the catalogue is shown as it is, with no action. */
    fun text(code: String, language: String): AlarmText {
        val texts = catalogue.optJSONObject(code)?.optJSONObject("text")
        val entry = texts?.optJSONObject(language) ?: texts?.optJSONObject("en") ?: return AlarmText(code, "")
        return AlarmText(entry.optString("title"), entry.optString("action"))
    }
}
