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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings

import android.content.Context

import dagger.hilt.android.qualifiers.ApplicationContext

import javax.inject.Inject

class AppVersionProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /** Formatted as "versionName - distribution - packageName". */
    fun getAppVersion(): String {
        val versionName = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        return "$versionName - $APP_DISTRIBUTION - ${context.packageName}"
    }
}
