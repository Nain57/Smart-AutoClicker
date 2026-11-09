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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.reference

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.GetReferencedCountersUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.ReferencedCounter
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetTriggerConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getConditionIconRes

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** ViewModel for the [CounterReferenceDialog]. */
@OverlayViewModel
class CounterReferenceViewModel @Inject constructor(
    destination: OverlayDestination,
    getReferencedCountersUseCase: GetReferencedCountersUseCase,
    private val getActionUiItem: GetActionUiItemUseCase,
    private val getScreenConditionUiItem: GetScreenConditionUiItemUseCase,
    private val getTriggerConditionUiItem: GetTriggerConditionUiItemUseCase,
) : ViewModel() {

    private val args = destination as CounterReferenceDestination

    /** Null while loading. */
    val uiState: StateFlow<CounterReferenceUiState?> = getReferencedCountersUseCase()
        .map { counters ->
            val counter = counters.find { it.counter.counterName == args.counterName }
            CounterReferenceUiState(
                references = counter?.getReferences(args.type).orEmpty()
                    .map { it.toUiItem(getActionUiItem, getScreenConditionUiItem, getTriggerConditionUiItem) },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

private fun ReferencedCounter.getReferences(type: CounterReferencesType): Set<CounterReference> =
    when (type) {
        CounterReferencesType.READ -> readReferences
        CounterReferencesType.WRITE -> writeReferences
    }

private fun CounterReference.toUiItem(
    getActionUiItem: GetActionUiItemUseCase,
    getScreenConditionUiItem: GetScreenConditionUiItemUseCase,
    getTriggerConditionUiItem: GetTriggerConditionUiItemUseCase,
): CounterReferenceUiItem {
    val eventName = event.name
    val eventIcon = when (event) {
        is ScreenEvent -> R.drawable.ic_screen_event
        is TriggerEvent -> R.drawable.ic_trigger_event
    }

    return when (this) {
        is CounterReference.ActionElement -> {
            val item = getActionUiItem(action, event)
            CounterReferenceUiItem(
                elementIconRes = item.icon,
                elementName = item.name,
                eventIconRes = eventIcon,
                eventName = eventName,
                referenceDesc = item.description,
            )
        }

        is CounterReference.ConditionElement -> when (val cond = condition) {
            is ScreenCondition -> {
                val item = getScreenConditionUiItem(cond)
                CounterReferenceUiItem(
                    elementIconRes = cond.getConditionIconRes(),
                    elementName = item.name,
                    eventIconRes = eventIcon,
                    eventName = eventName,
                    referenceDesc = item.thresholdText,
                )
            }

            is TriggerCondition -> {
                val item = getTriggerConditionUiItem(cond)
                CounterReferenceUiItem(
                    elementIconRes = item.icon,
                    elementName = item.name,
                    eventIconRes = eventIcon,
                    eventName = eventName,
                    referenceDesc = item.description,
                )
            }
        }
    }
}
