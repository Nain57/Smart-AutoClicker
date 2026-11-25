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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.rename

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.RenameScenarioUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class ScenarioRenameViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val renameScenarioUseCase: RenameScenarioUseCase,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ScenarioRenameRoute>()

    private val name = MutableStateFlow(route.currentName)
    private val renameState = MutableStateFlow(RenameState.CONFIGURING)

    val uiState: StateFlow<ScenarioRenameUiState> =
        combine(name, renameState, ::toUiState)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = toUiState(name.value, renameState.value),
            )

    fun setName(newName: String) {
        name.value = newName
    }

    fun renameScenario() {
        if (!isValidName(name.value) || renameState.value != RenameState.CONFIGURING) return

        renameState.value = RenameState.RENAMING
        viewModelScope.launch {
            renameScenarioUseCase(route.scenarioId, route.isSmart, name.value)
            renameState.value = RenameState.RENAMED
        }
    }

    private fun toUiState(name: String, state: RenameState): ScenarioRenameUiState =
        ScenarioRenameUiState(
            name = name,
            nameError = name.isBlank(),
            canBeSaved = isValidName(name) && state == RenameState.CONFIGURING,
            isRenamed = state == RenameState.RENAMED,
        )

    private fun isValidName(name: String): Boolean =
        name.isNotBlank() && name != route.currentName

    private enum class RenameState {
        CONFIGURING,
        RENAMING,
        RENAMED,
    }
}
