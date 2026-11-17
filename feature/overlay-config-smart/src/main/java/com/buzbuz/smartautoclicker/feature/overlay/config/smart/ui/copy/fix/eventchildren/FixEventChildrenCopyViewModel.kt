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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.eventchildren

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingCounterReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingEventToggleReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingScreenConditionReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetFixActionCopyItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetFixConditionCopyItemUseCase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/**
 * View model for the [FixEventChildrenCopyScreen].
 * The event is copied into the edited scenario, so its references are resolved against the resulting event list.
 */
@OverlayViewModel
class FixEventChildrenCopyViewModel @Inject constructor(
    destination: OverlayDestination,
    private val getFixActionCopyItem: GetFixActionCopyItemUseCase,
    private val getFixConditionCopyItem: GetFixConditionCopyItemUseCase,
    private val replaceMissingCounterReferenceUseCase: ReplaceMissingCounterReferenceUseCase,
    private val replaceMissingEventToggleReferenceUseCase: ReplaceMissingEventToggleReferenceUseCase,
    private val replaceMissingScreenConditionReferenceUseCase: ReplaceMissingScreenConditionReferenceUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val args = destination as FixEventChildrenCopyDestination

    private val eventToCopy: MutableStateFlow<Event> = MutableStateFlow(args.eventToCopy)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<FixEventChildrenCopyUiState?> = eventToCopy
        .mapLatest { event -> event.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun getScenarioGroups(): List<EventGroup> =
        editionRepository.editionState.getAllEditedEventGroups()

    fun getScenarioEvents(): List<Event> =
        args.resultingEventList

    fun getScreenConditionReplacementCandidates(): List<ScreenCondition> =
        eventToCopy.value.conditions.filterIsInstance<ScreenCondition>()

    /**
     * The copied event is not the edited one and no event edition is running while copying events, so both the event
     * and action editions must be started for the event toggles selection to create correct toggles. They must be
     * stopped with [updateEventToggles] or [cancelEventTogglesEdition].
     *
     * @return the edited action, or null if it isn't a [ToggleEvent].
     */
    fun startEventTogglesEdition(actionId: Identifier): ToggleEvent? {
        val action = getActionToCopy(actionId) as? ToggleEvent ?: return null
        editionRepository.startEventEdition(eventToCopy.value)
        editionRepository.startActionEdition(action)
        return action
    }

    fun cancelEventTogglesEdition() {
        editionRepository.stopActionEdition()
        editionRepository.stopEventEdition()
    }

    fun updateEventToggles(
        actionId: Identifier,
        replacement: List<EventToggle>,
    ) {
        cancelEventTogglesEdition()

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

    fun updateActionCounter(
        actionId: Identifier,
        missingRef: MissingCopyReference.CounterReference,
        replacement: String,
    ) {
        val action = getActionToCopy(actionId) ?: return
        replaceAction(replaceMissingCounterReferenceUseCase(action, missingRef, replacement))
    }

    fun updateConditionCounter(
        conditionId: Identifier,
        missingRef: MissingCopyReference.CounterReference,
        replacement: String,
    ) {
        val condition = eventToCopy.value.conditions.find { condition -> condition.id == conditionId } ?: return
        replaceCondition(replaceMissingCounterReferenceUseCase(condition, missingRef, replacement))
    }

    fun getFixedEventToCopy(): Event =
        eventToCopy.value

    private fun getActionToCopy(actionId: Identifier): Action? =
        eventToCopy.value.actions.find { action -> action.id == actionId }

    private fun replaceAction(newAction: Action?) {
        newAction ?: return
        eventToCopy.update { old ->
            old.copy(actions = old.actions.map { action -> if (action.id == newAction.id) newAction else action })
        }
    }

    private fun replaceCondition(newCondition: Condition?) {
        newCondition ?: return
        eventToCopy.update { old ->
            old.copy(
                conditions = old.conditions.map { condition ->
                    if (condition.id == newCondition.id) newCondition else condition
                }
            )
        }
    }

    private suspend fun Event.toUiState(): FixEventChildrenCopyUiState {
        val items = buildList {
            conditions.forEach { condition ->
                add(FixEventChildCopyItem.Condition(getFixConditionCopyItem(condition, args.resultingEventList)))
            }
            actions.forEach { action ->
                add(
                    FixEventChildCopyItem.Action(
                        getFixActionCopyItem(action, args.resultingEventList, parent = this@toUiState)
                    )
                )
            }
        }

        return FixEventChildrenCopyUiState(
            items = items,
            canBeCopied = items.all { item -> item.isValidForCopy },
        )
    }
}
