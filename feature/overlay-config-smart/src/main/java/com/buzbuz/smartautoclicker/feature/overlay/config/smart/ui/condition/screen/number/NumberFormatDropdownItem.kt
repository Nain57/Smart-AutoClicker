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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.number

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownItem
import com.buzbuz.smartautoclicker.core.domain.model.condition.NumberFormatType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/** Item of the Compose dropdown selecting the format of the numbers detected by a number condition. */
sealed class NumberFormatDropdownItem(title: Int, helperText: Int) : DropdownItem(title, helperText) {
    data object Auto : NumberFormatDropdownItem(
        R.string.dropdown_item_number_format_auto,
        R.string.dropdown_item_number_format_auto_helper,
    )
    data object DotDecimal : NumberFormatDropdownItem(
        R.string.dropdown_item_number_format_dot_decimal,
        R.string.dropdown_item_number_format_dot_decimal_helper,
    )
    data object CommaDecimal : NumberFormatDropdownItem(
        R.string.dropdown_item_number_format_comma_decimal,
        R.string.dropdown_item_number_format_comma_decimal_helper,
    )
}

internal fun allNumberFormatDropdownItems(): List<NumberFormatDropdownItem> = listOf(
    NumberFormatDropdownItem.Auto,
    NumberFormatDropdownItem.DotDecimal,
    NumberFormatDropdownItem.CommaDecimal,
)

internal fun NumberFormatType.toDropdownItem(): NumberFormatDropdownItem =
    when (this) {
        NumberFormatType.AUTO -> NumberFormatDropdownItem.Auto
        NumberFormatType.DOT_DECIMAL -> NumberFormatDropdownItem.DotDecimal
        NumberFormatType.COMMA_DECIMAL -> NumberFormatDropdownItem.CommaDecimal
    }

internal fun NumberFormatDropdownItem.toNumberFormatType(): NumberFormatType =
    when (this) {
        NumberFormatDropdownItem.Auto -> NumberFormatType.AUTO
        NumberFormatDropdownItem.DotDecimal -> NumberFormatType.DOT_DECIMAL
        NumberFormatDropdownItem.CommaDecimal -> NumberFormatType.COMMA_DECIMAL
    }
