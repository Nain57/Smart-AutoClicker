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

import android.content.res.Configuration
import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.decimal
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.dialogs.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.dialogs.pushDeleteConditionWithAssociatedActionsAlert
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.UiNumberFormatDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.allNumberFormatDropdownItems
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiOperandType
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiStaticOrCounterSelection
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.comparisonOperationDropdownItems
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.areaselector.ConditionAreaSelectorDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.image.MAX_THRESHOLD
import com.buzbuz.smartautoclicker.feature.smart.config.ui.counter.selection.CounterSelectionDestination

/**
 * The configuration of the edited number condition. The condition edition must be started before pushing it, and this
 * dialog ends it: the condition is either saved, deleted or discarded once closed.
 */
internal data object NumberConditionDestination : DialogDestination

@Composable
internal fun NumberConditionScreen(
    backStack: OverlayBackStack,
    viewModel: NumberConditionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === NumberConditionDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert {
            close(viewModel::discardCondition)
        }
        else close(viewModel::discardCondition)
    }
    val onDelete: () -> Unit = {
        if (viewModel.isConditionRelatedToClick()) backStack.pushDeleteConditionWithAssociatedActionsAlert {
            close(viewModel::deleteCondition)
        }
        else close(viewModel::deleteCondition)
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingCondition.collect { isEditingCondition ->
            if (isEditingCondition) return@collect

            Log.e(TAG, "Closing NumberConditionDialog because there is no condition edited")
            backStack.popUpTo(inclusive = true) { it === NumberConditionDestination }
        }
    }

    NumberConditionDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveCondition) },
        onDeleteClicked = dropUnlessResumed(block = onDelete),
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onOperatorSelected = viewModel::setComparisonOperation,
        onOperandTypeSelected = viewModel::setOperandType,
        onStaticValueChanged = viewModel::setStaticValue,
        onCounterClicked = dropUnlessResumed {
            backStack.push(
                CounterSelectionDestination(onCounterSelected = viewModel::setCounter),
                displayOverCurrent = true,
            )
        },
        onNumberFormatSelected = viewModel::setNumberFormat,
        onDetectionAreaClicked = dropUnlessResumed {
            backStack.push(
                ConditionAreaSelectorDestination(
                    helpTip = Tip.NUMBER_DETECTION_AREA,
                    onAreaSelected = viewModel::setDetectionArea,
                )
            )
        },
        onThresholdChanged = viewModel::setThreshold,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun NumberConditionDialog(
    uiState: NumberConditionUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onOperatorSelected: (ComparisonOperationDropdownItem) -> Unit,
    onOperandTypeSelected: (UiOperandType) -> Unit,
    onStaticValueChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
    onNumberFormatSelected: (UiNumberFormatDropdownItem) -> Unit,
    onDetectionAreaClicked: () -> Unit,
    onThresholdChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_condition_config),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ic_delete,
                contentDescription = null,
                onClick = onDeleteClicked,
                enabled = uiState != null,
            )
            ActionIconButton(
                icon = R.drawable.ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                modifier = Modifier.tutorialMonitored(MonitoredViewType.NUMBER_CONDITION_DIALOG_BUTTON_SAVE),
                style = IconButtonStyle.Filled,
                enabled = uiState?.canBeSaved == true,
            )
        },
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            TextInputField(
                value = uiState.name,
                onValueChange = onNameChanged,
                label = stringResource(R.string.generic_name),
                isError = uiState.nameError,
                inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
            )

            ComparisonCard(
                operator = uiState.operator,
                operand = uiState.operand,
                onOperatorSelected = onOperatorSelected,
                onOperandTypeSelected = onOperandTypeSelected,
                onStaticValueChanged = onStaticValueChanged,
                onCounterClicked = onCounterClicked,
            )

            ContentCard(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.field_number_condition_effect_title),
            ) {
                Text(
                    text = uiState.effectDescription,
                    style = KlickrTheme.typography.fieldDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                DropdownField(
                    items = allNumberFormatDropdownItems(),
                    selectedItem = uiState.numberFormat,
                    onItemSelected = onNumberFormatSelected,
                    modifier = Modifier.fillMaxWidth().padding(bottom = KlickrTheme.spacing.s),
                    label = stringResource(R.string.field_number_condition_number_format_label),
                )

                HorizontalFieldDivider()

                SelectorField(
                    title = stringResource(R.string.generic_detection_area_title),
                    onClick = onDetectionAreaClicked,
                    modifier = Modifier.tutorialMonitored(MonitoredViewType.NUMBER_CONDITION_DIALOG_FIELD_AREA_SELECTOR),
                    description = FieldDescription.Single(uiState.detectionAreaDescription),
                    isError = uiState.detectionAreaError,
                )
            }

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                val thresholdLabel = stringResource(R.string.item_image_condition_desc_threshold, uiState.threshold)
                SliderField(
                    title = stringResource(R.string.generic_condition_threshold_title),
                    value = uiState.threshold.toFloat(),
                    onValueChange = { onThresholdChanged(it.toInt()) },
                    valueRange = 0f..MAX_THRESHOLD,
                    valueLabel = { thresholdLabel },
                )
            }
        }
    }
}

/** The comparison between the detected number and the operand, a static value or the value of a counter. */
@Composable
private fun ComparisonCard(
    operator: ComparisonOperationDropdownItem,
    operand: UiStaticOrCounterSelection,
    onOperatorSelected: (ComparisonOperationDropdownItem) -> Unit,
    onOperandTypeSelected: (UiOperandType) -> Unit,
    onStaticValueChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
) {
    ContentCard(modifier = Modifier.fillMaxWidth()) {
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
                    .tutorialMonitored(MonitoredViewType.NUMBER_CONDITION_DIALOG_FIELD_OPERATOR_DROPDOWN),
                label = stringResource(R.string.dropdown_comparison_operator_label),
                itemModifier = { item ->
                    if (item.operation == ComparisonOperation.GREATER) Modifier.tutorialMonitored(
                        MonitoredViewType.NUMBER_CONDITION_DIALOG_FIELD_OPERATOR_DROPDOWN_ITEM_GREATER
                    )
                    else Modifier
                },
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
                    .tutorialMonitored(MonitoredViewType.NUMBER_CONDITION_DIALOG_FIELD_VALUE_TO_DETECT),
                inputTransformation = InputTransformation.decimal(),
            )

            is UiStaticOrCounterSelection.CounterValue -> CounterSelectorField(
                counter = operand.counter,
                onClick = onCounterClicked,
                modifier = Modifier.padding(top = KlickrTheme.spacing.s),
            )

            // Number conditions can't be compared with the position of a condition
            is UiStaticOrCounterSelection.ConditionValue -> Unit
        }
    }
}

/** The counter to compare the detected number with, selecting another one when clicked. */
@Composable
private fun CounterSelectorField(
    counter: Counter?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (counter == null) {
        SelectorField(
            title = stringResource(R.string.field_counter_selection_title_empty),
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(stringResource(R.string.field_counter_selection_desc_empty)),
            isError = true,
        )
    } else {
        SelectorField(
            title = counter.counterName,
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(
                stringResource(
                    R.string.field_counter_selection_desc,
                    counter.defaultValue.toNaturalDisplayString(maxFractionDigits = 2),
                )
            ),
        )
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

private const val TAG = "NumberConditionDialog"

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NumberConditionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        NumberConditionDialog(
            uiState = NumberConditionUiState(
                canBeSaved = true,
                name = "Score",
                nameError = false,
                operator = ComparisonOperationDropdownItem(ComparisonOperation.GREATER),
                operand = UiStaticOrCounterSelection.StaticValue(150.0),
                effectDescription = "The detected number must be greater than 150",
                numberFormat = UiNumberFormatDropdownItem.Auto,
                detectionAreaDescription = "[0, 100, 500, 300]",
                detectionAreaError = false,
                threshold = 4,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onOperatorSelected = {},
            onOperandTypeSelected = {},
            onStaticValueChanged = {},
            onCounterClicked = {},
            onNumberFormatSelected = {},
            onDetectionAreaClicked = {},
            onThresholdChanged = {},
        )
    }
}
