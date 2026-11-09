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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario.config

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DUMB_SCENARIO_MAX_DURATION_MINUTES
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.InfiniteValueUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.toBoundedInt
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.toRepeatCountUiState

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** View model for the [DumbScenarioConfigPage]. */
@OverlayViewModel
internal class DumbScenarioConfigViewModel @Inject constructor(
    private val dumbEditionRepository: DumbEditionRepository,
) : ViewModel() {

    /** Null while no dumb scenario is edited. */
    val uiState: StateFlow<DumbScenarioConfigUiState?> = dumbEditionRepository.editedDumbScenario
        .map { scenario -> scenario?.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDumbScenarioName(name: String) =
        updateScenario { copy(name = name) }

    /** @param repeatCount the user input. Empty is kept as 0 to display the field error. */
    fun setRepeatCount(repeatCount: String) =
        updateScenario { copy(repeatCount = repeatCount.toBoundedInt(REPEAT_COUNT_MAX_VALUE)) }

    fun toggleInfiniteRepeat() =
        updateScenario { copy(isRepeatInfinite = !isRepeatInfinite) }

    /** @param durationMinutes the user input. Empty is kept as 0 to display the field error. */
    fun setMaxDurationMinutes(durationMinutes: String) =
        updateScenario { copy(maxDurationMin = durationMinutes.toBoundedInt(DUMB_SCENARIO_MAX_DURATION_MINUTES)) }

    fun toggleInfiniteMaxDuration() =
        updateScenario { copy(isDurationInfinite = !isDurationInfinite) }

    fun toggleRandomization() =
        updateScenario { copy(randomize = !randomize) }

    private inline fun updateScenario(transform: DumbScenario.() -> DumbScenario) {
        dumbEditionRepository.editedDumbScenario.value?.let { scenario ->
            dumbEditionRepository.updateDumbScenario(scenario.transform())
        }
    }
}

private fun DumbScenario.toUiState(): DumbScenarioConfigUiState =
    DumbScenarioConfigUiState(
        name = name,
        isNameInError = name.isEmpty(),
        repeat = toRepeatCountUiState(),
        maxDuration = InfiniteValueUiState(
            value = maxDurationMin.toString(),
            isInError = !isDurationInfinite && maxDurationMin <= 0,
            isInfinite = isDurationInfinite,
        ),
        randomizeChecked = randomize,
    )
