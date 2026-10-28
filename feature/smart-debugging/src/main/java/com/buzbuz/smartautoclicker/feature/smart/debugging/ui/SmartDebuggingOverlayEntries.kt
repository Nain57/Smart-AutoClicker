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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntriesBuilder
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.entry
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.conditiontry.TryImageConditionDestination
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.conditiontry.TryImageConditionScreen
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.eventtry.TryEventDestination
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.eventtry.TryEventScreen
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.DebugReportDestination
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.DebugReportScreen
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsDestination
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsScreen
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFiltersDestination
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFiltersScreen
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.events.FilteredEventsSelectorDestination
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.events.FilteredEventsSelectorScreen

import javax.inject.Inject

/** The UI of the overlay destinations of the smart scenario debugging. */
internal class SmartDebuggingOverlayEntries @Inject constructor(
    private val backStack: OverlayBackStack,
) : OverlayEntries {

    override fun OverlayEntriesBuilder.register() {
        entry<TryEventDestination> { destination ->
            TryEventScreen(backStack = backStack, destination = destination)
        }
        entry<TryImageConditionDestination> { destination ->
            TryImageConditionScreen(backStack = backStack, destination = destination)
        }
        entry<DebugReportDestination> {
            DebugReportScreen(backStack = backStack)
        }
        entry<DebugReportTimelineFiltersDestination> { destination ->
            DebugReportTimelineFiltersScreen(backStack = backStack, destination = destination)
        }
        entry<FilteredEventsSelectorDestination> { destination ->
            FilteredEventsSelectorScreen(backStack = backStack, destination = destination)
        }
        entry<DebugReportEventOccurrenceDetailsDestination> { destination ->
            DebugReportEventOccurrenceDetailsScreen(backStack = backStack, destination = destination)
        }
    }
}
