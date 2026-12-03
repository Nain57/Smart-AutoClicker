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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.numberText

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Part of the sorted list of scenarios. With the same sort, the sections are ordered as the scenarios. */
sealed interface ScenarioSection {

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

fun getNameSection(name: String): ScenarioSection.Name {
    val codePoint = if (name.isEmpty()) null else name.codePointAt(0)
    return ScenarioSection.Name(
        initial =
            if (codePoint == null || !Character.isLetter(codePoint)) null
            else String(Character.toChars(Character.toUpperCase(codePoint)))
    )
}

/**
 * @param timestamp the last start of the scenario, 0 if it was never started.
 * @param locale defines the first day of the week.
 */
fun getRecentSection(timestamp: Long, now: Long, timeZone: TimeZone, locale: Locale): ScenarioSection.Recent {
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

fun getMostUsedSection(startCount: Long): ScenarioSection.MostUsed =
    ScenarioSection.MostUsed.entries.firstOrNull { section -> startCount >= section.minRuns }
        ?: ScenarioSection.MostUsed.NEVER

/** @return the midnight of the day of [timestamp] in [timeZone]. */
fun getStartOfDay(timestamp: Long, timeZone: TimeZone): Calendar =
    Calendar.getInstance(timeZone).apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

private fun Calendar.copy(block: Calendar.() -> Unit): Calendar =
    (clone() as Calendar).apply(block)

@Composable
fun scenarioSectionText(section: ScenarioSection): String =
    when (section) {
        is ScenarioSection.Name -> section.initial ?: "#"

        is ScenarioSection.Recent -> stringResource(
            when (section) {
                ScenarioSection.Recent.TODAY -> R.string.ds_scenario_section_today
                ScenarioSection.Recent.YESTERDAY -> R.string.ds_scenario_section_yesterday
                ScenarioSection.Recent.THIS_WEEK -> R.string.ds_scenario_section_this_week
                ScenarioSection.Recent.LAST_WEEK -> R.string.ds_scenario_section_last_week
                ScenarioSection.Recent.THIS_MONTH -> R.string.ds_scenario_section_this_month
                ScenarioSection.Recent.LAST_MONTH -> R.string.ds_scenario_section_last_month
                ScenarioSection.Recent.OLDER -> R.string.ds_scenario_section_older
                ScenarioSection.Recent.NEVER -> R.string.ds_scenario_section_never
            }
        )

        ScenarioSection.MostUsed.NEVER -> stringResource(R.string.ds_scenario_section_never_used)

        is ScenarioSection.MostUsed ->
            if (section.maxRuns == null) {
                stringResource(R.string.ds_scenario_section_runs_min, numberText(section.minRuns))
            } else {
                stringResource(
                    R.string.ds_scenario_section_runs_range,
                    numberText(section.minRuns),
                    numberText(section.maxRuns),
                )
            }
    }

private const val DAYS_PER_WEEK = 7
