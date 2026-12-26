// NEXUSWAVE-ANDROID - what the person may switch off or on. A section is shown until it is switched off; pairing and the
// search on the network are off until they are switched on.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave.model

import es.electrohobby3d.nexuswave.KeyValueStore

enum class Feature(val factory: Boolean = true) { METERS, HISTORY, EMISSION, QR_PAIRING(false), DISCOVERY(false), RDS_EDITOR }

class AppFeatures(private val store: KeyValueStore) {
    fun on(feature: Feature): Boolean = store.get(key(feature))?.let { it != "0" } ?: feature.factory

    fun set(feature: Feature, on: Boolean) = store.put(key(feature), if (on) "1" else "0")

    private fun key(feature: Feature) = "feature_" + feature.name.lowercase()
}

/** The floor of the level meters and where the amber and red zones begin, in dB relative to full scale. */
const val METER_FLOOR_DB = -60.0
const val METER_AMBER_DB = -18.0
const val METER_RED_DB = -6.0

/** Where a level falls on the bar, 0 at the floor and 1 at full scale; nothing is 0. */
fun meterFill(db: Double?): Float = if (db == null) 0f else ((db - METER_FLOOR_DB) / -METER_FLOOR_DB).coerceIn(0.0, 1.0).toFloat()
