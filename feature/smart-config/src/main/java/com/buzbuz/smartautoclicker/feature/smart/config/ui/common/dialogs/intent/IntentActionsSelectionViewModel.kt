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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.dialogs.intent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.android.intent.AndroidIntentApi
import com.buzbuz.smartautoclicker.core.android.intent.getBroadcastReceptionIntentActions
import com.buzbuz.smartautoclicker.core.android.intent.getStartActivityIntentActions
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [IntentActionsSelectionScreen]. */
@OverlayViewModel
class IntentActionsSelectionViewModel @Inject constructor(
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as IntentActionsSelectionDestination

    private val androidActions: List<AndroidIntentApi<String>> =
        (if (args.forBroadcastReception) getBroadcastReceptionIntentActions() else getStartActivityIntentActions())
            .sortedBy { action -> action.displayName }

    private val selectedAction: MutableStateFlow<String?> = MutableStateFlow(args.currentAction?.trim())

    val uiState: StateFlow<IntentActionsSelectionUiState?> = selectedAction
        .map { selection -> toUiState(selection) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** @return the selected action, or an empty string if there is none. */
    fun getSelectedAction(): String =
        selectedAction.value ?: ""

    fun setActionState(action: String, isSelected: Boolean) {
        selectedAction.value = if (isSelected) action else null
    }

    private fun toUiState(selection: String?): IntentActionsSelectionUiState =
        IntentActionsSelectionUiState(
            items = androidActions.map { action ->
                IntentActionUiItem(
                    value = action.value,
                    name = action.displayName,
                    helpUri = action.helpUri,
                    isSelected = action.value == selection,
                )
            }
        )
}
