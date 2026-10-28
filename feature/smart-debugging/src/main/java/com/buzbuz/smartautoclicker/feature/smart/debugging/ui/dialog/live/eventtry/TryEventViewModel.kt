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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.eventtry

import android.content.Context
import androidx.annotation.DrawableRes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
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
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventOccurrence
import com.buzbuz.smartautoclicker.feature.smart.debugging.R
import com.buzbuz.smartautoclicker.feature.smart.debugging.domain.usecase.TryElementUseCase
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.uistate.EventResultUiState
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.uistate.ScreenConditionResultUiState
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.uistate.TryEventActionsItem
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.uistate.mapping.toConditionUiState

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** ViewModel for the [TryEventScreen]. The try is started once created, and stopped once cleared. */
@OverlayViewModel
class TryEventViewModel @Inject constructor(
    @ApplicationContext context: Context,
    destination: OverlayDestination,
    private val tryElement: TryElementUseCase,
) : ViewModel() {

    private val args = destination as TryEventDestination

    private val isOverlayVisible: MutableStateFlow<Boolean> = MutableStateFlow(true)

    val uiState: StateFlow<TryEventUiState> = combine(
        tryElement.results(minDisplayDuration = POSITIVE_VALUE_DISPLAY_TIMEOUT),
        isOverlayVisible,
    ) { result, visible ->
        TryEventUiState(result = result?.toUiState(context), isOverlayVisible = visible)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TryEventUiState())

    init {
        viewModelScope.launch { tryElement.tryEvent(context, args.scenario, args.event) }
    }

    fun stopTry() {
        tryElement.stop()
    }

    fun toggleOverlayVisibility() {
        isOverlayVisible.value = !isOverlayVisible.value
    }

    override fun onCleared() {
        tryElement.stop()
    }
}

private fun DebugLiveEventOccurrence.toUiState(context: Context): EventResultUiState =
    EventResultUiState(
        eventIcon = event.getDebugIcon(),
        eventFulfilled = fulfilled,
        eventName = event.name,
        eventConditionOperator = event.getConditionOperatorText(context),
        eventDuration = context.getDurationText(processingDurationMs),
        actions = event.actions.toActionItems(),
        detectionResults = conditionsResults.toUiState(),
    )

private fun List<DebugLiveEventConditionResult>.toUiState(): List<ScreenConditionResultUiState> =
    mapNotNull { result -> (result as? DebugLiveEventConditionResult.Screen)?.toConditionUiState() }

private fun List<Action>.toActionItems(): List<TryEventActionsItem> =
    if (size <= MAX_DISPLAYED_ACTIONS) map { action -> TryEventActionsItem(action.getDebugIcon()) }
    else subList(0, MAX_DISPLAYED_ACTIONS - 1)
        .map { action -> TryEventActionsItem(action.getDebugIcon()) }
        .plus(TryEventActionsItem(R.drawable.ic_more))

@DrawableRes
private fun Event.getDebugIcon(): Int =
    when (this) {
        is ScreenEvent -> R.drawable.ic_condition
        is TriggerEvent -> R.drawable.ic_trigger_event
    }

@DrawableRes
private fun Action.getDebugIcon(): Int =
    when (this) {
        is ChangeCounter -> R.drawable.ic_change_counter
        is Click -> R.drawable.ic_click
        is Intent -> R.drawable.ic_intent
        is Notification -> R.drawable.ic_action_notification
        is Pause -> R.drawable.ic_wait
        is SetText -> R.drawable.ic_action_set_text
        is Gesture -> R.drawable.ic_gesture
        is SystemAction -> R.drawable.ic_action_system
        is ToggleEvent -> R.drawable.ic_toggle_event
    }

private fun Event.getConditionOperatorText(context: Context): String =
    when (conditionOperator) {
        AND -> context.getString(R.string.condition_operator_and)
        OR -> context.getString(R.string.condition_operator_or)
        else -> ""
    }

private fun Context.getDurationText(durationMs: Long): String =
    "$durationMs${getString(R.string.dropdown_label_time_unit_ms)}"

/** Above this count, the last displayed action icon is replaced by a "more" icon. */
private const val MAX_DISPLAYED_ACTIONS = 5
/** Delay before removing the last positive result display in debug. */
private val POSITIVE_VALUE_DISPLAY_TIMEOUT = 1500.milliseconds
