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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.changecounter

import android.graphics.Bitmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.decimal
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.PREVIEW_DEVICE_PHONE_LARGE_LANDSCAPE
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ScreenConditionThumbnail
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.previewImageCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterSelectorField
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toNaturalDisplayString
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.ConditionPositionTypeDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.conditionPositionTypeDropdownItems
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.counterOperationDropdownItems

/**
 * The operation applied to a counter with the operand, a static value, the value of another counter or the position
 * of a condition.
 *
 * @param bitmapProvider loads the bitmap of an image condition operand, null if it can't be loaded.
 */
@Composable
internal fun CounterOperationCard(
    operator: CounterOperationDropdownItem,
    operand: CounterOperandUiItem,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onOperatorSelected: (CounterOperationDropdownItem) -> Unit,
    onOperandTypeSelected: (CounterOperandType) -> Unit,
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

            val operandTypes = allOperandTypes
            val selectedIndex = operandTypes.indexOf(operand.toOperandType()).takeIf { it != -1 }
            SegmentedButtons(
                items = operandTypes.map { type -> SegmentedButtonItem(icon = type.toIconRes()) },
                selectedIndex = selectedIndex,
                onSelectionChange = { index -> index?.let { onOperandTypeSelected(operandTypes[it]) } },
            )
        }

        when (operand) {
            is CounterOperandUiItem.StaticValue -> TextInputField(
                value = operand.value.toNaturalDisplayString(),
                onValueChange = onStaticValueChanged,
                label = stringResource(R.string.field_counter_operation_value_label),
                modifier = Modifier.padding(top = KlickrTheme.spacing.m),
                inputTransformation = InputTransformation.decimal(),
            )

            is CounterOperandUiItem.CounterValue -> CounterSelectorField(
                counter = operand.counter,
                onClick = onCounterClicked,
                modifier = Modifier.padding(top = KlickrTheme.spacing.s),
            )

            is CounterOperandUiItem.ConditionValue ->
                if (LocalDialogSizeClass.current.isTwoPanes) {
                    Row(
                        modifier = Modifier.padding(top = KlickrTheme.spacing.s),
                        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ConditionOperandSelectorField(
                            operand = operand,
                            bitmapProvider = bitmapProvider,
                            onClick = onConditionClicked,
                            modifier = Modifier.weight(1f),
                        )
                        PositionTypeDropdownField(
                            operand = operand,
                            onPositionTypeSelected = onPositionTypeSelected,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    ConditionOperandSelectorField(
                        operand = operand,
                        bitmapProvider = bitmapProvider,
                        onClick = onConditionClicked,
                        modifier = Modifier.padding(top = KlickrTheme.spacing.s),
                    )
                    PositionTypeDropdownField(
                        operand = operand,
                        onPositionTypeSelected = onPositionTypeSelected,
                        modifier = Modifier.padding(top = KlickrTheme.spacing.s),
                    )
                }
        }
    }
}

@Composable
private fun PositionTypeDropdownField(
    operand: CounterOperandUiItem.ConditionValue,
    onPositionTypeSelected: (ConditionPositionTypeDropdownItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownField(
        items = conditionPositionTypeDropdownItems,
        selectedItem = operand.positionType,
        onItemSelected = onPositionTypeSelected,
        modifier = modifier,
        label = stringResource(R.string.dropdown_condition_position_type_label),
    )
}

/** The condition used as operand, in error if there is none, selecting another one when clicked. */
@Composable
private fun ConditionOperandSelectorField(
    operand: CounterOperandUiItem.ConditionValue,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val condition = operand.condition
    when {
        !operand.hasAvailableConditions -> SelectorField(
            title = stringResource(R.string.field_counter_operation_condition_selection_title_none),
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(
                stringResource(R.string.field_counter_operation_condition_selection_desc_none)
            ),
            isError = true,
            enabled = false,
        )

        operand.isFirstDetected -> SelectorField(
            title = stringResource(R.string.item_condition_target_first_detected),
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(stringResource(R.string.item_condition_target_first_detected_desc)),
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_screen_event),
                    contentDescription = null,
                    modifier = Modifier.size(ConditionThumbnailSize),
                )
            },
        )

        condition == null -> SelectorField(
            title = stringResource(R.string.field_counter_operation_condition_selection_title_empty),
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(
                stringResource(R.string.field_counter_operation_condition_selection_desc_empty)
            ),
            isError = true,
        )

        else -> SelectorField(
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

private fun CounterOperandUiItem.toOperandType(): CounterOperandType =
    when (this) {
        is CounterOperandUiItem.StaticValue -> CounterOperandType.STATIC
        is CounterOperandUiItem.CounterValue -> CounterOperandType.COUNTER
        is CounterOperandUiItem.ConditionValue -> CounterOperandType.CONDITION
    }

private fun CounterOperandType.toIconRes(): Int =
    when (this) {
        CounterOperandType.STATIC -> R.drawable.ic_numbers
        CounterOperandType.COUNTER -> R.drawable.ic_action_change_counter
        CounterOperandType.CONDITION -> R.drawable.ic_screen_event
    }

/** The operand types, in the order of their buttons. */
private val valueOperandTypes = listOf(CounterOperandType.STATIC, CounterOperandType.COUNTER)
private val allOperandTypes = valueOperandTypes + CounterOperandType.CONDITION

private val ConditionThumbnailSize = 40.dp

@ComponentPreviews
@Preview(device = PREVIEW_DEVICE_PHONE_LARGE_LANDSCAPE)
@Composable
private fun CounterOperationCardPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            Surface {
                CounterOperationCard(
                    operator = CounterOperationDropdownItem(ChangeCounter.OperationType.SET),
                    operand = CounterOperandUiItem.ConditionValue(
                        condition = previewScreenConditionItem(
                            name = "Reward button",
                            visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                            isInError = false,
                        ),
                        isFirstDetected = false,
                        positionType = ConditionPositionTypeDropdownItem(
                            CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                        ),
                        hasAvailableConditions = true,
                    ),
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
}

@ComponentPreviews
@Composable
private fun CounterOperationCardFirstDetectedPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            Surface {
                CounterOperationCard(
                    operator = CounterOperationDropdownItem(ChangeCounter.OperationType.SET),
                    operand = CounterOperandUiItem.ConditionValue(
                        condition = null,
                        isFirstDetected = true,
                        positionType = ConditionPositionTypeDropdownItem(
                            CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                        ),
                        hasAvailableConditions = true,
                    ),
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
}
