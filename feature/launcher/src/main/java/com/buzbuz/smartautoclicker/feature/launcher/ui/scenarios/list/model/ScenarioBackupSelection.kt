/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model

import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

data class ScenarioBackupSelection(
    val dumbSelection: Set<Long> = emptySet(),
    val smartSelection: Set<Long> = emptySet(),
)

fun ScenarioBackupSelection.isEmpty(): Boolean =
    dumbSelection.isEmpty() && smartSelection.isEmpty()

fun ScenarioBackupSelection.isSelected(item: ScenarioItem): Boolean =
    when (item) {
        is ScenarioItem.Dumb -> item.scenario.id.databaseId in dumbSelection
        is ScenarioItem.Smart -> item.scenario.id.databaseId in smartSelection
    }

/**
 * Toggle the selected for backup state of a scenario.
 * @param item the scenario to be toggled.
 * @return the new selection, null if the scenario can't be selected.
 */
fun ScenarioBackupSelection.toggleScenarioSelectionForBackup(item: ScenarioItem): ScenarioBackupSelection? =
    when {
        item.isEmpty -> null
        item is ScenarioItem.Dumb -> copy(dumbSelection = dumbSelection.toggle(item.scenario.id.databaseId))
        else -> copy(smartSelection = smartSelection.toggle(item.scenario.id.databaseId))
    }

fun ScenarioBackupSelection.toggleAllScenarioSelectionForBackup(
    allItems: List<ScenarioListUiState.Item>,
): ScenarioBackupSelection {
    if (!isEmpty()) return ScenarioBackupSelection()

    val selectableItems = allItems.filterIsInstance<ScenarioItem>().filterNot { item -> item.isEmpty }
    return ScenarioBackupSelection(
        dumbSelection = selectableItems.filterIsInstance<ScenarioItem.Dumb>().toIds(),
        smartSelection = selectableItems.filterIsInstance<ScenarioItem.Smart>().toIds(),
    )
}

private fun List<ScenarioItem>.toIds(): Set<Long> =
    mapTo(mutableSetOf()) { item -> item.scenario.id.databaseId }

private fun Set<Long>.toggle(id: Long): Set<Long> =
    if (contains(id)) minus(id) else plus(id)
