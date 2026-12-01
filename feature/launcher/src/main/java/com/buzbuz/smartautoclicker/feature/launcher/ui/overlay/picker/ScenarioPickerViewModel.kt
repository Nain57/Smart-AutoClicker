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
package com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioListUseCase
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/**
 * ViewModel of the [ScenarioPickerScreen]. The sort and filters are the ones of the launcher scenario list.
 * [setCurrentScenario] must be called once created, the state stays null until then.
 */
@OverlayViewModel
internal class ScenarioPickerViewModel @Inject constructor(
    filteredScenarioListUseCase: FilteredScenarioListUseCase,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val currentScenario = MutableStateFlow<ScenarioRef?>(null)

    /** The searched scenario name. Null if there is no search, the sort row is then displayed. */
    private val searchQuery = MutableStateFlow<String?>(null)

    /** The state of the ui. Null while loading. */
    val uiState: StateFlow<ScenarioPickerUiState?> =
        combine(
            filteredScenarioListUseCase(searchQuery),
            currentScenario.filterNotNull(),
        ) { scenarioList, current ->
            ScenarioPickerUiState(
                listContent = scenarioList.items.map { item -> item.toPickerItem(current) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setCurrentScenario(scenario: ScenarioRef) {
        currentScenario.value = scenario
    }

    /** @param query the searched name, empty if there is no search. */
    fun updateSearchQuery(query: String) {
        searchQuery.value = query.ifEmpty { null }
    }

    fun updateSortType(type: ScenarioSortType) {
        settingsRepository.setScenarioSortType(type)
    }

    fun updateSortOrder(isChecked: Boolean) {
        settingsRepository.setScenarioSortOrder(isChecked)
    }

    fun updateDumbVisible(show: Boolean) {
        settingsRepository.setScenarioSortShowDumb(show)
    }

    fun updateSmartVisible(show: Boolean) {
        settingsRepository.setScenarioSortShowSmart(show)
    }

    fun getPickResult(item: Item.ScenarioItem): ScenarioPickResult {
        val scenario = item.toScenarioRef()
        return if (scenario == currentScenario.value) ScenarioPickResult.Dismissed
        else ScenarioPickResult.Picked(scenario)
    }

    private fun Item.toPickerItem(current: ScenarioRef): Item =
        when (this) {
            is Item.ScenarioItem.Smart -> copy(expanded = false, highlighted = toScenarioRef() == current)
            is Item.ScenarioItem.Dumb -> copy(expanded = false, highlighted = toScenarioRef() == current)
            is Item.SortItem -> this
        }
}
