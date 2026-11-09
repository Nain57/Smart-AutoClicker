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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter

/**
 * Ui state of the [DebugReportTimelineFiltersDialog].
 *
 * @param hold the state of the gesture hold filters, null when gestures can't be held on this device.
 */
data class DebugReportTimelineFiltersUiState(
    val time: DebugReportTimeFilterUiState,
    val imageEvents: DebugReportEventsFilterUiState,
    val triggerEvents: DebugReportEventsFilterUiState,
    val hold: DebugReportHoldFilterUiState?,
)

/**
 * Ui state for the time filter, selecting a range between 0 and [durationMs].
 *
 * @param isRangeSelectable false when the report is too short to select a range in it.
 */
data class DebugReportTimeFilterUiState(
    val durationMs: Long,
    val lowerValueMs: Long,
    val upperValueMs: Long,
    val lowerValueText: String,
    val upperValueText: String,
    val isRangeSelectable: Boolean,
)

/**
 * Ui state for an events filter, Image or Trigger.
 *
 * @param isShown true if the occurrences of these events are shown in the timeline. The selection of the filtered
 * events is only enabled in that case.
 * @param filteredCount the number of events filtered, 0 when they are all hidden.
 */
data class DebugReportEventsFilterUiState(
    val isShown: Boolean,
    val filteredCount: Int,
)

/** Ui state for the gesture hold filter. */
data class DebugReportHoldFilterUiState(
    val showHoldChecks: Boolean,
    val showReleases: Boolean,
)
