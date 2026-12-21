/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.geq.data

import org.json.JSONArray
import org.json.JSONObject

/*
 * Import and export of user presets as JSON:
 * { "version": 1, "presets": [ { "name": "...", "gains": [10 gains in 0.1 dB] } ] }
 */
object PresetTransfer {

    private const val VERSION = 1
    private const val MAX_GAIN = 100

    fun toJson(presets: List<Preset>): String =
        JSONObject().apply {
            put("version", VERSION)
            put("presets", JSONArray().apply {
                presets.forEach { preset ->
                    put(JSONObject().apply {
                        put("name", preset.name)
                        put("gains", JSONArray(preset.bandGains.map { it.gain }))
                    })
                }
            })
        }.toString(2)

    // Returns the presets in the file, or throws if it isn't a preset file
    fun fromJson(json: String, bands: List<Int>): List<Pair<String, List<BandGain>>> {
        val presets = JSONObject(json).getJSONArray("presets")
        return List(presets.length()) { i ->
            val obj = presets.getJSONObject(i)
            val name = obj.getString("name").trim()
            val gains = obj.getJSONArray("gains")
            require(name.isNotEmpty()) { "Preset $i has no name" }
            require(gains.length() == bands.size) { "Preset $name has ${gains.length()} bands" }
            name to List(bands.size) { band ->
                BandGain(
                    band = bands[band],
                    gain = gains.getInt(band).coerceIn(-MAX_GAIN, MAX_GAIN)
                )
            }
        }
    }
}
