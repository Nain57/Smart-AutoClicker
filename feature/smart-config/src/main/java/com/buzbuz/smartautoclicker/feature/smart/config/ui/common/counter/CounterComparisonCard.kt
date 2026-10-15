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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.counter

import android.content.res.Configuration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.decimal
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiOperandType
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiStaticOrCounterSelection
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.comparisonOperationDropdownItems

/**
 * The comparison between a value and the operand, a static value or the value of a counter.
 *
 * @param operatorModifier the modifier of the operator dropdown.
 * @param operatorItemModifier the modifier of each item of the operator dropdown menu.
 * @param staticValueModifier the modifier of the static value field, when the operand is a static value.
 */
@Composable
internal fun CounterComparisonCard(
    operator: ComparisonOperationDropdownItem,
    operand: UiStaticOrCounterSelection,
    onOperatorSelected: (ComparisonOperationDropdownItem) -> Unit,
    onOperandTypeSelected: (UiOperandType) -> Unit,
    onStaticValueChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
    modifier: Modifier = Modifier,
    operatorModifier: Modifier = Modifier,
    operatorItemModifier: (ComparisonOperationDropdownItem) -> Modifier = { Modifier },
    staticValueModifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DropdownField(
                items = comparisonOperationDropdownItems,
                selectedItem = operator,
                onItemSelected = onOperatorSelected,
                modifier = Modifier
                    .weight(1f)
                    .then(operatorModifier),
                label = stringResource(R.string.dropdown_comparison_operator_label),
                itemModifier = operatorItemModifier,
            )

            val selectedIndex = operandTypes.indexOf(operand.toOperandType()).takeIf { it != -1 }
            SegmentedButtons(
                items = listOf(
                    SegmentedButtonItem(icon = R.drawable.ic_numbers),
                    SegmentedButtonItem(icon = R.drawable.ic_change_counter),
                ),
                selectedIndex = selectedIndex,
                onSelectionChange = { index -> index?.let { onOperandTypeSelected(operandTypes[it]) } },
            )
        }

        when (operand) {
            is UiStaticOrCounterSelection.StaticValue -> TextInputField(
                value = operand.value.toNaturalDisplayString(),
                onValueChange = onStaticValueChanged,
                label = stringResource(R.string.field_counter_operation_value_label),
                modifier = Modifier
                    .padding(top = KlickrTheme.spacing.m)
                    .then(staticValueModifier),
                inputTransformation = InputTransformation.decimal(),
            )

            is UiStaticOrCounterSelection.CounterValue -> CounterSelectorField(
                counter = operand.counter,
                onClick = onCounterClicked,
                modifier = Modifier.padding(top = KlickrTheme.spacing.s),
            )

            // Comparisons can't be made with the position of a condition
            is UiStaticOrCounterSelection.ConditionValue -> Unit
        }
    }
}

private fun UiStaticOrCounterSelection.toOperandType(): UiOperandType =
    when (this) {
        is UiStaticOrCounterSelection.StaticValue -> UiOperandType.STATIC
        is UiStaticOrCounterSelection.CounterValue -> UiOperandType.COUNTER
        is UiStaticOrCounterSelection.ConditionValue -> UiOperandType.CONDITION
    }

/** The operand types, in the order of their buttons. */
private val operandTypes = listOf(UiOperandType.STATIC, UiOperandType.COUNTER)

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CounterComparisonCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            CounterComparisonCard(
                operator = ComparisonOperationDropdownItem(ComparisonOperation.GREATER),
                operand = UiStaticOrCounterSelection.StaticValue(150.0),
                onOperatorSelected = {},
                onOperandTypeSelected = {},
                onStaticValueChanged = {},
                onCounterClicked = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
