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
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.ScenarioStartOptions
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.common.permissions.domain.usecase.RequestServicePermissionsUseCase
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding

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

    private val slot: Int? = savedStateHandle.get<Int>(EXTRA_TILE_SLOT)?.takeIf { it > 0 }

    private val _uiState: MutableStateFlow<QSTileLauncherUiState> = MutableStateFlow(
        if (slot == null) {
            Log.e(TAG, "Invalid start parameter, finish activity")
            QSTileLauncherUiState.Finished
        } else {
            Log.i(TAG, "Start scenario from tile $slot...")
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
        if (resultCode != Activity.RESULT_OK || data == null) {
            _uiState.value = QSTileLauncherUiState.MediaProjectionDenied
            return
        }

        viewModelScope.launch {
            val isStarted = withContext(ioDispatcher) {
                val binding = getTileBinding()?.takeIf { it.isSmart } ?: return@withContext false
                val scenario = smartRepository.getScenario(binding.scenarioId) ?: return@withContext false
                qsTileRepository.startSmartScenario(resultCode, data, scenario, binding.toStartOptions())
                true
            }
            _uiState.value = if (isStarted) QSTileLauncherUiState.ScenarioStarted else QSTileLauncherUiState.Finished
        }
    }

    fun onUnsupportedDeviceDialogDismissed() {
        _uiState.value = QSTileLauncherUiState.Finished
    }

    private fun onAllPermissionsGranted() {
        viewModelScope.launch {
            val binding = withContext(ioDispatcher) { getTileBinding() }
            if (binding == null) {
                Log.e(TAG, "Tile $slot is not bound, finish activity")
                _uiState.value = QSTileLauncherUiState.Finished
                return@launch
            }

            if (binding.isSmart) {
                Log.i(TAG, "All permissions are granted, request media projection")
                _uiState.value = QSTileLauncherUiState.RequestMediaProjection(
                    forceEntireScreen = settingsRepository.isEntireScreenCaptureForced(),
                )
                return@launch
            }

            Log.i(TAG, "All permissions are granted, start scenario")
            val isStarted = withContext(ioDispatcher) {
                val scenario = dumbRepository.getDumbScenario(binding.scenarioId) ?: return@withContext false
                qsTileRepository.startDumbScenario(scenario, binding.toStartOptions())
                true
            }
            _uiState.value = if (isStarted) QSTileLauncherUiState.ScenarioStarted else QSTileLauncherUiState.Finished
        }
    }

    /** Read on each step: the binding may have changed since the tile was clicked. */
    private suspend fun getTileBinding(): TileBinding? =
        slot?.let { qsTileRepository.getTileBinding(it) }

    private fun TileBinding.toStartOptions(): ScenarioStartOptions =
        ScenarioStartOptions(autoStart = autoStart, hideOverlay = autoStart && hideOverlay)
}

internal const val EXTRA_TILE_SLOT =
    "com.buzbuz.smartautoclicker.feature.qstile.ui.EXTRA_TILE_SLOT"

private const val TAG = "QSTileLauncherViewModel"
