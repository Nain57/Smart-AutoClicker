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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownItem
import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationInfo
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

data class IntentUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    val isAdvanced: Boolean,
    /** The application started in simple mode, null if none is selected or if it isn't installed. */
    val application: AndroidApplicationInfo?,
    val sendingType: IntentSendingTypeDropdownItem,
    val intentAction: String,
    val intentActionError: Boolean,
    val flags: String,
    val componentName: String,
    /** A component name is mandatory to start an activity, but not to send a broadcast. */
    val componentNameError: Boolean,
    val extras: List<IntentExtraItem>,
)

data class IntentExtraItem(
    val extra: IntentExtra<out Any>,
    val key: String,
    val value: String,
)

/** Item of the dropdown selecting how the intent is sent. */
data class IntentSendingTypeDropdownItem(
    val isBroadcast: Boolean,
) : DropdownItem(
    title =
        if (isBroadcast) R.string.dropdown_intent_sending_type_item_broadcast
        else R.string.dropdown_intent_sending_type_item_activity,
)

internal val intentSendingTypeDropdownItems: List<IntentSendingTypeDropdownItem> =
    listOf(false, true).map(::IntentSendingTypeDropdownItem)
