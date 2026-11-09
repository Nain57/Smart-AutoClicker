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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.copy

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.CopyScenarioUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class ScenarioCopyViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val copyScenarioUseCase: CopyScenarioUseCase,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ScenarioCopyRoute>()

    private val name = MutableStateFlow(route.defaultName)
    private val copyState = MutableStateFlow(CopyState.CONFIGURING)

    val uiState: StateFlow<ScenarioCopyUiState> =
        combine(name, copyState, ::toUiState)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = toUiState(name.value, copyState.value),
            )

    fun setName(newName: String) {
        name.value = newName
    }

    fun copyScenario() {
        if (name.value.isEmpty() || copyState.value != CopyState.CONFIGURING) return

        copyState.value = CopyState.COPYING
        viewModelScope.launch {
            copyScenarioUseCase(route.scenarioId, route.isSmart, name.value)
            copyState.value = CopyState.COPIED
        }
    }

    private fun toUiState(name: String, state: CopyState): ScenarioCopyUiState =
        ScenarioCopyUiState(
            name = name,
            nameError = name.isEmpty(),
            canBeSaved = name.isNotEmpty() && state == CopyState.CONFIGURING,
            isCopied = state == CopyState.COPIED,
        )

    private enum class CopyState {
        CONFIGURING,
        COPYING,
        COPIED,
    }
}
