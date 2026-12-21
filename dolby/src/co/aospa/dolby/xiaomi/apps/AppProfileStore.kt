/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.apps

import android.content.Context

// Maps package names to the dolby profile applied while that app is in the foreground
class AppProfileStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAll(): Map<String, Int> =
        prefs.all.mapNotNull { (pkg, profile) ->
            (profile as? Int)?.let { pkg to it }
        }.toMap()

    fun get(packageName: String): Int? =
        if (prefs.contains(packageName)) prefs.getInt(packageName, 0) else null

    fun set(packageName: String, profile: Int) =
        prefs.edit().putInt(packageName, profile).apply()

    fun remove(packageName: String) =
        prefs.edit().remove(packageName).apply()

    private companion object {
        const val PREFS_NAME = "app_profiles"
    }
}
