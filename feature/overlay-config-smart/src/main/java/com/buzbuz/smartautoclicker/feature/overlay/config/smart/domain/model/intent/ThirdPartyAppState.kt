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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent

import android.graphics.drawable.Drawable

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyMessage

/**
 * State of a third party app on this device.
 *
 * @param icon the icon of the app, null if it isn't installed.
 * @param messages the messages the user can pick from to send one, null if they can only be typed.
 * @param packageName the package of the app, null if it isn't installed.
 */
data class ThirdPartyAppState(
    val status: ThirdPartyAppStatus,
    val icon: Drawable? = null,
    val messages: List<ThirdPartyMessage>? = null,
    val packageName: String? = null,
)
