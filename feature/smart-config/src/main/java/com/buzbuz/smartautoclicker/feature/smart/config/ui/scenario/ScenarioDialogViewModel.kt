
package com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository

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
    editionRepository: EditionRepository,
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
}
