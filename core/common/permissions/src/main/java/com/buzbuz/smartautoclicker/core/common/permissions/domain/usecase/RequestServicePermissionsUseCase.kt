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
package com.buzbuz.smartautoclicker.core.common.permissions.domain.usecase

import androidx.activity.ComponentActivity

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.common.permissions.domain.PermissionsController
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionAccessibilityService
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionOverlay
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionPostNotification

import javax.inject.Inject

/** Requests the permissions required to start the Klick'r accessibility service and display its overlays. */
class RequestServicePermissionsUseCase @Inject constructor(
    private val appComponentsProvider: AppComponentsProvider,
    private val permissionsController: PermissionsController,
) {

    /**
     * @param isServiceRunning tells if the accessibility service is already started.
     * @param onAllGranted called once all mandatory permissions are granted.
     * @param onMandatoryDenied called if the user denies a mandatory permission.
     */
    operator fun invoke(
        activity: ComponentActivity,
        isServiceRunning: () -> Boolean,
        onAllGranted: () -> Unit,
        onMandatoryDenied: (() -> Unit)? = null,
    ) {
        permissionsController.startPermissionsUiFlow(
            activity = activity,
            permissions = listOf(
                PermissionOverlay(),
                PermissionAccessibilityService(
                    componentName = appComponentsProvider.klickrServiceComponentName,
                    isServiceRunning = isServiceRunning,
                ),
                PermissionPostNotification(optional = true),
            ),
            onAllGranted = onAllGranted,
            onMandatoryDenied = onMandatoryDenied,
        )
    }
}
