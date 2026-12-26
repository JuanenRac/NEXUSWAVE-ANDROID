// NEXUSWAVE-ANDROID - the profiles of the RDS editor, each person's choice and the saved station settings. No Android here.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
//
// A profile only chooses what is shown. What a lower profile hides is kept, saved and sent; who may send is a permission.

package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.KeyValueStore
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** "rds2" shows what "complete" shows and the RDS2 part, which the other four hide. It switches nothing on. */
enum class RdsProfile(val wire: String) { BASIC("basic"), INTERMEDIATE("intermediate"), ADVANCED("advanced"), COMPLETE("complete"), RDS2("rds2") }

fun RdsProfile.shows(needed: RdsProfile): Boolean = ordinal >= needed.ordinal

/** The additional carriers of RDS2, in kHz; shown, never switched on. */
val RDS2_CARRIERS_KHZ = listOf("66.5", "71.25", "76")

private val BASIC_KEYS = setOf("pi", "ps", "ps_mode", "radiotext", "pty", "tp", "ta")
private val INTERMEDIATE_KEYS = setOf("af", "clock", "clock_offset", "music", "scroll_text", "scroll_step", "scroll_repeat")

fun profileOf(key: String): RdsProfile = when {
    key in BASIC_KEYS -> RdsProfile.BASIC
    key in INTERMEDIATE_KEYS -> RdsProfile.INTERMEDIATE
    key.startsWith("uecp") -> RdsProfile.COMPLETE
    else -> RdsProfile.ADVANCED
}

/** How many settings that are in use are not shown with this profile. */
fun hiddenInUse(form: RdsForm, chosen: RdsProfile): Int =
    RDS_DEFAULTS.count { (key, factory) -> !chosen.shows(profileOf(key)) && form[key] != factory } +
        (if (chosen.shows(RdsProfile.ADVANCED)) 0 else form.networks.size + form.slots.size) +
        (if (chosen.shows(RdsProfile.COMPLETE)) 0 else form.freeGroups.size + form.oda.size)

/** A saved station: its name and the text form of its settings. */
data class RdsPreset(val name: String, val settings: String)

const val MAX_PRESETS = 32

/** The choices of each user, on this phone. Without a store they last as long as the application. */
class RdsChoices(private val store: KeyValueStore?) {
    private val memory = mutableMapOf<String, String>()

    private fun read(key: String): String? = store?.get(key) ?: memory[key]

    private fun write(key: String, value: String) {
        memory[key] = value
        store?.put(key, value)
    }

    fun profile(user: String): RdsProfile = read("rds_profile_$user").let { kept -> RdsProfile.entries.firstOrNull { it.wire == kept } ?: RdsProfile.BASIC }

    fun setProfile(user: String, profile: RdsProfile) = write("rds_profile_$user", profile.wire)

    fun presets(user: String): List<RdsPreset> = try {
        val list = JSONArray(read("rds_presets_$user") ?: "[]")
        (0 until minOf(list.length(), MAX_PRESETS)).mapNotNull { index ->
            list.optJSONObject(index)?.let { entry -> RdsPreset(entry.getString("name"), entry.getString("settings")) }
        }
    } catch (_: JSONException) {
        emptyList()
    }

    private fun keep(user: String, list: List<RdsPreset>): List<RdsPreset> {
        val json = JSONArray()
        list.forEach { json.put(JSONObject().put("name", it.name).put("settings", it.settings)) }
        write("rds_presets_$user", json.toString())
        return list
    }

    /** Saves under a name, replacing the preset of that name. The newest goes last; the oldest goes when there is no room. */
    fun save(user: String, preset: RdsPreset): List<RdsPreset> = keep(user, (presets(user).filter { it.name != preset.name } + preset).takeLast(MAX_PRESETS))

    fun remove(user: String, name: String): List<RdsPreset> = keep(user, presets(user).filter { it.name != name })
}
