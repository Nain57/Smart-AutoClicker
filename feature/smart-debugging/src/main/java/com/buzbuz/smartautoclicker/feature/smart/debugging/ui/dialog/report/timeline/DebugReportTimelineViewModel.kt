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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.domain.IRepository
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.Notification
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SetText
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.getConfiguredDurationMs
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportHoldReleaseReason
import com.buzbuz.smartautoclicker.feature.smart.debugging.R
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFilter
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.shouldFilter
import com.buzbuz.smartautoclicker.feature.smart.debugging.utils.findWithId
import com.buzbuz.smartautoclicker.feature.smart.debugging.utils.formatDebugDuration
import com.buzbuz.smartautoclicker.feature.smart.debugging.utils.formatDebugTimelineTimestamp

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject


@OptIn(ExperimentalCoroutinesApi::class)
class DebugReportTimelineViewModel @Inject constructor(
    @ApplicationContext context: Context,
    debuggingRepository: DebuggingRepository,
    smartRepository: IRepository,
) : ViewModel() {

    /** The scenario referenced by the last debug report. Null if not found or no reports. */
    private val scenario: Flow<Scenario?> = debuggingRepository.getLastReportOverview().map { overview ->
        overview?.scenarioId?.let { id -> smartRepository.getScenario(id) }
    }

    /** The image events of the scenario referenced by the last debug report. Null if not found or no reports. */
    private val screenEvents: Flow<List<ScreenEvent>?> = scenario.flatMapLatest { scenario ->
        scenario?.id?.databaseId?.let { dbId -> smartRepository.getScreenEventsFlow(dbId) } ?: flowOf(null)
    }

    /** The trigger events of the scenario referenced by the last debug report. Null if not found or no reports. */
    private val triggerEvents: Flow<List<TriggerEvent>?> = scenario.flatMapLatest { scenario ->
        scenario?.id?.databaseId?.let { dbId -> smartRepository.getTriggerEventsFlow(dbId) } ?: flowOf(null)
    }

    /** List of filters applied to the timeline. empty by default. */
    private val filters: MutableStateFlow<List<DebugReportTimelineFilter>> = MutableStateFlow(emptyList())

    /** The occurrences of events while the scenario was running. Null if not found or no reports. */
    private val eventsOccurrences: Flow<List<DebugReportEventOccurrence>?> =
        debuggingRepository.getLastReportEventsOccurrences()


    val uiState: StateFlow<DebugReportTimelineUiState> =
        combine(eventsOccurrences, screenEvents, triggerEvents, filters) { occurrences, screenEvts, trigEvts, userFilters ->
            occurrences.toUiState(context, screenEvts, trigEvts, userFilters)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DebugReportTimelineUiState.Loading,
        )

    fun setFilters(timelineFilters: List<DebugReportTimelineFilter>) {
        filters.update { timelineFilters }
    }

    fun getFilters(): List<DebugReportTimelineFilter> = filters.value

    private fun List<DebugReportEventOccurrence>?.toUiState(
        context: Context,
        screenEvents: List<ScreenEvent>?,
        trigEvents: List<TriggerEvent>?,
        filters: List<DebugReportTimelineFilter>,
    ): DebugReportTimelineUiState {
        if (this == null || screenEvents == null || trigEvents == null) return DebugReportTimelineUiState.NotAvailable

        val items = toUiStateItems(context, screenEvents, trigEvents, filters)

        return if (isEmpty()) DebugReportTimelineUiState.Empty
        else DebugReportTimelineUiState.Available(
            eventsOccurrences = items,
            durationMs = last().relativeTimestampMs,
        )
    }

    private fun List<DebugReportEventOccurrence>.toUiStateItems(
        context: Context,
        screenEvents: List<ScreenEvent>,
        trigEvents: List<TriggerEvent>,
        filters: List<DebugReportTimelineFilter>,
    ): List<DebugReportTimelineEventOccurrenceItem> {
        var cumulativeDurationMs = 0L

        return mapIndexedNotNull { index, occurrence ->
            val event = when (occurrence) {
                is DebugReportEventOccurrence.ScreenEvent -> screenEvents.findWithId(occurrence.eventId)
                is DebugReportEventOccurrence.TriggerEvent -> trigEvents.findWithId(occurrence.eventId)
                is DebugReportEventOccurrence.HeldEventCheck.Screen -> screenEvents.findWithId(occurrence.eventId)
                is DebugReportEventOccurrence.HeldEventCheck.Trigger -> trigEvents.findWithId(occurrence.eventId)
            } ?: return@mapIndexedNotNull null

            // The occurrences are displayed filtered, but the cumulative duration always counts the whole run.
            val actions =
                if (occurrence is DebugReportEventOccurrence.HeldEventCheck) emptyList()
                else event.actions.toUiStateItems(context) { actionDurationMs ->
                    cumulativeDurationMs += actionDurationMs
                    cumulativeDurationMs
                }

            if (filters.shouldFilter(occurrence))
                return@mapIndexedNotNull null

            DebugReportTimelineEventOccurrenceItem(
                id = index,
                scenarioId = event.scenarioId.databaseId,
                eventName = event.name,
                eventNameIconRes = occurrence.getEventNameIconRes(),
                cardColorRes = occurrence.getCardColorRes(),
                hasDetails = occurrence.hasDetails(),
                timeText = occurrence.relativeTimestampMs.formatDebugTimelineTimestamp(),
                occurrenceText = occurrence.getOccurrenceText(context),
                conditionsText = occurrence.conditionsResults.getConditionFulfilledText(context, event.conditions),
                actions = actions,
                occurrence = occurrence,
            )
        }
    }

    private fun List<Action>.toUiStateItems(
        context: Context,
        onDuration: (Long) -> Long,
    ): List<DebugReportTimelineEventActionItem> =
        mapIndexed { index, action ->
            val durationMs = action.getConfiguredDurationMs()
            DebugReportTimelineEventActionItem(
                id = index,
                iconRes = action.getDebugIconRes(),
                durationText = durationMs.formatDebugDuration(),
                cumulativeDurationText = context.getString(
                    R.string.item_action_cumulative_duration,
                    onDuration(durationMs).formatDebugDuration(),
                ),
            )
        }

    private fun <T : DebugReportEventOccurrence> T.getOccurrenceText(context: Context) : String {
        val occurrenceText = when (this) {
            is DebugReportEventOccurrence.ScreenEvent ->
                context.getString(R.string.item_event_occurrence_frame_number, frameNumber)
            is DebugReportEventOccurrence.HeldEventCheck.Screen ->
                context.getString(R.string.item_event_occurrence_frame_number, frameNumber)
            is DebugReportEventOccurrence.TriggerEvent,
            is DebugReportEventOccurrence.HeldEventCheck.Trigger ->
                context.getString(R.string.item_event_occurrence_trigger)
        }

        if (this !is DebugReportEventOccurrence.HeldEventCheck) return occurrenceText

        val holdText = releaseReason?.let { reason ->
            context.getString(R.string.item_event_occurrence_released, context.getString(reason.getDisplayNameRes()))
        } ?: context.getString(R.string.item_event_occurrence_hold_duration, holdDurationMs / 1000f)

        return context.getString(R.string.item_event_occurrence_held_check, occurrenceText, holdText)
    }

    @DrawableRes
    private fun DebugReportEventOccurrence.getEventNameIconRes(): Int =
        when (this) {
            is DebugReportEventOccurrence.ScreenEvent -> R.drawable.ic_screen_event
            is DebugReportEventOccurrence.TriggerEvent -> R.drawable.ic_trigger_event
            is DebugReportEventOccurrence.HeldEventCheck -> R.drawable.ic_hold_touch
        }

    @ColorRes
    private fun DebugReportEventOccurrence.getCardColorRes(): Int =
        when {
            this !is DebugReportEventOccurrence.HeldEventCheck -> R.color.debug_timeline_event_color
            isHeld -> R.color.debug_timeline_hold_color
            else -> R.color.debug_timeline_release_color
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
            else -> context.getString(R.string.item_event_occurrence_several_condition_processed, size)
        }

    @DrawableRes
    private fun Action.getDebugIconRes(): Int =
        when (this) {
            is Click -> R.drawable.ic_click
            is Gesture -> R.drawable.ic_gesture
            is Pause -> R.drawable.ic_wait
            is Intent -> R.drawable.ic_intent
            is ToggleEvent ->  R.drawable.ic_toggle_event
            is ChangeCounter -> R.drawable.ic_change_counter
            is Notification -> R.drawable.ic_action_notification
            is SetText -> R.drawable.ic_action_set_text
            is SystemAction -> R.drawable.ic_action_system
        }
}
