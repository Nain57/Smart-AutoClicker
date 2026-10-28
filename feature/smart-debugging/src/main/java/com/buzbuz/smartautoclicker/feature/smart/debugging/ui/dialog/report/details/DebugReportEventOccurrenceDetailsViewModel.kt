/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.feature.smart.debugging.domain.usecase.GetOccurrenceEventUseCase

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [DebugReportEventOccurrenceDetailsScreen]. */
@OverlayViewModel
class DebugReportEventOccurrenceDetailsViewModel @Inject constructor(
    destination: OverlayDestination,
    getOccurrenceEvent: GetOccurrenceEventUseCase,
) : ViewModel() {

    private val args = destination as DebugReportEventOccurrenceDetailsDestination

    /** The release of a held event only depends on its conditions, the other pages are not relevant. */
    private val pages: List<DebugReportEventOccurrencePage> =
        if (args.occurrence is DebugReportEventOccurrence.HeldEventCheck) listOf(DebugReportEventOccurrencePage.CONDITIONS)
        else DebugReportEventOccurrencePage.entries

    val uiState: StateFlow<DebugReportEventOccurrenceUiState> =
        flow {
            val event = getOccurrenceEvent(args.scenarioId, args.occurrence) ?: return@flow
            emit(DebugReportEventOccurrenceUiState(dialogTitle = event.name, pages = pages))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DebugReportEventOccurrenceUiState(dialogTitle = "", pages = pages),
        )
}
