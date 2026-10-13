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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.designsystem.R

import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds


sealed class TimeUnitDropdownItem(@StringRes title: Int) : DropdownItem(title) {
    data object Milliseconds : TimeUnitDropdownItem(R.string.ds_dropdown_label_time_unit_ms)
    data object Seconds : TimeUnitDropdownItem(R.string.ds_dropdown_label_time_unit_s)
    data object Minutes : TimeUnitDropdownItem(R.string.ds_dropdown_label_time_unit_min)
    data object Hours : TimeUnitDropdownItem(R.string.ds_dropdown_label_time_unit_h)
}

val timeUnitDropdownItems: List<TimeUnitDropdownItem> =
    listOf(
        TimeUnitDropdownItem.Milliseconds,
        TimeUnitDropdownItem.Seconds,
        TimeUnitDropdownItem.Minutes,
        TimeUnitDropdownItem.Hours,
    )

fun Long?.toDurationMs(unit: TimeUnitDropdownItem): Long =
    when {
        this == null -> -1
        unit == TimeUnitDropdownItem.Seconds -> this * 1.seconds.inWholeMilliseconds
        unit == TimeUnitDropdownItem.Minutes -> this * 1.minutes.inWholeMilliseconds
        unit == TimeUnitDropdownItem.Hours -> this * 1.hours.inWholeMilliseconds
        else -> this
    }

fun Long?.findAppropriateTimeUnit(): TimeUnitDropdownItem =
    when {
        this == null || this <= 0L -> TimeUnitDropdownItem.Milliseconds
        this % 1.hours.inWholeMilliseconds == 0L -> TimeUnitDropdownItem.Hours
        this % 1.minutes.inWholeMilliseconds == 0L -> TimeUnitDropdownItem.Minutes
        this % 1.seconds.inWholeMilliseconds == 0L -> TimeUnitDropdownItem.Seconds
        else -> TimeUnitDropdownItem.Milliseconds
    }

fun TimeUnitDropdownItem.formatDuration(durationMs: Long): String =
    when (this) {
        TimeUnitDropdownItem.Seconds -> durationMs / 1.seconds.inWholeMilliseconds
        TimeUnitDropdownItem.Minutes -> durationMs / 1.minutes.inWholeMilliseconds
        TimeUnitDropdownItem.Hours -> durationMs / 1.hours.inWholeMilliseconds
        else -> durationMs
    }.toString()
