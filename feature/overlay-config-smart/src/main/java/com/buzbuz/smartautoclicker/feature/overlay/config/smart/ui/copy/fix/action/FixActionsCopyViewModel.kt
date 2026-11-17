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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetFixActionCopyItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingCounterReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingEventToggleReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingScreenConditionReferenceUseCase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/**
 * View model for the [FixActionsCopyDialog].
 * The actions are copied into the currently edited event, so its edition state is used as reference.
 */
@OverlayViewModel
class FixActionsCopyViewModel @Inject constructor(
    destination: OverlayDestination,
    private val getFixActionCopyItem: GetFixActionCopyItemUseCase,
    private val replaceMissingCounterReferenceUseCase: ReplaceMissingCounterReferenceUseCase,
    private val replaceMissingEventToggleReferenceUseCase: ReplaceMissingEventToggleReferenceUseCase,
    private val replaceMissingScreenConditionReferenceUseCase: ReplaceMissingScreenConditionReferenceUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val args = destination as FixActionsCopyDestination

    private val actionsToCopy: MutableStateFlow<List<Action>> = MutableStateFlow(args.actionsToCopy)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<FixActionsCopyUiState?> = actionsToCopy
        .mapLatest { actions -> actions.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun getScreenConditionReplacementCandidates(): List<ScreenCondition> =
        editionRepository.editionState.getEditedEventScreenConditions() ?: emptyList()

    fun getScenarioGroups(): List<EventGroup> =
        editionRepository.editionState.getAllEditedEventGroups()

    fun getScenarioEvents(): List<Event> =
        editionRepository.editionState.getAllEditedEvents()

    /**
     * An event edition is already running, only the action one must be started for the event toggles selection to
     * create correct toggles. It must be stopped with [updateEventToggles] or [cancelEventTogglesEdition].
     *
     * @return the edited action, or null if it isn't a [ToggleEvent].
     */
    fun startEventTogglesEdition(actionId: Identifier): ToggleEvent? {
        val action = getActionToCopy(actionId) as? ToggleEvent ?: return null
        editionRepository.startActionEdition(action)
        return action
    }

    fun cancelEventTogglesEdition() {
        editionRepository.stopActionEdition()
    }

    fun updateEventToggles(
        actionId: Identifier,
        replacement: List<EventToggle>,
    ) {
        editionRepository.stopActionEdition()

        val action = getActionToCopy(actionId) ?: return
        replaceAction(replaceMissingEventToggleReferenceUseCase(action, replacement))
    }

    fun updateScreenCondition(
        actionId: Identifier,
        missingRef: MissingCopyReference.ScreenConditionReference,
        replacement: ScreenCondition,
    ) {
        val action = getActionToCopy(actionId) ?: return
        replaceAction(replaceMissingScreenConditionReferenceUseCase(action, missingRef, replacement))
    }

    fun updateCounter(
        actionId: Identifier,
        missingRef: MissingCopyReference.CounterReference,
        replacement: String,
    ) {
        val action = getActionToCopy(actionId) ?: return
        replaceAction(replaceMissingCounterReferenceUseCase(action, missingRef, replacement))
    }

    fun getFixedActionsToCopy(): List<Action> =
        actionsToCopy.value

    private fun getActionToCopy(actionId: Identifier): Action? =
        actionsToCopy.value.find { action -> action.id == actionId }

    private fun replaceAction(newAction: Action?) {
        newAction ?: return
        actionsToCopy.update { old ->
            old.map { action -> if (action.id == newAction.id) newAction else action }
        }
    }

    private suspend fun List<Action>.toUiState(): FixActionsCopyUiState {
        // The edited event might not be saved in the edited list yet, use its current state for references resolution
        val editedEvents = listOfNotNull(editionRepository.editionState.getEditedEvent())

        val items = map { action -> getFixActionCopyItem(action, editedEvents) }

        return FixActionsCopyUiState(
            items = items,
            canBeCopied = items.all { item -> item.isValidForCopy },
        )
    }
}
