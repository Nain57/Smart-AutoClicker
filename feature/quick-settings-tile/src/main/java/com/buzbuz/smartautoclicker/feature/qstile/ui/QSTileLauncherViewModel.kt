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

import android.app.Activity
import android.content.Intent
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.common.permissions.domain.usecase.RequestServicePermissionsUseCase
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject


@HiltViewModel
internal class QSTileLauncherViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val qsTileRepository: QSTileRepository,
    private val requestServicePermissions: RequestServicePermissionsUseCase,
    private val smartRepository: SmartRepository,
    private val dumbRepository: IDumbRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val scenarioId: Long? = savedStateHandle.get<Long>(EXTRA_SCENARIO_ID)?.takeIf { it != -1L }
    private val isSmartScenario: Boolean? = savedStateHandle[EXTRA_IS_SMART_SCENARIO]

    private val _uiState: MutableStateFlow<QSTileLauncherUiState> = MutableStateFlow(
        if (scenarioId == null || isSmartScenario == null) {
            Log.e(TAG, "Invalid start parameter, finish activity")
            QSTileLauncherUiState.Finished
        } else {
            Log.i(TAG, "Start scenario from tile...")
            QSTileLauncherUiState.RequestPermissions
        }
    )
    val uiState: StateFlow<QSTileLauncherUiState> = _uiState.asStateFlow()

    fun startPermissionFlow(activity: ComponentActivity) {
        requestServicePermissions(
            activity = activity,
            isServiceRunning = { qsTileRepository.isAccessibilityServiceStarted() },
            onAllGranted = ::onAllPermissionsGranted,
            onMandatoryDenied = { _uiState.value = QSTileLauncherUiState.Finished },
        )
    }

    fun onMediaProjectionRequested() {
        _uiState.value = QSTileLauncherUiState.WaitingMediaProjection
    }

    fun onMediaProjectionUnavailable() {
        _uiState.value = QSTileLauncherUiState.UnsupportedDevice
    }

    fun onMediaProjectionResult(resultCode: Int, data: Intent?) {
        val id = scenarioId ?: return
        if (resultCode != Activity.RESULT_OK || data == null) {
            _uiState.value = QSTileLauncherUiState.MediaProjectionDenied
            return
        }

        viewModelScope.launch {
            withContext(ioDispatcher) {
                smartRepository.getScenario(id)?.let { scenario ->
                    qsTileRepository.startSmartScenario(resultCode, data, scenario)
                }
            }
            _uiState.value = QSTileLauncherUiState.Finished
        }
    }

    fun onUnsupportedDeviceDialogDismissed() {
        _uiState.value = QSTileLauncherUiState.Finished
    }

    private fun onAllPermissionsGranted() {
        val id = scenarioId ?: return

        if (isSmartScenario == true) {
            Log.i(TAG, "All permissions are granted, request media projection")
            _uiState.value = QSTileLauncherUiState.RequestMediaProjection(
                forceEntireScreen = settingsRepository.isEntireScreenCaptureForced(),
            )
            return
        }

        Log.i(TAG, "All permissions are granted, start scenario")
        viewModelScope.launch {
            withContext(ioDispatcher) {
                dumbRepository.getDumbScenario(id)?.let(qsTileRepository::startDumbScenario)
            }
            _uiState.value = QSTileLauncherUiState.Finished
        }
    }
}

internal const val EXTRA_SCENARIO_ID =
    "com.buzbuz.smartautoclicker.feature.qstile.ui.EXTRA_SCENARIO_ID"
internal const val EXTRA_IS_SMART_SCENARIO =
    "com.buzbuz.smartautoclicker.feature.qstile.ui.EXTRA_IS_SMART_SCENARIO"

private const val TAG = "QSTileLauncherViewModel"
