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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.config

/**
 * State of the [CountersConfigDialog].
 *
 * @param counters the counters of the edited scenario, sorted by name.
 * @param isReplacing true while the user is selecting the counter replacing the one selected for deletion. The other
 * interactions are disabled until the replacement is selected or cancelled.
 */
data class CountersConfigUiState(
    val counters: List<CounterUiItem>,
    val isReplacing: Boolean,
)

/**
 * A counter of the [CountersConfigDialog].
 *
 * @param name the name of the counter, unique in the scenario.
 * @param isReferenced true if at least one action or condition uses this counter. It can only be deleted by replacing
 * it with another counter.
 * @param isSelectedForReplacement true if this counter will be deleted once its replacement is selected.
 */
data class CounterUiItem(
    val name: String,
    val description: String,
    val isExpanded: Boolean,
    val startingValue: String,
    val writtenByText: String,
    val writtenByEnabled: Boolean,
    val readByText: String,
    val readByEnabled: Boolean,
    val deleteText: String,
    val deleteEnabled: Boolean,
    val isReferenced: Boolean,
    val isSelectedForReplacement: Boolean,
)
