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

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiState

/** An [EventDialogUiState] for the Compose previews. */
internal fun previewEventDialogUiState(
    conditions: List<EventConditionUiItem> = emptyList(),
    actions: List<EventChildUiItem> = emptyList(),
    conditionOperator: Int? = AND,
    conditionExpression: ConditionExpressionUiState? = null,
    enabledOnStart: Boolean = true,
    executionFlow: EventExecutionFlow = EventExecutionFlow.BREAK_FRAME,
    cooldown: CooldownUiState = CooldownUiState(isEnabled = true, value = "5", unit = TimeUnitDropdownItem.Seconds),
    canBeSaved: Boolean = true,
    canTryEvent: Boolean = true,
): EventDialogUiState =
    EventDialogUiState(
        canBeSaved = canBeSaved,
        name = "Collect the daily reward",
        nameError = false,
        enabledOnStart = enabledOnStart,
        conditionOperator = conditionOperator,
        conditionExpression = conditionExpression,
        actions = actions,
        conditions = conditions,
        executionFlow = executionFlow,
        cooldown = cooldown,
        canTryEvent = canTryEvent,
    )
