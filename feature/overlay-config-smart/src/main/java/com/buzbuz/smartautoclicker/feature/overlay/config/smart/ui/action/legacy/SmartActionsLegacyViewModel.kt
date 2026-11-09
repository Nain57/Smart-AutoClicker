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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability.IsActionCopyAvailableUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.CreateNewActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetEditedEventActionsUseCase

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [SmartActionsLegacyScreen]. The event edition must be started before creating it. */
@OverlayViewModel
class SmartActionsLegacyViewModel @Inject constructor(
    isActionCopyAvailableUseCase: IsActionCopyAvailableUseCase,
    getEditedEventActions: GetEditedEventActionsUseCase,
    private val editionRepository: EditionRepository,
    private val createNewActionUseCase: CreateNewActionUseCase,
) : ViewModel() {

    /** Null while loading. */
    val uiState: StateFlow<SmartActionsLegacyUiState?> = combine(
        getEditedEventActions(),
        isActionCopyAvailableUseCase(),
    ) { editedActions, isCopyAvailable ->
        SmartActionsLegacyUiState(
            actions = editedActions.items,
            isCopyVisible = isCopyAvailable,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Create a new action with the default values from configuration.
     *
     * @param context the Android Context, for the default action name.
     * @param type the type of action to create.
     */
    fun createNewAction(context: Context, type: ActionType): Action =
        createNewActionUseCase(context, type)

    /** @return the action of the edited event with this [id], null if it doesn't exist. */
    fun getAction(id: Identifier): Action? =
        editionRepository.editionState.getEditedEventActions<Action>()?.find { it.id == id }

    /** Start the edition of [action], before pushing its configuration dialog. */
    fun startActionEdition(action: Action) {
        editionRepository.startActionEdition(action)
    }

    /**
     * Update the execution order of the actions of the edited event.
     *
     * @param orderedItems all the actions items, in their new order. Ignored if they don't match the edited actions,
     * as they may have changed during the reordering.
     */
    fun updateActionsOrder(orderedItems: List<ActionUiItem>) {
        val actionsById = editionRepository.editionState.getEditedEventActions<Action>()
            ?.associateBy { it.id }
            ?: return

        val orderedIds = orderedItems.map { it.id }
        if (orderedIds.size != actionsById.size || orderedIds.toSet() != actionsById.keys) return

        editionRepository.updateActionsOrder(orderedIds.map(actionsById::getValue))
    }
}
