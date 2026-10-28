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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.counter

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceCounterState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllCounterStateUseCase
import com.buzbuz.smartautoclicker.feature.smart.debugging.R
import com.buzbuz.smartautoclicker.feature.smart.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsDestination
import com.buzbuz.smartautoclicker.feature.smart.debugging.utils.toNaturalDisplayString

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [DebugCounterStatePage]. */
@OverlayViewModel
class DebugCounterStateContentViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    destination: OverlayDestination,
    getOccurrenceEvent: GetOccurrenceEventUseCase,
    getAllCounterState: GetDebugOccurrenceAllCounterStateUseCase,
) : ViewModel() {

    private val args = destination as DebugReportEventOccurrenceDetailsDestination

    val uiState: StateFlow<DebugCounterStateContentUiState> =
        flow {
            getOccurrenceEvent(args.scenarioId, args.occurrence) ?: return@flow
            emitAll(getAllCounterState(args.occurrence))
        }.map { states ->
            if (states.isEmpty()) DebugCounterStateContentUiState.Empty
            else DebugCounterStateContentUiState.Available(states.toUiItems())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DebugCounterStateContentUiState.Loading,
        )

    private fun List<DebugEventOccurrenceCounterState>.toUiItems(): List<CounterStateItem> =
        map { state ->
            CounterStateItem(
                counterName = state.counterName,
                valueText = state.toValueDisplayText(),
            )
        }

    private fun DebugEventOccurrenceCounterState.toValueDisplayText(): String {
        val oldValue = previousValue
        return if (oldValue == null) {
            context.getString(R.string.item_counter_state_value_same, currentValue.toNaturalDisplayString())
        } else {
            context.getString(
                R.string.item_counter_state_value_changed,
                oldValue.toNaturalDisplayString(),
                currentValue.toNaturalDisplayString(),
            )
        }
    }
}
