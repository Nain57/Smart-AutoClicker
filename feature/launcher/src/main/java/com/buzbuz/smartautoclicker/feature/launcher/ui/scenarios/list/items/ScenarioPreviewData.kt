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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items

import android.graphics.Color

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem.Valid.Smart.EventVisualization

/** Sample items for the previews of the scenario list. */

internal fun previewSortItem(): ScenarioListUiState.Item.SortItem =
    ScenarioListUiState.Item.SortItem(
        sortType = ScenarioSortType.RECENT,
        smartVisible = true,
        dumbVisible = false,
        changeOrderChecked = true,
    )

internal fun previewDumbScenario(id: Long, name: String): DumbScenario =
    DumbScenario(
        id = Identifier(databaseId = id),
        name = name,
        repeatCount = 1,
        isRepeatInfinite = false,
        maxDurationMin = 1,
        isDurationInfinite = true,
        randomize = false,
    )

internal fun previewSmartScenario(id: Long, name: String): Scenario =
    Scenario(
        id = Identifier(databaseId = id),
        name = name,
        detectionQuality = 1200,
    )

internal fun previewEmptyScenarioItem(id: Long, name: String): ScenarioListUiState.Item.ScenarioItem.Empty =
    ScenarioListUiState.Item.ScenarioItem.Empty.Smart(
        scenario = previewSmartScenario(id, name),
        lastStartTimestamp = 0,
        startCount = 0,
    )

internal fun previewDumbScenarioItem(
    id: Long,
    name: String,
    expanded: Boolean = false,
    showExportCheckbox: Boolean = false,
): ScenarioListUiState.Item.ScenarioItem.Valid.Dumb =
    ScenarioListUiState.Item.ScenarioItem.Valid.Dumb(
        scenario = previewDumbScenario(id, name),
        expanded = expanded,
        showExportCheckbox = showExportCheckbox,
        lastStartTimestamp = 0,
        startCount = 12,
        clickCount = 4,
        gestureCount = 2,
        pauseCount = 1,
        repeatText = "Repeat 3 times",
        maxDurationText = "No duration limit",
    )

internal fun previewSmartScenarioItem(
    id: Long,
    name: String,
    expanded: Boolean = false,
    showExportCheckbox: Boolean = false,
    checkedForExport: Boolean = false,
): ScenarioListUiState.Item.ScenarioItem.Valid.Smart =
    ScenarioListUiState.Item.ScenarioItem.Valid.Smart(
        scenario = previewSmartScenario(id, name),
        expanded = expanded,
        showExportCheckbox = showExportCheckbox,
        checkedForExport = checkedForExport,
        lastStartTimestamp = 0,
        startCount = 4444,
        eventsItems = listOf(
            previewEventItem(
                id = 1,
                name = "Click on reward",
                EventVisualization.Screen(ScreenConditionVisualization.Text("Reward")),
            ),
            previewEventItem(
                id = 2,
                name = "Wait for red",
                EventVisualization.Screen(ScreenConditionVisualization.Color(Color.RED)),
            ),
            previewEventItem(id = 3, name = "On timer", EventVisualization.Trigger(R.drawable.ic_trigger_event)),
            previewEventItem(id = 4, name = "No conditions", null),
        ),
        eventCount = 4,
        detectionQuality = 1865,
    )

internal fun previewEventItem(
    id: Long,
    name: String,
    visualization: EventVisualization?,
): ScenarioListUiState.Item.ScenarioItem.Valid.Smart.EventItem =
    ScenarioListUiState.Item.ScenarioItem.Valid.Smart.EventItem(
        id = id,
        eventName = name,
        actionsCount = 4,
        conditionsCount = if (visualization == null) 0 else 2,
        visualization = visualization,
    )
