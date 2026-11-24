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
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.TargetUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.ThirdPartyAppUiState

data class IntentUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    val target: IntentTarget,
    val targets: List<TargetUiItem<IntentTarget>>,
    val content: IntentContentUiState,
)

/** The values of the selected target. */
sealed interface IntentContentUiState {

    /** @param application the application started, null if none is selected or if it isn't installed. */
    data class StartApp(
        val application: AndroidApplicationInfo?,
        val applicationError: Boolean,
    ) : IntentContentUiState

    /** @param componentNameError a component name is mandatory to start an activity, but not to send a broadcast. */
    data class Raw(
        val sendingType: IntentSendingTypeDropdownItem,
        val intentAction: String,
        val intentActionError: Boolean,
        val flags: String,
        val componentName: String,
        val componentNameError: Boolean,
        val extras: List<IntentExtraItem>,
    ) : IntentContentUiState

    data class App(
        val app: ThirdPartyAppUiState,
        val extras: List<IntentExtraItem>,
    ) : IntentContentUiState
}

/** @param nameInApp the name the key becomes in the third party app, null if it is kept as it is. */
data class IntentExtraItem(
    val extra: IntentExtra<out Any>,
    val key: String,
    val value: String,
    val nameInApp: String?,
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
