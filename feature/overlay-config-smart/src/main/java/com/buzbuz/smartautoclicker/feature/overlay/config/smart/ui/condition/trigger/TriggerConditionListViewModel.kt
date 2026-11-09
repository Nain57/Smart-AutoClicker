/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability.IsTriggerConditionCopyAvailableUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetTriggerConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.selection.TriggerConditionType

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [TriggerConditionListScreen]. The event edition must be started before creating it. */
@OverlayViewModel
class TriggerConditionListViewModel @Inject constructor(
    isTriggerConditionCopyAvailableUseCase: IsTriggerConditionCopyAvailableUseCase,
    private val editionRepository: EditionRepository,
    private val getTriggerConditionUiItem: GetTriggerConditionUiItemUseCase,
) : ViewModel() {

    /** Null while loading. */
    val uiState: StateFlow<TriggerConditionListUiState?> = combine(
        editionRepository.editionState.editedEventTriggerConditionsState.mapNotNull { it.value },
        isTriggerConditionCopyAvailableUseCase(),
    ) { conditions, isCopyAvailable ->
        TriggerConditionListUiState(
            conditions = conditions.map { condition -> getTriggerConditionUiItem(condition) },
            isCopyVisible = isCopyAvailable,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** @return the condition of the edited event with this [id], null if it doesn't exist. */
    fun getCondition(id: Identifier): TriggerCondition? =
        editionRepository.editionState.getEditedEventConditions<TriggerCondition>()?.find { it.id == id }

    /**
     * Create a new condition with the default values from configuration.
     *
     * @param context the Android Context, for the default condition name.
     * @param type the type of condition to create.
     */
    fun createNewTriggerCondition(context: Context, type: TriggerConditionType): TriggerCondition =
        when (type) {
            TriggerConditionType.ON_BROADCAST_RECEIVED ->
                editionRepository.editedItemsBuilder.createNewOnBroadcastReceived(context)
            TriggerConditionType.ON_COUNTER_REACHED ->
                editionRepository.editedItemsBuilder.createNewOnCounterReached(context)
            TriggerConditionType.ON_TIMER_REACHED ->
                editionRepository.editedItemsBuilder.createNewOnTimerReached(context)
        }

    /** Start the edition of [condition], one of the edited event or a newly created one, to configure it. */
    fun startConditionEdition(condition: TriggerCondition) {
        editionRepository.startConditionEdition(condition)
    }
}
