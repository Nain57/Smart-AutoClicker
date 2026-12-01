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

import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item

/**
 * Ui State of the [ScenarioPickerDialog].
 *
 * @param listContent the sort row, if any, and the scenarios. Rows are never expanded, the current scenario is the
 * highlighted one.
 */
internal data class ScenarioPickerUiState(
    val listContent: List<Item>,
)

/** The scenario picked by the user in the [ScenarioPickerDialog]. */
internal sealed interface ScenarioPickResult {
    /** Another scenario than the current one was picked. */
    data class Picked(val scenario: ScenarioRef) : ScenarioPickResult
    /** The current scenario was picked: the picker is dismissed. */
    data object Dismissed : ScenarioPickResult
}

internal fun Item.ScenarioItem.toScenarioRef(): ScenarioRef =
    when (this) {
        is Item.ScenarioItem.Smart -> ScenarioRef.Smart(scenario.id.databaseId)
        is Item.ScenarioItem.Dumb -> ScenarioRef.Dumb(scenario.id.databaseId)
    }
