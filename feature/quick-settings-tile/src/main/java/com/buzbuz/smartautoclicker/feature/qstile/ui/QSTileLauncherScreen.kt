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
package com.buzbuz.smartautoclicker.feature.qstile.ui

import android.widget.Toast

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.buzbuz.smartautoclicker.core.display.recorder.launchScreenCapture
import com.buzbuz.smartautoclicker.core.ui.R as UiR
import com.buzbuz.smartautoclicker.core.ui.errors.NoMediaProjectionDialog

/**
 * Starts the scenario of the Quick Settings tile: requests the missing permissions and the screen capture, if needed.
 * There is no content, only the permission screens and dialogs, displayed over the translucent activity.
 *
 * @param onScenarioStarted closes the launcher and the other activities of the application, once the scenario is
 * started.
 * @param onFinished closes the launcher, when the scenario can't be started.
 */
@Composable
internal fun QSTileLauncherScreen(
    onScenarioStarted: () -> Unit,
    onFinished: () -> Unit,
    viewModel: QSTileLauncherViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? ComponentActivity
    val context = LocalContext.current
    val currentOnScenarioStarted by rememberUpdatedState(onScenarioStarted)
    val currentOnFinished by rememberUpdatedState(onFinished)

    val projectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        result -> viewModel.onMediaProjectionResult(result.resultCode, result.data)
    }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            QSTileLauncherUiState.RequestPermissions ->
                if (activity != null) viewModel.startPermissionFlow(activity)
                else currentOnFinished()

            is QSTileLauncherUiState.RequestMediaProjection ->
                if (projectionLauncher.launchScreenCapture(context, state.forceEntireScreen)) {
                    viewModel.onMediaProjectionRequested()
                } else {
                    viewModel.onMediaProjectionUnavailable()
                }

            QSTileLauncherUiState.MediaProjectionDenied -> {
                Toast.makeText(context, UiR.string.toast_denied_screen_sharing_permission, Toast.LENGTH_SHORT).show()
                currentOnFinished()
            }

            QSTileLauncherUiState.ScenarioStarted -> currentOnScenarioStarted()
            QSTileLauncherUiState.Finished -> currentOnFinished()

            QSTileLauncherUiState.WaitingMediaProjection,
            QSTileLauncherUiState.UnsupportedDevice -> Unit
        }
    }

    if (uiState == QSTileLauncherUiState.UnsupportedDevice) {
        NoMediaProjectionDialog(onDismissed = viewModel::onUnsupportedDeviceDialogDismissed)
    }
}
