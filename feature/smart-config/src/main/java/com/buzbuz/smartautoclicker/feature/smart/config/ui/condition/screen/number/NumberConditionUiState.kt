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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.number

import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.UiNumberFormatDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiStaticOrCounterSelection

/** State of the [NumberConditionDialog]. */
data class NumberConditionUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    val operator: ComparisonOperationDropdownItem,
    /** The value compared with the detected number, either a static one or the value of a counter. */
    val operand: UiStaticOrCounterSelection,
    val effectDescription: String,
    val numberFormat: UiNumberFormatDropdownItem,
    val detectionAreaDescription: String,
    val detectionAreaError: Boolean,
    val threshold: Int,
)
