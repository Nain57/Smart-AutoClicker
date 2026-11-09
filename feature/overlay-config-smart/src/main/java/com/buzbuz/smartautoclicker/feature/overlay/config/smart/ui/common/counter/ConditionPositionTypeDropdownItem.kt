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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownItem
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue.Condition.PositionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/** Item of the Compose dropdown selecting the [positionType] of a condition used as a counter operand. */
data class ConditionPositionTypeDropdownItem(
    val positionType: PositionType,
) : DropdownItem(title = positionType.toTitleRes(), helperText = positionType.toHelperTextRes())

internal val conditionPositionTypeDropdownItems: List<ConditionPositionTypeDropdownItem> = listOf(
    PositionType.CONDITION_CENTER_X,
    PositionType.CONDITION_CENTER_Y,
    PositionType.CONDITION_LEFT,
    PositionType.CONDITION_RIGHT,
    PositionType.CONDITION_TOP,
    PositionType.CONDITION_BOTTOM,
).map(::ConditionPositionTypeDropdownItem)

@StringRes
private fun PositionType.toTitleRes(): Int =
    when (this) {
        PositionType.CONDITION_LEFT -> R.string.dropdown_condition_position_type_item_left
        PositionType.CONDITION_RIGHT -> R.string.dropdown_condition_position_type_item_right
        PositionType.CONDITION_CENTER_X -> R.string.dropdown_condition_position_type_item_center_x
        PositionType.CONDITION_TOP -> R.string.dropdown_condition_position_type_item_top
        PositionType.CONDITION_BOTTOM -> R.string.dropdown_condition_position_type_item_bottom
        PositionType.CONDITION_CENTER_Y -> R.string.dropdown_condition_position_type_item_center_y
    }

@StringRes
private fun PositionType.toHelperTextRes(): Int =
    when (this) {
        PositionType.CONDITION_LEFT -> R.string.dropdown_condition_position_type_item_left_desc
        PositionType.CONDITION_RIGHT -> R.string.dropdown_condition_position_type_item_right_desc
        PositionType.CONDITION_CENTER_X -> R.string.dropdown_condition_position_type_item_center_x_desc
        PositionType.CONDITION_TOP -> R.string.dropdown_condition_position_type_item_top_desc
        PositionType.CONDITION_BOTTOM -> R.string.dropdown_condition_position_type_item_bottom_desc
        PositionType.CONDITION_CENTER_Y -> R.string.dropdown_condition_position_type_item_center_y_desc
    }
