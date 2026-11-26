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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroupSummary
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** Sample items for the previews of the scenario list. */

internal fun previewSortItem(
    sortType: ScenarioSortType = ScenarioSortType.RECENT,
    dumbVisible: Boolean = true,
    isReversed: Boolean = false,
): Item.SortItem =
    Item.SortItem(
        sortType = sortType,
        smartVisible = true,
        dumbVisible = dumbVisible,
        changeOrderChecked = isReversed,
    )

/** @param lastStart the time elapsed since the last start, null if the scenario was never started. */
internal fun previewSmartScenarioItem(
    id: Long,
    name: String = "Daily login rewards",
    groups: List<EventGroupSummary> = previewEventGroups(
        "Login" to 4,
        "Daily chest" to 6,
        "Close popups" to 4,
        "Mail rewards" to 3,
        "Arena" to 3,
        "Guild check-in" to 2,
    ),
    lastStart: Duration? = 2.hours,
    startCount: Long = 128,
    expanded: Boolean = false,
    tileSlot: Int? = null,
    backupSelection: Boolean? = null,
): ScenarioItem.Smart =
    ScenarioItem.Smart(
        scenario = Scenario(id = Identifier(databaseId = id), name = name, detectionQuality = 1200),
        lastStartTimestamp = lastStart.toTimestamp(),
        startCount = startCount,
        expanded = expanded,
        tileSlot = tileSlot,
        backupSelection = backupSelection,
        groups = groups,
        eventCount = groups.sumOf { group -> group.eventCount },
    )

internal fun previewEmptySmartScenarioItem(id: Long, expanded: Boolean = false): ScenarioItem.Smart =
    previewSmartScenarioItem(
        id = id,
        name = "New scenario",
        groups = emptyList(),
        lastStart = null,
        startCount = 0,
        expanded = expanded,
    )

/** @param lastStart the time elapsed since the last start, null if the scenario was never started. */
internal fun previewDumbScenarioItem(
    id: Long,
    name: String = "Cookie clicker burst",
    clickCount: Int = 8,
    swipeCount: Int = 3,
    pauseCount: Int = 1,
    repeatCount: Int? = 10,
    maxDurationMin: Int? = 10,
    lastStart: Duration? = 1.days,
    startCount: Long = 1042,
    expanded: Boolean = false,
    tileSlot: Int? = null,
    backupSelection: Boolean? = null,
): ScenarioItem.Dumb =
    ScenarioItem.Dumb(
        scenario = DumbScenario(
            id = Identifier(databaseId = id),
            name = name,
            repeatCount = repeatCount ?: 1,
            isRepeatInfinite = repeatCount == null,
            maxDurationMin = maxDurationMin ?: 1,
            isDurationInfinite = maxDurationMin == null,
            randomize = false,
        ),
        lastStartTimestamp = lastStart.toTimestamp(),
        startCount = startCount,
        expanded = expanded,
        tileSlot = tileSlot,
        backupSelection = backupSelection,
        clickCount = clickCount,
        swipeCount = swipeCount,
        pauseCount = pauseCount,
        repeatCount = repeatCount,
        maxDurationMin = maxDurationMin,
    )

internal fun previewEmptyDumbScenarioItem(id: Long, expanded: Boolean = false): ScenarioItem.Dumb =
    previewDumbScenarioItem(
        id = id,
        name = "New scenario",
        clickCount = 0,
        swipeCount = 0,
        pauseCount = 0,
        lastStart = null,
        startCount = 0,
        expanded = expanded,
    )

/** @param groups the name of each group, with its event count. */
internal fun previewEventGroups(vararg groups: Pair<String, Int>): List<EventGroupSummary> =
    groups.mapIndexed { index, (name, eventCount) ->
        EventGroupSummary(id = Identifier(databaseId = index + 1L), name = name, eventCount = eventCount)
    }

private fun Duration?.toTimestamp(): Long =
    if (this == null) 0 else System.currentTimeMillis() - inWholeMilliseconds
