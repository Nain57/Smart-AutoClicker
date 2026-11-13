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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.creation

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserBillingState
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.CreateScenarioUseCase

import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class ScenarioCreationViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    revenueRepository: IRevenueRepository,
    private val createScenarioUseCase: CreateScenarioUseCase,
) : ViewModel() {

    private val name = MutableStateFlow(context.getString(R.string.default_scenario_name))
    private val selectedType = MutableStateFlow(ScenarioType.SMART)
    private val creationState = MutableStateFlow(CreationState.CONFIGURING)

    val uiState: StateFlow<ScenarioCreationUiState> =
        combine(name, selectedType, creationState, revenueRepository.userBillingState) { currentName, type, state, billing ->
            toUiState(currentName, type, state, billing)
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = toUiState(
                    name.value,
                    selectedType.value,
                    creationState.value,
                    revenueRepository.userBillingState.value,
                ),
            )

    fun setName(newName: String) {
        name.value = newName
    }

    fun setSelectedType(type: ScenarioType) {
        selectedType.value = type
    }

    fun createScenario() {
        if (name.value.isEmpty() || creationState.value != CreationState.CONFIGURING) return

        creationState.value = CreationState.CREATING
        viewModelScope.launch {
            createScenarioUseCase(context, name.value, selectedType.value)
            creationState.value = CreationState.CREATED
        }
    }

    private fun toUiState(
        name: String,
        type: ScenarioType,
        state: CreationState,
        billingState: UserBillingState,
    ): ScenarioCreationUiState =
        ScenarioCreationUiState(
            name = name,
            nameError = name.isEmpty(),
            selectedType = type,
            showPaidLimitationWarning = billingState != UserBillingState.PURCHASED,
            canBeSaved = name.isNotEmpty() && state == CreationState.CONFIGURING,
            isCreated = state == CreationState.CREATED,
        )

    private enum class CreationState {
        CONFIGURING,
        CREATING,
        CREATED,
    }
}
