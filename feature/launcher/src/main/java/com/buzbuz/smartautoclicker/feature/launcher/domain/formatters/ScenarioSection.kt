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

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.numberText
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Part of the sorted list of scenarios. With the same sort, the sections are ordered as the scenarios. */
internal sealed interface ScenarioSection {

    /** @param initial the first letter of the name, uppercased. Null if the name doesn't start with a letter. */
    data class Name(val initial: String?) : ScenarioSection

    enum class Recent : ScenarioSection {
        TODAY,
        YESTERDAY,
        THIS_WEEK,
        LAST_WEEK,
        THIS_MONTH,
        LAST_MONTH,
        OLDER,
        NEVER,
    }

    /**
     * @param minRuns the lowest number of runs in the section, included.
     * @param maxRuns the highest number of runs in the section, included. Null if there is none.
     */
    enum class MostUsed(val minRuns: Long, val maxRuns: Long?) : ScenarioSection {
        FROM_1000(1000, null),
        FROM_500(500, 999),
        FROM_100(100, 499),
        FROM_50(50, 99),
        FROM_10(10, 49),
        FROM_1(1, 9),
        NEVER(0, 0),
    }
}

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

internal fun getNameSection(name: String): ScenarioSection.Name {
    val codePoint = if (name.isEmpty()) null else name.codePointAt(0)
    return ScenarioSection.Name(
        initial =
            if (codePoint == null || !Character.isLetter(codePoint)) null
            else String(Character.toChars(Character.toUpperCase(codePoint)))
    )
}

/** @param timestamp the last start of the scenario, 0 if it was never started. */
internal fun getRecentSection(timestamp: Long, now: Long, timeZone: TimeZone, locale: Locale): ScenarioSection.Recent {
    if (timestamp == 0L) return ScenarioSection.Recent.NEVER

    val startOfDay = getStartOfDay(now, timeZone)
    val startOfWeek = startOfDay.copy {
        val firstDayOfWeek = Calendar.getInstance(locale).firstDayOfWeek
        add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + DAYS_PER_WEEK) % DAYS_PER_WEEK))
    }
    val startOfMonth = startOfDay.copy { set(Calendar.DAY_OF_MONTH, 1) }

    return when {
        timestamp >= startOfDay.timeInMillis -> ScenarioSection.Recent.TODAY
        timestamp >= startOfDay.copy { add(Calendar.DAY_OF_MONTH, -1) }.timeInMillis -> ScenarioSection.Recent.YESTERDAY
        timestamp >= startOfWeek.timeInMillis -> ScenarioSection.Recent.THIS_WEEK
        timestamp >= startOfWeek.copy { add(Calendar.DAY_OF_MONTH, -DAYS_PER_WEEK) }.timeInMillis ->
            ScenarioSection.Recent.LAST_WEEK
        timestamp >= startOfMonth.timeInMillis -> ScenarioSection.Recent.THIS_MONTH
        timestamp >= startOfMonth.copy { add(Calendar.MONTH, -1) }.timeInMillis -> ScenarioSection.Recent.LAST_MONTH
        else -> ScenarioSection.Recent.OLDER
    }
}

internal fun getMostUsedSection(startCount: Long): ScenarioSection.MostUsed =
    ScenarioSection.MostUsed.entries.firstOrNull { section -> startCount >= section.minRuns }
        ?: ScenarioSection.MostUsed.NEVER

private fun Calendar.copy(block: Calendar.() -> Unit): Calendar =
    (clone() as Calendar).apply(block)

@Composable
internal fun scenarioSectionText(section: ScenarioSection): String =
    when (section) {
        is ScenarioSection.Name -> section.initial ?: "#"

        is ScenarioSection.Recent -> stringResource(
            when (section) {
                ScenarioSection.Recent.TODAY -> R.string.item_scenario_section_today
                ScenarioSection.Recent.YESTERDAY -> R.string.item_scenario_last_used_yesterday
                ScenarioSection.Recent.THIS_WEEK -> R.string.item_scenario_section_this_week
                ScenarioSection.Recent.LAST_WEEK -> R.string.item_scenario_last_used_last_week
                ScenarioSection.Recent.THIS_MONTH -> R.string.item_scenario_section_this_month
                ScenarioSection.Recent.LAST_MONTH -> R.string.item_scenario_last_used_last_month
                ScenarioSection.Recent.OLDER -> R.string.item_scenario_section_older
                ScenarioSection.Recent.NEVER -> R.string.item_scenario_section_never
            }
        )

        ScenarioSection.MostUsed.NEVER -> stringResource(R.string.item_scenario_last_used_never)

        is ScenarioSection.MostUsed ->
            if (section.maxRuns == null) {
                stringResource(R.string.item_scenario_section_runs_min, numberText(section.minRuns))
            } else {
                stringResource(
                    R.string.item_scenario_section_runs_range,
                    numberText(section.minRuns),
                    numberText(section.maxRuns),
                )
            }
    }

private const val DAYS_PER_WEEK = 7
