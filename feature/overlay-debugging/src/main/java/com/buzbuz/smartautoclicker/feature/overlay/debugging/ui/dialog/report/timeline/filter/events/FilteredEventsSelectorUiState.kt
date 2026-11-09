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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter.events

import androidx.annotation.StringRes

/**
 * Ui state of the [FilteredEventsSelectorDialog].
 *
 * @param title the type of events selected, Image or Trigger.
 * @param items the events of the scenario of the last debug report, empty if there is none.
 */
data class FilteredEventsSelectorUiState(
    @param:StringRes val title: Int,
    val items: List<FilteredEventsSelectorItem>,
)

/** @param eventState true if the occurrences of the event are shown in the timeline, false if they are filtered. */
data class FilteredEventsSelectorItem(
    val eventId: Long,
    val eventName: String,
    val eventState: Boolean,
)
