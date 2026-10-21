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

import android.content.res.Configuration
import android.graphics.Bitmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.decimal
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.ScreenConditionThumbnail
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.previewImageCondition
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.counter.CounterSelectorField
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.ConditionPositionTypeDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.CounterOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiOperandType
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiStaticOrCounterSelection
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.conditionPositionTypeDropdownItems
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.counterOperationDropdownItems

/**
 * The operation applied to a counter with the operand, a static value, the value of another counter or the position
 * of a condition.
 *
 * @param isConditionOperandAvailable true to allow the selection of a condition as operand.
 * @param bitmapProvider loads the bitmap of an image condition operand, null if it can't be loaded.
 */
@Composable
internal fun CounterOperationCard(
    operator: CounterOperationDropdownItem,
    operand: UiStaticOrCounterSelection,
    isConditionOperandAvailable: Boolean,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onOperatorSelected: (CounterOperationDropdownItem) -> Unit,
    onOperandTypeSelected: (UiOperandType) -> Unit,
    onStaticValueChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
    onConditionClicked: () -> Unit,
    onPositionTypeSelected: (ConditionPositionTypeDropdownItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DropdownField(
                items = counterOperationDropdownItems,
                selectedItem = operator,
                onItemSelected = onOperatorSelected,
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.dropdown_comparison_operator_label),
            )

            val operandTypes = if (isConditionOperandAvailable) allOperandTypes else valueOperandTypes
            val selectedIndex = operandTypes.indexOf(operand.toOperandType()).takeIf { it != -1 }
            SegmentedButtons(
                items = operandTypes.map { type -> SegmentedButtonItem(icon = type.toIconRes()) },
                selectedIndex = selectedIndex,
                onSelectionChange = { index -> index?.let { onOperandTypeSelected(operandTypes[it]) } },
            )
        }

        when (operand) {
            is UiStaticOrCounterSelection.StaticValue -> TextInputField(
                value = operand.value.toNaturalDisplayString(),
                onValueChange = onStaticValueChanged,
                label = stringResource(R.string.field_counter_operation_value_label),
                modifier = Modifier.padding(top = KlickrTheme.spacing.m),
                inputTransformation = InputTransformation.decimal(),
            )

            is UiStaticOrCounterSelection.CounterValue -> CounterSelectorField(
                counter = operand.counter,
                onClick = onCounterClicked,
                modifier = Modifier.padding(top = KlickrTheme.spacing.s),
            )

            is UiStaticOrCounterSelection.ConditionValue -> {
                ConditionOperandSelectorField(
                    operand = operand,
                    bitmapProvider = bitmapProvider,
                    onClick = onConditionClicked,
                    modifier = Modifier.padding(top = KlickrTheme.spacing.s),
                )
                DropdownField(
                    items = conditionPositionTypeDropdownItems,
                    selectedItem = operand.positionType,
                    onItemSelected = onPositionTypeSelected,
                    modifier = Modifier.padding(top = KlickrTheme.spacing.s),
                    label = stringResource(R.string.dropdown_condition_position_type_label),
                )
            }
        }
    }
}

/** The condition used as operand, in error if there is none, selecting another one when clicked. */
@Composable
private fun ConditionOperandSelectorField(
    operand: UiStaticOrCounterSelection.ConditionValue,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val condition = operand.condition
    if (condition == null) {
        val (title, description) =
            if (operand.hasAvailableConditions) R.string.field_counter_operation_condition_selection_title_empty to
                    R.string.field_counter_operation_condition_selection_desc_empty
            else R.string.field_counter_operation_condition_selection_title_none to
                    R.string.field_counter_operation_condition_selection_desc_none

        SelectorField(
            title = stringResource(title),
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(stringResource(description)),
            isError = true,
            enabled = operand.hasAvailableConditions,
        )
    } else {
        SelectorField(
            title = condition.name,
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(
                stringResource(R.string.field_counter_operation_condition_selection_desc)
            ),
            icon = {
                ScreenConditionThumbnail(
                    visualization = condition.visualization,
                    bitmapProvider = bitmapProvider,
                    modifier = Modifier.size(ConditionThumbnailSize),
                )
            },
        )
    }
}

private fun UiStaticOrCounterSelection.toOperandType(): UiOperandType =
    when (this) {
        is UiStaticOrCounterSelection.StaticValue -> UiOperandType.STATIC
        is UiStaticOrCounterSelection.CounterValue -> UiOperandType.COUNTER
        is UiStaticOrCounterSelection.ConditionValue -> UiOperandType.CONDITION
    }

private fun UiOperandType.toIconRes(): Int =
    when (this) {
        UiOperandType.STATIC -> R.drawable.ic_numbers
        UiOperandType.COUNTER -> R.drawable.ic_change_counter
        UiOperandType.CONDITION -> R.drawable.ic_screen_event
    }

/** The operand types, in the order of their buttons. */
private val valueOperandTypes = listOf(UiOperandType.STATIC, UiOperandType.COUNTER)
private val allOperandTypes = valueOperandTypes + UiOperandType.CONDITION

private val ConditionThumbnailSize = 40.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CounterOperationCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            CounterOperationCard(
                operator = CounterOperationDropdownItem(ChangeCounter.OperationType.SET),
                operand = UiStaticOrCounterSelection.ConditionValue(
                    condition = previewScreenConditionItem(
                        name = "Reward button",
                        visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                        isInError = false,
                    ),
                    positionType = ConditionPositionTypeDropdownItem(
                        CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                    ),
                    hasAvailableConditions = true,
                ),
                isConditionOperandAvailable = true,
                bitmapProvider = { null },
                onOperatorSelected = {},
                onOperandTypeSelected = {},
                onStaticValueChanged = {},
                onCounterClicked = {},
                onConditionClicked = {},
                onPositionTypeSelected = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
