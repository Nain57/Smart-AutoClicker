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
package com.buzbuz.smartautoclicker.core.common.intents.automation.internal

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo

import org.robolectric.Shadows.shadowOf

internal const val EVENT_ACTION = "com.buzbuz.smartautoclicker.event."

internal val VALID_EVENT_NAMES = listOf("a", "Event", "MY_EVENT_1", "_", "0")
internal val INVALID_EVENT_NAMES =
    listOf("", " ", "my event", "my.event", "my-event", "event ", "event\n", "\u00e9v\u00e9nement", "a/b", "%event")

internal fun Context.installPackage(packageName: String, isEnabled: Boolean = true) {
    shadowOf(packageManager).installPackage(
        PackageInfo().apply {
            this.packageName = packageName
            applicationInfo = ApplicationInfo().apply {
                this.packageName = packageName
                enabled = isEnabled
            }
        }
    )
}
