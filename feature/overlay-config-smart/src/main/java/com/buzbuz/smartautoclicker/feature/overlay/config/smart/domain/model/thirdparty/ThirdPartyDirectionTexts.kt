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
 * @param descriptionRes what is done with the app.
 * @param messageLabelRes the name of the message for the app.
 * @param messageRuleRes the rule to follow for the message to be valid.
 * @param actionStepsRes how to set the Klick'r action in the app, as HTML. The action is set in the last step. Empty if
 * the app doesn't need it.
 * @param extrasDescriptionRes what the extras become in the app, null if they are received as they are.
 */
data class ThirdPartyDirectionTexts(
    @param:StringRes val descriptionRes: Int,
    @param:StringRes val messageLabelRes: Int,
    @param:StringRes val messageRuleRes: Int,
    val actionStepsRes: List<Int> = emptyList(),
    @param:StringRes val extrasDescriptionRes: Int? = null,
)