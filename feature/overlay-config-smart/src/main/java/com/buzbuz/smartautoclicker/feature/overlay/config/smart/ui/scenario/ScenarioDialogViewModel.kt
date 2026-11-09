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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** ViewModel for the [ScenarioScreen]. */
@OptIn(FlowPreview::class)
@OverlayViewModel
class ScenarioDialogViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val editionRepository: EditionRepository,
): ViewModel() {

    private val editedScenarioHasChanged: StateFlow<Boolean> =
        editionRepository.editionState.scenarioCompleteState
            .map { it.hasChanged }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val pagesInError: Flow<Set<ScenarioPage>> = combine(
        editionRepository.editionState.scenarioState.filterNotNull(),
        editionRepository.editionState.editedScreenEventsState.filterNotNull(),
        editionRepository.editionState.editedTriggerEventsState.filterNotNull(),
    ) { scenarioState, imageEventsState, triggerEventsState ->
        val haveEvents = !imageEventsState.value.isNullOrEmpty() || !triggerEventsState.value.isNullOrEmpty()

        buildSet {
            if (!imageEventsState.canBeSaved || !haveEvents) add(ScenarioPage.IMAGE_EVENTS)
            if (!triggerEventsState.canBeSaved || !haveEvents) add(ScenarioPage.TRIGGER_EVENTS)
            if (!scenarioState.canBeSaved) add(ScenarioPage.CONFIG)
        }
    }

    private val scenarioCanBeSaved: Flow<Boolean> = combine(
        editionRepository.editionState.scenarioCompleteState,
        editionRepository.isEditingScenario,
    ) { state, isEditing ->
        state.canBeSaved && isEditing
    }

    val uiState: StateFlow<ScenarioDialogUiState> = combine(pagesInError, scenarioCanBeSaved) { pages, canBeSaved ->
        ScenarioDialogUiState(pagesInError = pages, canBeSaved = canBeSaved)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ScenarioDialogUiState(pagesInError = emptySet(), canBeSaved = false),
    )

    /** Tells if the user is currently editing a scenario. If that's not the case, dialog should be closed. */
    val isEditingScenario: Flow<Boolean> = editionRepository.isEditingScenario
        .distinctUntilChanged()
        .debounce(1000)

    fun hasUnsavedModifications(): Boolean =
        editedScenarioHasChanged.value

    /** Start the edition of an event of the scenario, before displaying its configuration. */
    fun startEventEdition(event: Event) {
        editionRepository.startEventEdition(event)
    }

    /**
     * Start the edition of a new event, before displaying its configuration.
     *
     * @param page the events page the user is on, defining the type of the new event.
     * @return true if the edition is started, false if [page] doesn't display events.
     */
    fun startNewEventEdition(page: ScenarioPage): Boolean {
        val event = when (page) {
            ScenarioPage.IMAGE_EVENTS -> editionRepository.editedItemsBuilder.createNewImageEvent(context)
            ScenarioPage.TRIGGER_EVENTS -> editionRepository.editedItemsBuilder.createNewTriggerEvent(context)
            ScenarioPage.CONFIG,
            ScenarioPage.MORE -> return false
        }

        editionRepository.startEventEdition(event)
        return true
    }
}
