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
package com.buzbuz.smartautoclicker.feature.qstile.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels

import com.buzbuz.smartautoclicker.core.base.lifecycle.ActivityLifecycleTracker
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.permissions.ui.PermissionDialogHost
import com.buzbuz.smartautoclicker.core.display.recorder.ScreenCaptureRequest

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class QSTileLauncherActivity : ComponentActivity() {

    @Inject lateinit var activityLifecycleTracker: ActivityLifecycleTracker

    private val viewModel: QSTileLauncherViewModel by viewModels()

    private val screenCaptureRequest: ScreenCaptureRequest = ScreenCaptureRequest(this) { resultCode, data ->
        viewModel.onMediaProjectionResult(resultCode, data)
    }

    companion object {

        internal fun getStartIntent(context: Context, slot: Int): Intent =
            Intent(context, QSTileLauncherActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_TILE_SLOT, slot)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            KlickrTheme {
                QSTileLauncherScreen(
                    onScenarioStarted = ::onScenarioStarted,
                    onFinished = ::finish,
                    launchScreenCapture = screenCaptureRequest::launch,
                    viewModel = viewModel,
                )
                PermissionDialogHost()
            }
        }
    }

    /** The scenario would play over the application screens otherwise. */
    private fun onScenarioStarted() {
        activityLifecycleTracker.finishActivities(except = this)
        finish()
    }
}
