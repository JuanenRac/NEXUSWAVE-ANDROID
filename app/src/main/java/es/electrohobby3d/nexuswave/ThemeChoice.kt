// NEXUSWAVE-ANDROID - remembers the chosen theme on this phone.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*
import android.content.Context

/** Keeps the name of a theme and nothing else. */
class ThemeChoice(context: Context) {
    private val preferences = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)

    fun load(): String = preferences.getString(KEY, null)?.takeIf(Themes::isChoice) ?: Themes.SYSTEM

    fun save(choice: String) {
        if (Themes.isChoice(choice)) preferences.edit().putString(KEY, choice).apply()
    }

    private companion object {
        const val KEY = "theme"
    }
}
