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
package com.buzbuz.smartautoclicker.feature.launcher.domain.usecase

import android.content.Context

import androidx.activity.ComponentActivity

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityServiceConnection
import com.buzbuz.smartautoclicker.core.common.permissions.domain.PermissionsController
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.Permission
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionAccessibilityService
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionOverlay
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionPostNotification

import dagger.hilt.android.qualifiers.ApplicationContext

import javax.inject.Inject

/** The permissions used by Klick'r to run the scenarios. */
enum class ServicePermission {
    OVERLAY,
    ACCESSIBILITY_SERVICE,
    NOTIFICATION,
}

data class ServicePermissionState(
    val permission: ServicePermission,
    val isGranted: Boolean,
)

/** Reads the state of the [ServicePermission]s, and requests them on the user demand. */
class ServicePermissionsUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val appComponentsProvider: AppComponentsProvider,
    private val serviceConnection: LocalAccessibilityServiceConnection,
    private val permissionsController: PermissionsController,
) {

    /** The permissions states can change outside of the application: call it again when it comes back. */
    fun getStates(): List<ServicePermissionState> =
        ServicePermission.entries.map { permission ->
            ServicePermissionState(
                permission = permission,
                isGranted = permission.toPermission().checkIfGranted(context),
            )
        }

    fun request(activity: ComponentActivity, permission: ServicePermission) {
        permissionsController.startPermissionUiFlow(activity, permission.toPermission())
    }

    private fun ServicePermission.toPermission(): Permission =
        when (this) {
            ServicePermission.OVERLAY -> PermissionOverlay()
            ServicePermission.ACCESSIBILITY_SERVICE -> PermissionAccessibilityService(
                componentName = appComponentsProvider.klickrServiceComponentName,
                isServiceRunning = serviceConnection::isServiceStarted,
            )
            ServicePermission.NOTIFICATION -> PermissionPostNotification(optional = true)
        }
}
