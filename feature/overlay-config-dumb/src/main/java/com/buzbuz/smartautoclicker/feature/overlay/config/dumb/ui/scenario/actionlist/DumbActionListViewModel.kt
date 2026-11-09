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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario.actionlist

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.GetEditedDumbActionsDetailsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.DumbActionDetails
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection.DumbActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection.createNewDumbAction

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** View model for the [DumbActionListPage]. */
@OverlayViewModel
internal class DumbActionListViewModel @Inject constructor(
    getEditedDumbActionsDetails: GetEditedDumbActionsDetailsUseCase,
    private val dumbEditionRepository: DumbEditionRepository,
) : ViewModel() {

    /** Null while loading. */
    val uiState: StateFlow<DumbActionListUiState?> = combine(
        getEditedDumbActionsDetails(withPositions = true).filterNotNull(),
        dumbEditionRepository.actionsToCopy.map { it.isNotEmpty() },
    ) { actions, isCopyAvailable ->
        DumbActionListUiState(actions = actions, isCopyVisible = isCopyAvailable)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Update the execution order of the actions of the dumb scenario. */
    fun updateDumbActionOrder(actions: List<DumbActionDetails>) {
        dumbEditionRepository.updateDumbActions(actions.map { it.action })
    }

    /** @param context the Android Context, for the default values of the action. */
    fun createNewDumbAction(context: Context, type: DumbActionType): DumbAction =
        dumbEditionRepository.dumbActionBuilder.createNewDumbAction(context, type)

    /** Add [action] at the end of the dumb scenario. */
    fun addDumbAction(action: DumbAction) {
        dumbEditionRepository.addNewDumbAction(action)
    }

    fun updateDumbAction(action: DumbAction) {
        dumbEditionRepository.updateDumbAction(action)
    }

    fun deleteDumbAction(action: DumbAction) {
        dumbEditionRepository.deleteDumbAction(action)
    }
}
