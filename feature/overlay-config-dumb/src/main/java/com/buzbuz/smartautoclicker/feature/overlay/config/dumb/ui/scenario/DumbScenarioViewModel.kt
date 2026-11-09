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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** View model for the [DumbScenarioScreen]. */
@OverlayViewModel
internal class DumbScenarioViewModel @Inject constructor(
    dumbEditionRepository: DumbEditionRepository,
) : ViewModel() {

    val uiState: StateFlow<DumbScenarioDialogUiState> = dumbEditionRepository.editedDumbScenario
        .map { scenario -> scenario.toUiState() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            DumbScenarioDialogUiState(pagesInError = emptySet(), canBeSaved = false),
        )
}

private fun DumbScenario?.toUiState(): DumbScenarioDialogUiState =
    DumbScenarioDialogUiState(
        pagesInError = buildSet {
            if (this@toUiState == null || name.isEmpty()) add(DumbScenarioPage.CONFIG)
            if (this@toUiState == null || dumbActions.isEmpty() || !dumbActions.all { it.isValid() })
                add(DumbScenarioPage.ACTIONS)
        },
        canBeSaved = this?.isValid() == true,
    )
