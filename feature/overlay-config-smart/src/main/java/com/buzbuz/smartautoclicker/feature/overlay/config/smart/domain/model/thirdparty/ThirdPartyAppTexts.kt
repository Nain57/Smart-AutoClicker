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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.thirdparty

import androidx.annotation.StringRes

/**
 * The texts of a third party app.
 *
 * @param nameRes the name of the app. It can't be read from the device when the app isn't installed.
 * @param sending the texts displayed to send a message to the app.
 * @param reception the texts displayed to receive a message from the app.
 */
data class ThirdPartyAppTexts(
    @param:StringRes val nameRes: Int,
    val sending: ThirdPartyDirectionTexts,
    val reception: ThirdPartyDirectionTexts,
)

