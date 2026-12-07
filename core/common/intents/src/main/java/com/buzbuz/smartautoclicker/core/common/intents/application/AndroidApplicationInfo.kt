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
package com.buzbuz.smartautoclicker.core.common.intents.application

import android.content.ComponentName
import android.graphics.drawable.Drawable

/**
 * An activity of an application installed on the device.
 *
 * @param componentName the component of the activity.
 * @param name the label of the activity, as displayed by the launcher.
 * @param icon the icon of the activity.
 */
data class AndroidApplicationInfo(
    val componentName: ComponentName,
    val name: String,
    val icon: Drawable,
)
