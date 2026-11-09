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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

import javax.inject.Inject

/** The actions of the edited event, with their items for the UI. Empty when no event is edited. */
class GetEditedEventActionsUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
    private val getActionUiItem: GetActionUiItemUseCase,
) {

    operator fun invoke(): Flow<EditedEventActions> = combine(
        editionRepository.editionState.editedEventState,
        editionRepository.editionState.editedEventActionsState,
    ) { eventState, actionsState ->
        val actions = actionsState.value.orEmpty()
        EditedEventActions(
            actions = actions,
            items = actions.mapIndexed { index, action ->
                getActionUiItem(
                    action = action,
                    parent = eventState.value,
                    isInError = !actionsState.itemValidity.getOrElse(index) { true },
                )
            },
        )
    }
}

/** @param items the UI items of [actions], in the same order. */
data class EditedEventActions(
    val actions: List<Action>,
    val items: List<ActionUiItem>,
)
