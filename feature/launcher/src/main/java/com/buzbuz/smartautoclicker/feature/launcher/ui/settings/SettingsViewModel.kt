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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings

import android.app.Activity
import android.os.Build

import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.workarounds.isImpactedByInputBlock
import com.buzbuz.smartautoclicker.core.common.quality.domain.QualityRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserBillingState
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermissionsUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val qualityRepository: QualityRepository,
    private val revenueRepository: IRevenueRepository,
    private val settingsRepository: SettingsRepository,
    private val servicePermissions: ServicePermissionsUseCase,
    appVersionProvider: AppVersionProvider,
) : ViewModel() {

    private val appVersion: String = appVersionProvider.getAppVersion()

    private val missingPermissionsCount: MutableStateFlow<Int> =
        MutableStateFlow(countMissingPermissions())

    private val switches: Flow<List<SettingsUiState.Switch>> =
        combine(
            SettingsSwitch.entries
                .filter { switch -> switch.isAvailable() }
                .map { switch -> switch.checkedFlow().map { checked -> SettingsUiState.Switch(switch, checked) } }
        ) { switches -> switches.toList() }

    /** Null until the settings are loaded. */
    val uiState: StateFlow<SettingsUiState?> =
        combine(
            switches,
            revenueRepository.isPrivacySettingRequired,
            revenueRepository.userBillingState,
            missingPermissionsCount,
        ) { switchItems, isPrivacySettingRequired, billingState, missingPermissions ->
            SettingsUiState(
                switches = switchItems,
                showPrivacySettings = isPrivacySettingRequired,
                showRemoveAds = billingState != UserBillingState.PURCHASED,
                missingPermissionsCount = missingPermissions,
                appVersion = appVersion,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun toggle(switch: SettingsSwitch) {
        when (switch) {
            SettingsSwitch.SCENARIO_FILTERS_UI -> settingsRepository.toggleFilterScenarioUi()
            SettingsSwitch.FORCE_ENTIRE_SCREEN -> settingsRepository.toggleForceEntireScreenCapture()
            SettingsSwitch.SHOW_ON_LOCK_SCREEN -> settingsRepository.toggleShowOnLockScreenFlow()
            SettingsSwitch.LEGACY_ACTION_UI -> settingsRepository.toggleLegacyActionUi()
            SettingsSwitch.LEGACY_NOTIFICATION_UI -> settingsRepository.toggleLegacyNotificationUi()
            SettingsSwitch.INPUT_BLOCK_WORKAROUND -> settingsRepository.toggleInputBlockWorkaround()
        }
    }

    /** The user may come back from the permissions screen or the settings of the device. */
    fun refreshPermissions() {
        missingPermissionsCount.value = countMissingPermissions()
    }

    fun showPrivacySettings(activity: Activity) {
        revenueRepository.startPrivacySettingUiFlow(activity)
    }

    fun showTroubleshootingDialog(activity: ComponentActivity) {
        qualityRepository.startTroubleshootingUiFlow(activity)
    }

    private fun countMissingPermissions(): Int =
        servicePermissions.getStates().count { !it.isGranted }

    private fun SettingsSwitch.isAvailable(): Boolean =
        when (this) {
            SettingsSwitch.FORCE_ENTIRE_SCREEN -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
            SettingsSwitch.INPUT_BLOCK_WORKAROUND -> isImpactedByInputBlock()
            else -> true
        }

    private fun SettingsSwitch.checkedFlow(): Flow<Boolean> =
        when (this) {
            SettingsSwitch.SCENARIO_FILTERS_UI -> settingsRepository.isFilterScenarioUiEnabledFlow
            SettingsSwitch.FORCE_ENTIRE_SCREEN -> settingsRepository.isEntireScreenCaptureForcedFlow
            SettingsSwitch.SHOW_ON_LOCK_SCREEN -> settingsRepository.showOnLockScreenFlow
            SettingsSwitch.LEGACY_ACTION_UI -> settingsRepository.isLegacyActionUiEnabledFlow
            SettingsSwitch.LEGACY_NOTIFICATION_UI -> settingsRepository.isLegacyNotificationUiEnabledFlow
            SettingsSwitch.INPUT_BLOCK_WORKAROUND -> settingsRepository.isInputBlockWorkaroundEnabledFlow
        }
}
