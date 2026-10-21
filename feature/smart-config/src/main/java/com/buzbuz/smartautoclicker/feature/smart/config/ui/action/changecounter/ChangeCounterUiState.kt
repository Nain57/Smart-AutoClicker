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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.changecounter

import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.CounterOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiStaticOrCounterSelection

/** State of the [ChangeCounterDialog]. */
data class ChangeCounterUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    /** The counter to change, null if none is selected or if it doesn't exist anymore. */
    val counter: Counter?,
    val operator: CounterOperationDropdownItem,
    /** The value applied to the counter: a static one, the value of another counter or the position of a condition. */
    val operand: UiStaticOrCounterSelection,
    /** True when the parent event is a screen event, false for trigger events. */
    val isConditionOperandAvailable: Boolean,
    val effectDescription: String,
)
