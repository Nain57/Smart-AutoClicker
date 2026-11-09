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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.counter

sealed class DebugCounterStateContentUiState {

    data object Loading : DebugCounterStateContentUiState()

    data object Empty : DebugCounterStateContentUiState()

    data class Available(
        val countersState: List<CounterStateItem>,
    ) : DebugCounterStateContentUiState()
}

/** @param valueText the value of the counter, with its previous value if it was changed by the occurrence. */
data class CounterStateItem(
    val counterName: String,
    val valueText: String,
)
