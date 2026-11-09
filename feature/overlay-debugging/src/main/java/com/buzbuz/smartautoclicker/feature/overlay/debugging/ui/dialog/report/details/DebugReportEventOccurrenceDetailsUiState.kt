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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.feature.overlay.debugging.R

/**
 * @param dialogTitle the name of the event of the occurrence, empty while it is loading.
 * @param pages the pages displayed for the occurrence. A single page is displayed without navigation.
 */
data class DebugReportEventOccurrenceUiState(
    val dialogTitle: String,
    val pages: List<DebugReportEventOccurrencePage>,
)

enum class DebugReportEventOccurrencePage(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    CONDITIONS(R.drawable.ic_condition, R.string.menu_item_debug_event_occurrence_conditions),
    EVENTS_STATE(R.drawable.ic_action_toggle_event, R.string.menu_item_debug_event_occurrence_events_state),
    COUNTERS(R.drawable.ic_action_change_counter, R.string.menu_item_debug_event_occurrence_counters),
}
