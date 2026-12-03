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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event

import androidx.annotation.DrawableRes

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.TriggerConditionUiItem

/** State of the [EventDialog]. */
data class EventDialogUiState(
    /** True if the edited event is valid and can be saved in the scenario. */
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    val enabledOnStart: Boolean,
    /** The operator used between all conditions, null if they use different operators. */
    val conditionOperator: Int?,
    /** The expression of the conditions, null if there is none. */
    val conditionExpression: ConditionExpressionUiState?,
    val actions: List<EventChildUiItem>,
    val conditions: List<EventConditionUiItem>,
    val executionFlow: EventExecutionFlow,
    val cooldown: CooldownUiState,
    /** True if the event is complete and has screen conditions, allowing to try it on the screen. */
    val canTryEvent: Boolean,
)

/** A condition of the event, displayed as a card in the conditions list. */
sealed interface EventConditionUiItem {
    data class Screen(val item: ScreenConditionUiItem) : EventConditionUiItem
    data class Trigger(val item: TriggerConditionUiItem) : EventConditionUiItem
}

/** An action of the event, displayed as its icon, and its name in two panes dialogs. */
data class EventChildUiItem(
    @param:DrawableRes val icon: Int,
    val name: String,
    val isInError: Boolean,
)

/**
 * @param value the cooldown duration, in [unit].
 * @param isEnabled false when the event can be detected again right away. The value and unit can't be edited.
 */
data class CooldownUiState(
    val isEnabled: Boolean,
    val value: String,
    val unit: TimeUnitDropdownItem,
)

/** The units the cooldown can be configured with. */
internal val cooldownTimeUnits: List<TimeUnitDropdownItem> =
    listOf(
        TimeUnitDropdownItem.Milliseconds,
        TimeUnitDropdownItem.Seconds,
        TimeUnitDropdownItem.Minutes,
    )
