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
package com.buzbuz.smartautoclicker.feature.launcher.domain.formatters

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.dumbScenarioSummaryText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.smartScenarioSummaryText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.countText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.numberText
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

/** The content of the scenario, in one line. */
@Composable
internal fun scenarioSummaryText(item: ScenarioItem): String =
    when (item) {
        is ScenarioItem.Smart -> smartScenarioSummaryText(eventCount = item.eventCount, groupCount = item.groups.size)
        is ScenarioItem.Dumb -> dumbScenarioSummaryText(actionCount = item.actionCount, repeatCount = item.repeatCount)
    }

/** The number of times the scenario has been started. */
@Composable
internal fun runCountText(count: Long): String =
    countText(R.plurals.item_scenario_run_count, count)

/** When the scenario stops by itself. */
@Composable
internal fun maxDurationText(durationMin: Int): String {
    val duration = splitDuration(durationMin)
    val hours = numberText(duration.hours.toLong())
    val minutes = numberText(duration.minutes.toLong())

    return stringResource(
        R.string.item_desc_dumb_scenario_max_duration,
        when {
            duration.hours == 0 -> stringResource(R.string.item_scenario_duration_minutes, minutes)
            duration.minutes == 0 -> stringResource(R.string.item_scenario_duration_hours, hours)
            else -> stringResource(R.string.item_scenario_duration_hours_minutes, hours, minutes)
        },
    )
}

/** When the scenario was started for the last time, relatively to now. */
@Composable
internal fun lastUsedText(timestamp: Long): String =
    when (val lastUsed = getLastUsed(timestamp, now = System.currentTimeMillis(), timeZone = TimeZone.getDefault())) {
        LastUsed.Never -> stringResource(R.string.item_scenario_last_used_never)
        is LastUsed.Minutes ->
            pluralStringResource(R.plurals.item_scenario_last_used_minutes, lastUsed.count, lastUsed.count)
        is LastUsed.Hours ->
            pluralStringResource(R.plurals.item_scenario_last_used_hours, lastUsed.count, lastUsed.count)
        LastUsed.Yesterday -> stringResource(R.string.item_scenario_last_used_yesterday)
        is LastUsed.Days ->
            pluralStringResource(R.plurals.item_scenario_last_used_days, lastUsed.count, lastUsed.count)
        LastUsed.LastWeek -> stringResource(R.string.item_scenario_last_used_last_week)
        is LastUsed.Weeks ->
            pluralStringResource(R.plurals.item_scenario_last_used_weeks, lastUsed.count, lastUsed.count)
        LastUsed.LastMonth -> stringResource(R.string.item_scenario_last_used_last_month)
        is LastUsed.Months ->
            pluralStringResource(R.plurals.item_scenario_last_used_months, lastUsed.count, lastUsed.count)
        LastUsed.OverAYear -> stringResource(R.string.item_scenario_last_used_over_a_year)
    }

/** How long ago a scenario was started for the last time. */
internal sealed interface LastUsed {
    data object Never : LastUsed
    data class Minutes(val count: Int) : LastUsed
    data class Hours(val count: Int) : LastUsed
    data object Yesterday : LastUsed
    data class Days(val count: Int) : LastUsed
    data object LastWeek : LastUsed
    data class Weeks(val count: Int) : LastUsed
    data object LastMonth : LastUsed
    data class Months(val count: Int) : LastUsed
    data object OverAYear : LastUsed
}

/** @param timestamp the last start of the scenario, 0 if it was never started. */
internal fun getLastUsed(timestamp: Long, now: Long, timeZone: TimeZone): LastUsed {
    if (timestamp == 0L) return LastUsed.Never

    val elapsedMs = now - timestamp
    if (elapsedMs < MILLIS_PER_HOUR) {
        // Never less than one minute, including when the device clock has been moved back since the last start
        return LastUsed.Minutes((elapsedMs / MILLIS_PER_MINUTE).coerceAtLeast(1).toInt())
    }

    val days = getDaysBetween(timestamp, now, timeZone)
    return when {
        days == 0 -> LastUsed.Hours((elapsedMs / MILLIS_PER_HOUR).toInt())
        days == 1 -> LastUsed.Yesterday
        days < 7 -> LastUsed.Days(days)
        days < 14 -> LastUsed.LastWeek
        days < 30 -> LastUsed.Weeks(days / 7)
        days < 60 -> LastUsed.LastMonth
        days < 365 -> LastUsed.Months(days / 30)
        else -> LastUsed.OverAYear
    }
}

/** @return the number of midnights between two timestamps, as a day doesn't always last 24 hours. */
internal fun getDaysBetween(start: Long, end: Long, timeZone: TimeZone): Int {
    val elapsedMs = getStartOfDay(end, timeZone).timeInMillis - getStartOfDay(start, timeZone).timeInMillis
    return (elapsedMs / MILLIS_PER_DAY.toDouble()).roundToInt()
}

internal fun getStartOfDay(timestamp: Long, timeZone: TimeZone): Calendar =
    Calendar.getInstance(timeZone).apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

internal data class DurationParts(val hours: Int, val minutes: Int)

internal fun splitDuration(durationMin: Int): DurationParts =
    DurationParts(hours = durationMin / MINUTES_PER_HOUR, minutes = durationMin % MINUTES_PER_HOUR)

private const val MINUTES_PER_HOUR = 60
private const val MILLIS_PER_MINUTE = 60_000L
private const val MILLIS_PER_HOUR = 3_600_000L
private const val MILLIS_PER_DAY = 86_400_000L
