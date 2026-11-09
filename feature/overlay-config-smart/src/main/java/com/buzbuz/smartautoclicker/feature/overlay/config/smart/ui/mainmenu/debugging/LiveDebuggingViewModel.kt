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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.debugging

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action

import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveHeldEvent
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugLiveDetectionResultUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.collections.toMutableList
import kotlin.time.Duration.Companion.milliseconds

@OverlayViewModel
class LiveDebuggingViewModel @Inject constructor(
    @ApplicationContext context: Context,
    debuggingRepository: DebuggingRepository,
    debugDetectionResultUseCase: GetDebugLiveDetectionResultUseCase,
) : ViewModel() {

    /** Tells if the current detection is running in debug mode. */
    val isDebugging = debuggingRepository.isLiveDebugging

    /** The info on the last positive detection. */
    val debugLastPositive: Flow<LiveDebuggingUiState?> = debugDetectionResultUseCase
        .invoke(minDisplayDuration = POSITIVE_VALUE_DISPLAY_TIMEOUT_MS)
        .combine(isDebugging) { results, isDebugging -> if (isDebugging) results else null }
        .map { result -> result?.toLastPositiveDebugInfo(context) }

    /** The text describing the event currently holding a pointer on the screen. Null if nothing is held. */
    val debugHeldEvent: Flow<String?> = debuggingRepository.heldEvent
        .combine(isDebugging) { heldEvent, isDebugging -> if (isDebugging) heldEvent else null }
        .map { heldEvent -> heldEvent?.toHeldEventText(context) }

    /** The visibility of each part of the debug view, as set by the user. */
    val displayConfig: Flow<LiveDebuggingDisplayConfig> = combine(
        debuggingRepository.isDebugViewEventStatsShown,
        debuggingRepository.isDebugViewActionsShown,
        debuggingRepository.isDebugViewHeldFingerShown,
    ) { showEventStats, showActions, showHeldFinger ->
        LiveDebuggingDisplayConfig(
            showEventStats = showEventStats,
            showActions = showActions,
            showHeldFinger = showHeldFinger,
        )
    }
}

private fun DebugLiveEventOccurrence.toLastPositiveDebugInfo(context: Context): LiveDebuggingUiState =
    LiveDebuggingUiState(
        eventIcon = event.getDebugIcon(),
        eventName = event.name,
        eventFulfilledCount = fulfilledCount.toString(),
        eventDuration = context.getDurationText(processingDurationMs),
        actions = event.actions.toActionItems(),
    )

private fun List<Action>.toActionItems(): List<LiveDebuggingActionsItem> =
    if (size <= 5) map { action -> LiveDebuggingActionsItem(action.getIconRes()) }
    else subList(0, 4)
        .map { action -> LiveDebuggingActionsItem(action.getIconRes()) }
        .toMutableList()
        .apply { add(LiveDebuggingActionsItem(R.drawable.ds_ic_more)) }

private fun DebugLiveHeldEvent.toHeldEventText(context: Context): String =
    "${event.name} - $holdDurationS${context.getString(R.string.dropdown_label_time_unit_s)}"

@DrawableRes
private fun Event.getDebugIcon(): Int =
    when (this) {
        is ScreenEvent -> R.drawable.ic_condition
        is TriggerEvent -> R.drawable.ic_trigger_event
    }

private fun Context.getDurationText(durationMs: Long): String =
    "$durationMs${getString(R.string.dropdown_label_time_unit_ms)}"

/** Delay before removing the last positive result display in debug. */
private val POSITIVE_VALUE_DISPLAY_TIMEOUT_MS = 1500.milliseconds