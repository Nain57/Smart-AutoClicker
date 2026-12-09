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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportHoldReleaseReason
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetLastReportScenarioUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFilter
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter.shouldFilter
import com.buzbuz.smartautoclicker.feature.overlay.debugging.utils.findWithId
import com.buzbuz.smartautoclicker.feature.overlay.debugging.utils.formatDebugTimelineTimestamp
import com.buzbuz.smartautoclicker.feature.overlay.debugging.utils.getDebugIconRes

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject


/** ViewModel for the [DebugReportTimelinePage]. */
@OverlayViewModel
class DebugReportTimelineViewModel @Inject constructor(
    @ApplicationContext context: Context,
    debuggingRepository: DebuggingRepository,
    getLastReportScenario: GetLastReportScenarioUseCase,
) : ViewModel() {

    /** The scenario referenced by the last debug report. Null if not found or no reports. */
    private val scenario: Flow<Scenario?> = getLastReportScenario.scenario()

    /** The events of the scenario referenced by the last debug report. Null if not found or no reports. */
    private val events: Flow<List<Event>?> = getLastReportScenario.events()

    /** List of filters applied to the timeline. empty by default. */
    private val filters: MutableStateFlow<List<DebugReportTimelineFilter>> = MutableStateFlow(emptyList())

    /** The occurrences of events while the scenario was running. Null if not found or no reports. */
    private val eventsOccurrences: Flow<List<DebugReportEventOccurrence>?> =
        debuggingRepository.getLastReportEventsOccurrences()


    val uiState: StateFlow<DebugReportTimelineUiState> =
        combine(eventsOccurrences, scenario, events, filters) { occurrences, scenario, events, userFilters ->
            occurrences.toUiState(context, scenario, events, userFilters)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DebugReportTimelineUiState.Loading,
        )

    fun setFilters(timelineFilters: List<DebugReportTimelineFilter>) {
        filters.update { timelineFilters }
    }

    fun getFilters(): List<DebugReportTimelineFilter> = filters.value

    /** @return the duration of the last debug report, or 0 if it isn't available. */
    fun getReportDurationMs(): Long =
        (uiState.value as? DebugReportTimelineUiState.Available)?.durationMs ?: 0L

    private fun List<DebugReportEventOccurrence>?.toUiState(
        context: Context,
        scenario: Scenario?,
        events: List<Event>?,
        filters: List<DebugReportTimelineFilter>,
    ): DebugReportTimelineUiState {
        if (this == null || scenario == null || events == null) return DebugReportTimelineUiState.NotAvailable

        val items = toUiStateItems(context, scenario.id.databaseId, events, filters)

        return if (isEmpty()) DebugReportTimelineUiState.Empty
        else DebugReportTimelineUiState.Available(
            eventsOccurrences = items,
            durationMs = last().relativeTimestampMs,
        )
    }

    private fun List<DebugReportEventOccurrence>.toUiStateItems(
        context: Context,
        scenarioId: Long,
        events: List<Event>,
        filters: List<DebugReportTimelineFilter>,
    ): List<DebugReportTimelineEventOccurrenceItem> =
        mapIndexedNotNull { index, occurrence ->
            if (filters.shouldFilter(occurrence))
                return@mapIndexedNotNull null

            val event = events.findWithId(occurrence.eventId) ?: return@mapIndexedNotNull null

            DebugReportTimelineEventOccurrenceItem(
                id = index,
                scenarioId = scenarioId,
                eventName = event.name,
                eventNameIconRes = occurrence.getEventNameIconRes(),
                kind = occurrence.getKind(),
                hasDetails = occurrence.hasDetails(),
                timeText = occurrence.relativeTimestampMs.formatDebugTimelineTimestamp(),
                occurrenceText = occurrence.getOccurrenceText(context),
                conditionsText = occurrence.conditionsResults.getConditionFulfilledText(context, event.conditions),
                actions =
                    if (occurrence is DebugReportEventOccurrence.HeldEventCheck) emptyList()
                    else event.actions.toUiStateItems(),
                occurrence = occurrence,
            )
        }

    private fun List<Action>.toUiStateItems(): List<DebugReportTimelineEventActionItem> =
        mapIndexed { index, action ->
            DebugReportTimelineEventActionItem(
                id = index,
                iconRes = action.getDebugIconRes(),
            )
        }

    private fun DebugReportEventOccurrence.getOccurrenceText(context: Context) : String {
        val occurrenceText = context.getString(R.string.item_event_occurrence_frame_number, frameNumber)

        if (this !is DebugReportEventOccurrence.HeldEventCheck) return occurrenceText

        val holdText = releaseReason?.let { reason ->
            context.getString(R.string.item_event_occurrence_released, context.getString(reason.getDisplayNameRes()))
        } ?: context.getString(R.string.item_event_occurrence_hold_duration, holdDurationMs / 1000f)

        return context.getString(R.string.item_event_occurrence_held_check, occurrenceText, holdText)
    }

    @DrawableRes
    private fun DebugReportEventOccurrence.getEventNameIconRes(): Int =
        when (this) {
            is DebugReportEventOccurrence.Event -> R.drawable.ic_screen_event
            is DebugReportEventOccurrence.HeldEventCheck -> R.drawable.ic_hold_touch
        }

    private fun DebugReportEventOccurrence.getKind(): DebugReportTimelineOccurrenceKind =
        when {
            this !is DebugReportEventOccurrence.HeldEventCheck -> DebugReportTimelineOccurrenceKind.EVENT
            isHeld -> DebugReportTimelineOccurrenceKind.HOLD
            else -> DebugReportTimelineOccurrenceKind.RELEASE
        }

    /** Only holds and unfulfilled releases have conditions results worth detailing, other releases have nothing more to display. */
    private fun DebugReportEventOccurrence.hasDetails(): Boolean =
        this !is DebugReportEventOccurrence.HeldEventCheck ||
                isHeld || releaseReason == DebugReportHoldReleaseReason.UNFULFILLED

    @StringRes
    private fun DebugReportHoldReleaseReason.getDisplayNameRes(): Int =
        when (this) {
            DebugReportHoldReleaseReason.UNFULFILLED -> R.string.item_event_occurrence_release_reason_unfulfilled
            DebugReportHoldReleaseReason.ACTIONS_COMPLETED ->
                R.string.item_event_occurrence_release_reason_actions_completed
            DebugReportHoldReleaseReason.DURATION_ELAPSED ->
                R.string.item_event_occurrence_release_reason_duration_elapsed
            DebugReportHoldReleaseReason.INTERRUPTED -> R.string.item_event_occurrence_release_reason_interrupted
            DebugReportHoldReleaseReason.EVENT_DISABLED -> R.string.item_event_occurrence_release_reason_event_disabled
            DebugReportHoldReleaseReason.OTHER_EVENT -> R.string.item_event_occurrence_release_reason_other_event
            DebugReportHoldReleaseReason.SCREEN_ROTATION -> R.string.item_event_occurrence_release_reason_screen_rotation
            DebugReportHoldReleaseReason.SCENARIO_STOPPED -> R.string.item_event_occurrence_release_reason_scenario_stopped
        }

    private fun <T : DebugReportConditionResult> List<T>.getConditionFulfilledText(
        context: Context,
        conditions: List<Condition>,
    ): String =
        when (size) {
            0 -> ""
            1 -> context.getString(
                if (first().isFulFilled) R.string.item_event_occurrence_one_condition_fulfilled
                else R.string.item_event_occurrence_one_condition_unfulfilled,
                conditions.findWithId(first().conditionId)?.name ?: "",
            )
            else -> context.resources.getQuantityString(
                R.plurals.item_event_occurrence_several_condition_processed,
                size,
                size,
            )
        }
}
