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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.feature.smart.debugging.utils.formatDebugTimelineTimestamp

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [DebugReportTimelineFiltersScreen]. */
@OverlayViewModel
class DebugReportTimelineFiltersViewModel @Inject constructor(
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as DebugReportTimelineFiltersDestination

    private val filters: MutableStateFlow<Filters> = MutableStateFlow(args.currentFilters.toFilters())

    val uiState: StateFlow<DebugReportTimelineFiltersUiState> = filters
        .map(::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), toUiState(filters.value))

    /** Lower bound is kept strictly below the upper one, so the time range is never empty. */
    fun setTimeRange(lowerValueMs: Long, upperValueMs: Long) {
        if (args.reportDurationMs <= 0) return

        val lower = lowerValueMs.coerceIn(0, args.reportDurationMs - 1)
        val upper = upperValueMs.coerceIn(lower + 1, args.reportDurationMs)
        filters.update { it.copy(time = DebugReportTimelineFilter.Time(lowerBoundMs = lower, upperBoundMs = upper)) }
    }

    fun setShowImageEvents(show: Boolean) {
        filters.update { it.copy(image = it.image.copy(filterAll = !show)) }
    }

    fun setShowTriggerEvents(show: Boolean) {
        filters.update { it.copy(trigger = it.trigger.copy(filterAll = !show)) }
    }

    fun setShowHoldChecks(show: Boolean) {
        filters.update { it.copy(hold = it.hold.copy(showHoldChecks = show)) }
    }

    fun setShowReleases(show: Boolean) {
        filters.update { it.copy(hold = it.hold.copy(showReleases = show)) }
    }

    fun setEventsFilter(filter: DebugReportTimelineFilter.Events) {
        filters.update { current ->
            when (filter) {
                is DebugReportTimelineFilter.Events.Image ->
                    current.copy(image = current.image.copy(filteredIds = filter.filteredIds))
                is DebugReportTimelineFilter.Events.Trigger ->
                    current.copy(trigger = current.trigger.copy(filteredIds = filter.filteredIds))
            }
        }
    }

    fun getImageEventsFilter(): DebugReportTimelineFilter.Events.Image =
        filters.value.image

    fun getTriggerEventsFilter(): DebugReportTimelineFilter.Events.Trigger =
        filters.value.trigger

    fun getFilters(): List<DebugReportTimelineFilter> =
        filters.value.let { listOf(it.time, it.image, it.trigger, it.hold) }

    private fun List<DebugReportTimelineFilter>.toFilters(): Filters {
        val time = filterIsInstance<DebugReportTimelineFilter.Time>().firstOrNull()
        val lower = time?.lowerBoundMs ?: 0
        val upper = (time?.upperBoundMs ?: args.reportDurationMs).coerceAtLeast(lower + 1)

        return Filters(
            time = DebugReportTimelineFilter.Time(lowerBoundMs = lower, upperBoundMs = upper),
            image = filterIsInstance<DebugReportTimelineFilter.Events.Image>().firstOrNull()
                ?: DebugReportTimelineFilter.Events.Image(),
            trigger = filterIsInstance<DebugReportTimelineFilter.Events.Trigger>().firstOrNull()
                ?: DebugReportTimelineFilter.Events.Trigger(),
            hold = filterIsInstance<DebugReportTimelineFilter.Hold>().firstOrNull()
                ?: DebugReportTimelineFilter.Hold(),
        )
    }

    private fun toUiState(filters: Filters): DebugReportTimelineFiltersUiState =
        DebugReportTimelineFiltersUiState(
            time = DebugReportTimeFilterUiState(
                durationMs = args.reportDurationMs,
                lowerValueMs = filters.time.lowerBoundMs,
                upperValueMs = filters.time.upperBoundMs,
                lowerValueText = filters.time.lowerBoundMs.formatDebugTimelineTimestamp(),
                upperValueText = filters.time.upperBoundMs.formatDebugTimelineTimestamp(),
                isRangeSelectable = args.reportDurationMs > 0,
            ),
            imageEvents = filters.image.toUiState(),
            triggerEvents = filters.trigger.toUiState(),
            hold =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) DebugReportHoldFilterUiState(
                    showHoldChecks = filters.hold.showHoldChecks,
                    showReleases = filters.hold.showReleases,
                )
                else null,
        )

    private fun DebugReportTimelineFilter.Events.toUiState(): DebugReportEventsFilterUiState =
        DebugReportEventsFilterUiState(
            isShown = !filterAll,
            filteredCount = if (filterAll) 0 else filteredIds.size,
        )

    private data class Filters(
        val time: DebugReportTimelineFilter.Time,
        val image: DebugReportTimelineFilter.Events.Image,
        val trigger: DebugReportTimelineFilter.Events.Trigger,
        val hold: DebugReportTimelineFilter.Hold,
    )
}
