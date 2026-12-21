/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.autoeq

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/*
 * Headphone correction curves from the AutoEq project
 * (https://github.com/jaakkopasanen/AutoEq, MIT License), bundled in
 * assets/autoeq.tsv as one model per line:
 *   name <tab> measured by <tab> type <tab> 10 gains in 0.1 dB
 * The gains are AutoEq's fixed band results at 31 Hz to 16 kHz,
 * which line up with our 10 bands.
 */
data class AutoEqEntry(
    val name: String,
    val source: String,
    val type: String,
    val gains: List<Int>,
)

object AutoEqRepository {

    private const val TAG = "AutoEqRepository"
    private const val ASSET = "autoeq.tsv"

    private val mutex = Mutex()
    private var entries: List<AutoEqEntry>? = null

    suspend fun load(context: Context): List<AutoEqEntry> = mutex.withLock {
        entries ?: withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(ASSET).bufferedReader().useLines { lines ->
                    lines.filter { it.isNotBlank() && !it.startsWith("#") }
                        .mapNotNull(::parse)
                        .toList()
                }
            }.onFailure {
                Log.e(TAG, "Failed to load $ASSET", it)
            }.getOrDefault(emptyList())
        }.also { entries = it }
    }

    private fun parse(line: String): AutoEqEntry? {
        val fields = line.split('\t')
        if (fields.size != 4) return null
        val gains = fields[3].split(',').mapNotNull { it.toIntOrNull() }
        if (gains.size != 10) return null
        return AutoEqEntry(fields[0], fields[1], fields[2], gains)
    }

    fun search(entries: List<AutoEqEntry>, query: String, limit: Int = 100): List<AutoEqEntry> {
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return entries.take(limit)
        return entries.asSequence()
            .filter { entry ->
                val name = entry.name.lowercase()
                words.all { name.contains(it) }
            }
            .take(limit)
            .toList()
    }
}
