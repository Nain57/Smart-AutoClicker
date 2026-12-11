/*
 * Copyright (C) 2026 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.core.display.recorder

import android.app.Activity
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

import com.buzbuz.smartautoclicker.core.base.extensions.logCrashBreadcrumb

/**
 * Shows the system screen capture permission screen for [activity], and gives its result to [onResult].
 *
 * Avoids the platform crash "Can't start activity that is not stopped". When an app goes over the permission screen,
 * [activity] is stopped. Once the user comes back, it is started but not resumed, visible behind the translucent
 * permission screen. If the user then shares a single app, the system sends the result with a request to start the
 * already started activity, and the application crashes. In that state, the permission screen is closed and shown
 * again once [activity] is resumed, at most once per [launch].
 *
 * Must be created before [activity] is started, typically in its onCreate. [onResult] is also called for a result
 * delivered to a recreated activity.
 */
class ScreenCaptureRequest(
    private val activity: ComponentActivity,
    private val onResult: (resultCode: Int, data: Intent?) -> Unit,
) {

    private val launcher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult(), ::onLauncherResult)

    private val handler: Handler = Handler(Looper.getMainLooper())
    private val closePermissionScreenIfNotResumed: Runnable = Runnable { closePermissionScreenIfNotResumed() }

    private var forceEntireScreen: Boolean = false
    private var isWaitingResult: Boolean = false
    private var wasStoppedWhileWaiting: Boolean = false
    private var isRequestAgainAllowed: Boolean = false
    private var isClosingPermissionScreen: Boolean = false
    private var isRequestAgainOnResume: Boolean = false

    init {
        activity.lifecycle.addObserver(LifecycleEventObserver { _, event -> onLifecycleEvent(event) })
    }

    /**
     * Show the screen capture permission screen.
     *
     * @param forceEntireScreen true to prevent the user from selecting a single app to share, when supported.
     * @return false if the permission screen can't be displayed. There is no way to use the screen capture then.
     */
    fun launch(forceEntireScreen: Boolean): Boolean {
        this.forceEntireScreen = forceEntireScreen
        wasStoppedWhileWaiting = false
        isRequestAgainAllowed = true
        return launchPermissionScreen()
    }

    private fun launchPermissionScreen(): Boolean {
        isWaitingResult = launcher.launchScreenCapture(activity, forceEntireScreen)
        return isWaitingResult
    }

    private fun onLifecycleEvent(event: Lifecycle.Event) {
        when (event) {
            // A start followed by a resume is dispatched in the same main thread message: check once it is handled.
            Lifecycle.Event.ON_START -> if (wasStoppedWhileWaiting) {
                wasStoppedWhileWaiting = false
                handler.post(closePermissionScreenIfNotResumed)
            }

            Lifecycle.Event.ON_RESUME -> {
                handler.removeCallbacks(closePermissionScreenIfNotResumed)
                if (isRequestAgainOnResume) {
                    isRequestAgainOnResume = false
                    requestAgain()
                }
            }

            Lifecycle.Event.ON_STOP -> {
                handler.removeCallbacks(closePermissionScreenIfNotResumed)
                if (isWaitingResult) wasStoppedWhileWaiting = true
            }

            Lifecycle.Event.ON_DESTROY -> handler.removeCallbacks(closePermissionScreenIfNotResumed)
            else -> Unit
        }
    }

    private fun closePermissionScreenIfNotResumed() {
        if (!isWaitingResult || !isRequestAgainAllowed) return
        if (activity.lifecycle.currentState != Lifecycle.State.STARTED) return

        Log.w(TAG, "Started behind the screen capture permission screen, close it and show it again once resumed")
        logCrashBreadcrumb("Screen capture permission screen closed: ${activity.javaClass.simpleName} not resumed")
        isRequestAgainAllowed = false
        isClosingPermissionScreen = true

        // Closes the activities over this one in its task, the permission screens, and resumes this one.
        try {
            activity.startActivity(
                Intent(activity, activity.javaClass)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        } catch (ex: Exception) {
            Log.e(TAG, "Can't close the screen capture permission screen", ex)
            isClosingPermissionScreen = false
        }
    }

    private fun onLauncherResult(result: ActivityResult) {
        isWaitingResult = false

        if (isClosingPermissionScreen) {
            isClosingPermissionScreen = false
            if (result.resultCode == Activity.RESULT_CANCELED) {
                if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) requestAgain()
                else isRequestAgainOnResume = true
                return
            }
        }

        onResult(result.resultCode, result.data)
    }

    private fun requestAgain() {
        if (!launchPermissionScreen()) onResult(Activity.RESULT_CANCELED, null)
    }
}

private const val TAG = "ScreenCaptureRequest"
