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
package com.buzbuz.smartautoclicker.core.common.permissions.domain.model

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

import androidx.core.content.ContextCompat
import androidx.core.net.toUri

/**
 * Allows Klick'r to run the Tasker tasks.
 * Declared by Tasker, so it can't be granted while it is not installed. Runtime permission since Tasker 6.1.
 */
data class PermissionTaskerRunTasks(
    private val optional: Boolean = false,
) : Permission.Dangerous(optional) {

    override val permissionString: String
        get() = "net.dinglisch.android.tasker.PERMISSION_RUN_TASKS"

    override fun getFallbackSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override fun isGranted(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, permissionString) == PackageManager.PERMISSION_GRANTED
}
