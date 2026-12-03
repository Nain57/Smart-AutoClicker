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
package com.buzbuz.smartautoclicker.feature.launcher.domain.formatters

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioSection
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.getMostUsedSection
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.getNameSection
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.getRecentSection
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

import java.util.Locale
import java.util.TimeZone

/** @param locale defines the first day of the week. */
internal fun getScenarioSection(
    sortType: ScenarioSortType,
    item: ScenarioItem,
    now: Long,
    timeZone: TimeZone,
    locale: Locale,
): ScenarioSection =
    when (sortType) {
        ScenarioSortType.NAME -> getNameSection(item.displayName)
        ScenarioSortType.RECENT -> getRecentSection(item.lastStartTimestamp, now, timeZone, locale)
        ScenarioSortType.MOST_USED -> getMostUsedSection(item.startCount)
    }
