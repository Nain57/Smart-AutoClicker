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
package com.buzbuz.smartautoclicker.core.common.permissions.ui

import android.content.Context

import androidx.activity.result.ActivityResultLauncher
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.permissions.R
import com.buzbuz.smartautoclicker.core.common.permissions.domain.PermissionsController
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.Permission
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionAccessibilityService
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionFlowStep
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionOverlay
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionPostNotification
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionTaskerRunTasks
import com.buzbuz.smartautoclicker.core.common.permissions.internal.PermissionsControllerImpl

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
internal class PermissionDialogViewModel @Inject constructor(
    private val permissionsController: PermissionsControllerImpl,
) : ViewModel() {

    val uiState: StateFlow<PermissionDialogUiState> = permissionsController.currentStep
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PermissionDialogUiState.Hidden)

    fun onRequestPermissionClicked(context: Context, launcher: ActivityResultLauncher<String>) {
        currentPermission()?.startRequestFlowIfNeeded(context, launcher)
    }

    fun onDenyPermissionClicked() {
        permissionsController.onPermissionDialogClosed()
    }

    /** The user has answered the Android permission dialog. */
    fun onAndroidPermissionResult(isGranted: Boolean) {
        val permission = currentPermission() ?: return
        if (isGranted || permission.isOptional) permissionsController.onPermissionDialogClosed()
    }

    /** The user may come back from the settings of the device, with the permission granted. */
    fun onResumed(context: Context) {
        val permission = currentPermission() ?: return
        if (permission.checkIfGranted(context) || permission.isOptionalAndRequestedBefore(context)) {
            permissionsController.onPermissionDialogClosed()
        }
    }

    fun onMandatoryDeniedAcknowledged() {
        permissionsController.onMandatoryDeniedAcknowledged()
    }

    private fun currentPermission(): Permission? =
        (permissionsController.currentStep.value as? PermissionFlowStep.Request)?.permission
}

private fun PermissionFlowStep?.toUiState(): PermissionDialogUiState =
    when (this) {
        null -> PermissionDialogUiState.Hidden
        PermissionFlowStep.MandatoryDenied -> PermissionDialogUiState.MandatoryDenied
        is PermissionFlowStep.Request -> permission.toRequestUiState()
    }

private fun Permission.toRequestUiState(): PermissionDialogUiState.Request =
    when (this) {
        is PermissionOverlay -> PermissionDialogUiState.Request(
            titleRes = R.string.dialog_title_permission_overlay,
            descriptionRes = R.string.message_permission_desc_overlay,
        )

        is PermissionPostNotification -> PermissionDialogUiState.Request(
            titleRes = R.string.dialog_title_permission_notification,
            descriptionRes = R.string.message_permission_desc_notification,
        )

        is PermissionAccessibilityService -> PermissionDialogUiState.Request(
            titleRes = R.string.dialog_title_permission_accessibility,
            descriptionRes = R.string.message_permission_desc_accessibility,
        )

        is PermissionTaskerRunTasks -> PermissionDialogUiState.Request(
            titleRes = R.string.dialog_title_permission_tasker,
            descriptionRes = R.string.message_permission_desc_tasker,
        )
    }
