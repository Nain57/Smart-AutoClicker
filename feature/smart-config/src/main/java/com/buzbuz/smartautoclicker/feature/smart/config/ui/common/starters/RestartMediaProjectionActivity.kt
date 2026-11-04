/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.starters

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

import com.buzbuz.smartautoclicker.core.base.lifecycle.ActivityLifecycleTracker
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.ActivityStarterDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.display.recorder.MediaProjectionRequest
import com.buzbuz.smartautoclicker.core.ui.errors.NoMediaProjectionDialog
import com.buzbuz.smartautoclicker.feature.smart.config.R

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class RestartMediaProjectionActivity : AppCompatActivity() {

    companion object {

        fun getStartIntent(context: Context): Intent =
            Intent(context, RestartMediaProjectionActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    private val viewModel: RestartMediaProjectionViewModel by viewModels()

    @Inject lateinit var overlayBackStack: OverlayBackStack
    @Inject lateinit var activityLifecycleTracker: ActivityLifecycleTracker

    /** The result launcher for the projection permission dialog. */
    private val mediaProjectionRequest: MediaProjectionRequest = MediaProjectionRequest()

    private var isUnsupportedDeviceDialogVisible by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            KlickrTheme {
                if (isUnsupportedDeviceDialogVisible) NoMediaProjectionDialog(onDismissed = ::finishActivity)
            }
        }

        val forceEntireScreen = viewModel.isEntireScreenCaptureForced()
        logEvent("projection requested forceEntireScreen=$forceEntireScreen")

        mediaProjectionRequest.registerForActivityResult(this)
        mediaProjectionRequest.showMediaProjectionWarning(
            context = this,
            forceEntireScreen = forceEntireScreen,
            onSuccess = { resultCode, data -> restartScreenRecord(resultCode, data) },
            onFailure = { showProjectionDeniedToast() },
            onError = { showUnsupportedDeviceDialog() },
        )
    }

    // "Can't start activity that is not stopped" platform crashes happen while this activity waits for the projection
    // result. Those events help to understand what moves the activity to the background in the meantime: a system
    // projection screen on top of the task means the system hid it, this activity on top means the user left.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        logEvent("new intent")
    }

    override fun onStop() {
        super.onStop()
        if (!isFinishing) logEvent("stopped with task top=${getTaskTopActivityName()}")
    }

    // TaskInfo.taskId is API 29+, and getTaskInfo throws if the task is removed while iterating.
    private fun getTaskTopActivityName(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null

        return runCatching {
            getSystemService(ActivityManager::class.java)?.appTasks
                ?.firstNotNullOfOrNull { appTask -> appTask.taskInfo?.takeIf { it.taskId == taskId } }
                ?.topActivity?.shortClassName
        }.getOrNull()
    }

    private fun logEvent(event: String) {
        activityLifecycleTracker.onCustomEvent(this, event)
    }

    private fun finishActivity() {
        // Nothing is popped if the user already went back with the menu
        overlayBackStack.popUpTo(inclusive = true) { it is ActivityStarterDestination }
        finish()
    }

    private fun restartScreenRecord(resultCode: Int, data: Intent) {
        Log.i(TAG, "Media projection permission granted, restart recording")
        logEvent("projection granted")
        viewModel.restartScreenRecord(resultCode, data)
        finishActivity()
    }

    private fun showProjectionDeniedToast() {
        Log.i(TAG, "Media projection permission rejected")
        logEvent("projection denied")
        Toast.makeText(this, R.string.toast_denied_screen_sharing_permission, Toast.LENGTH_SHORT).show()
        finishActivity()
    }

    private fun showUnsupportedDeviceDialog() {
        logEvent("projection unsupported")
        isUnsupportedDeviceDialogVisible = true
    }
}

private const val TAG = "RequestMediaProjectionActivity"