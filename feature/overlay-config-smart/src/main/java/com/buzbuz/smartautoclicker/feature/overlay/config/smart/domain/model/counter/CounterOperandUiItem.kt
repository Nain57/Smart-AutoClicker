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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter

import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.ConditionPositionTypeDropdownItem


sealed class CounterOperandUiItem {
    data class StaticValue(val value: Double): CounterOperandUiItem()
    data class CounterValue(val counter: Counter?): CounterOperandUiItem()
    /**
     * @param condition the condition to get the position from, null if none is selected or if [isFirstDetected].
     * @param isFirstDetected true if the position is taken from the first detected condition of the event.
     * @param hasAvailableConditions false if the edited event has no detectable condition to select.
     */
    data class ConditionValue(
        val condition: ScreenConditionUiItem?,
        val isFirstDetected: Boolean,
        val positionType: ConditionPositionTypeDropdownItem,
        val hasAvailableConditions: Boolean,
    ): CounterOperandUiItem()
}