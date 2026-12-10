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
package com.buzbuz.smartautoclicker.core.common.permissions.domain


import androidx.activity.ComponentActivity
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.Permission


/**
 * Requests a list of permissions to the user, one by one.
 * The steps of the flow are displayed by the PermissionDialogHost, that must be in the content of the activity.
 */
interface PermissionsController {

    fun startPermissionsUiFlow(
        activity: ComponentActivity,
        permissions: List<Permission>,
        onAllGranted: () -> Unit,
        onMandatoryDenied: (() -> Unit)? = null,
    )

    /**
     * Requests a single permission on the user demand: its dialog is shown even if it is optional and was already
     * requested before. Nothing is shown if it is already granted.
     */
    fun startPermissionUiFlow(activity: ComponentActivity, permission: Permission)

}
