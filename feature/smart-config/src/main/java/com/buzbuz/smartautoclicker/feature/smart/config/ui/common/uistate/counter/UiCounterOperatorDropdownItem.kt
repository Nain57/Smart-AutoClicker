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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter

import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.ui.bindings.dropdown.DropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNameRes


sealed class UiCounterOperatorDropdownItem(title: Int) : DropdownItem(title) {

    sealed class Affectation {
        data object Add : UiCounterOperatorDropdownItem(ChangeCounter.OperationType.ADD.toNameRes())
        data object Set : UiCounterOperatorDropdownItem(ChangeCounter.OperationType.SET.toNameRes())
        data object Minus : UiCounterOperatorDropdownItem(ChangeCounter.OperationType.MINUS.toNameRes())
    }
}

internal fun allCounterAffectationOperatorDropdownItems(): List<UiCounterOperatorDropdownItem> = listOf(
    UiCounterOperatorDropdownItem.Affectation.Add,
    UiCounterOperatorDropdownItem.Affectation.Minus,
    UiCounterOperatorDropdownItem.Affectation.Set,
)

internal fun UiCounterOperatorDropdownItem.toAffectationOperation(): ChangeCounter.OperationType =
    when (this) {
        UiCounterOperatorDropdownItem.Affectation.Add -> ChangeCounter.OperationType.ADD
        UiCounterOperatorDropdownItem.Affectation.Minus -> ChangeCounter.OperationType.MINUS
        UiCounterOperatorDropdownItem.Affectation.Set -> ChangeCounter.OperationType.SET
    }

internal fun ChangeCounter.OperationType.toCounterOperatorDropdownItem(): UiCounterOperatorDropdownItem =
    when (this) {
        ChangeCounter.OperationType.ADD -> UiCounterOperatorDropdownItem.Affectation.Add
        ChangeCounter.OperationType.MINUS -> UiCounterOperatorDropdownItem.Affectation.Minus
        ChangeCounter.OperationType.SET -> UiCounterOperatorDropdownItem.Affectation.Set
    }
