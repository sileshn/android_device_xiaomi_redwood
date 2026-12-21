/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.apps

import android.app.ActivityTaskManager
import android.app.TaskStackListener
import android.os.Handler
import android.os.Looper
import android.os.RemoteException
import android.util.Log
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.dlog

/*
 * Reports the package of the focused task whenever the task stack changes.
 * Event driven: the system calls us only when apps are switched, nothing polls.
 */
class AppProfileSwitcher(
    private val onForegroundPackage: (String?) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var lastPackage: String? = null

    private val checkForeground = Runnable {
        val pkg = try {
            ActivityTaskManager.getService().getFocusedRootTaskInfo()
                ?.topActivity?.packageName
        } catch (e: RemoteException) {
            Log.e(TAG, "Failed to get the focused task", e)
            return@Runnable
        }
        if (pkg == lastPackage) return@Runnable
        dlog(TAG, "foreground package: $pkg")
        lastPackage = pkg
        onForegroundPackage(pkg)
    }

    private val taskStackListener = object : TaskStackListener() {
        // Called on a binder thread
        override fun onTaskStackChanged() {
            handler.removeCallbacks(checkForeground)
            handler.post(checkForeground)
        }
    }

    var listening = false
        set(value) {
            if (field == value) return
            try {
                if (value) {
                    ActivityTaskManager.getService().registerTaskStackListener(taskStackListener)
                } else {
                    ActivityTaskManager.getService().unregisterTaskStackListener(taskStackListener)
                }
            } catch (e: RemoteException) {
                Log.e(TAG, "Failed to (un)register task stack listener", e)
                return
            }
            field = value
            dlog(TAG, "listening: $value")
            lastPackage = null
            handler.removeCallbacks(checkForeground)
            if (value) handler.post(checkForeground)
        }

    private companion object {
        const val TAG = "AppProfileSwitcher"
    }
}
