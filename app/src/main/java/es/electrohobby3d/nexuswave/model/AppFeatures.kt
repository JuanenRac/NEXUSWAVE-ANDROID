// NEXUSWAVE-ANDROID - the sections of the application the person may switch off. Each is shown until it is switched off.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.KeyValueStore

enum class Feature { METERS, HISTORY, EMISSION }

class AppFeatures(private val store: KeyValueStore) {
    fun on(feature: Feature): Boolean = store.get(key(feature)) != "0"

    fun set(feature: Feature, on: Boolean) = store.put(key(feature), if (on) "1" else "0")

    private fun key(feature: Feature) = "feature_" + feature.name.lowercase()
}

/** The floor of the level meters and where the amber and red zones begin, in dB relative to full scale. */
const val METER_FLOOR_DB = -60.0
const val METER_AMBER_DB = -18.0
const val METER_RED_DB = -6.0

/** Where a level falls on the bar, 0 at the floor and 1 at full scale; nothing is 0. */
fun meterFill(db: Double?): Float = if (db == null) 0f else ((db - METER_FLOOR_DB) / -METER_FLOOR_DB).coerceIn(0.0, 1.0).toFloat()
