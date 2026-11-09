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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more

/**
 * State of the [MorePage].
 *
 * @param countersDescription the description of the counters field, with the number of counters.
 * @param isDebugViewEnabled true if the debug view is displayed while detecting.
 * @param isDebugReportEnabled true if a debug report is generated while detecting.
 * @param isDebugReportAvailable true if a debug report can be displayed.
 */
data class MoreUiState(
    val countersDescription: String,
    val isDebugViewEnabled: Boolean,
    val isDebugReportEnabled: Boolean,
    val isDebugReportAvailable: Boolean,
)
