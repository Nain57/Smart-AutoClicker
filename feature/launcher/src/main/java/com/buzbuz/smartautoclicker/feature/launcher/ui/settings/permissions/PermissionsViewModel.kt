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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings.permissions

import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel

import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermission
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermissionState
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.ServicePermissionsUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import javax.inject.Inject

@HiltViewModel
class PermissionsViewModel @Inject constructor(
    private val servicePermissions: ServicePermissionsUseCase,
) : ViewModel() {

    private val _uiState: MutableStateFlow<List<ServicePermissionState>> =
        MutableStateFlow(servicePermissions.getStates())
    val uiState: StateFlow<List<ServicePermissionState>> = _uiState.asStateFlow()

    /** The user may come back from the settings of the device, with a permission granted or revoked. */
    fun refresh() {
        _uiState.value = servicePermissions.getStates()
    }

    fun requestPermission(activity: ComponentActivity, permission: ServicePermission) {
        servicePermissions.request(activity, permission)
    }
}
