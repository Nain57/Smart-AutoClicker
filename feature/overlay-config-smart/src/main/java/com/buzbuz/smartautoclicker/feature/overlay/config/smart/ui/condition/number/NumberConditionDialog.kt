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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.number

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
import androidx.compose.foundation.text.input.maxLengthReject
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterComparisonCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushDeleteConditionWithAssociatedActionsAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.operation.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.areaselector.ConditionAreaSelectorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.image.MAX_THRESHOLD
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination

/**
 * The configuration of the edited number condition. The condition edition must be started before pushing it, and this
 * dialog ends it: the condition is either saved, deleted or discarded once closed.
 */
internal data object NumberConditionDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.NUMBER_CONDITION
}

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
        onShouldBeDetectedClicked = viewModel::toggleShouldBeDetected,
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
    onOperandTypeSelected: (CounterOperandType) -> Unit,
    onStaticValueChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
    onShouldBeDetectedClicked: () -> Unit,
    onNumberFormatSelected: (NumberFormatDropdownItem) -> Unit,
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
                icon = R.drawable.ds_ic_delete,
                contentDescription = null,
                onClick = onDeleteClicked,
                enabled = uiState != null,
            )
            ActionIconButton(
                icon = R.drawable.ds_ic_save_filled,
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
                inputTransformation = InputTransformation.maxLengthReject(integerResource(R.integer.name_max_length)),
            )

            if (LocalDialogSizeClass.current.isTwoPanes) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                ) {
                    ComparisonCard(
                        uiState = uiState,
                        onOperatorSelected = onOperatorSelected,
                        onOperandTypeSelected = onOperandTypeSelected,
                        onStaticValueChanged = onStaticValueChanged,
                        onCounterClicked = onCounterClicked,
                        onNumberFormatSelected = onNumberFormatSelected,
                        modifier = Modifier.weight(1f),
                    )
                    DetectionCard(
                        uiState = uiState,
                        onShouldBeDetectedClicked = onShouldBeDetectedClicked,
                        onDetectionAreaClicked = onDetectionAreaClicked,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                ) {
                    EffectCard(
                        effectDescription = uiState.effectDescription,
                        modifier = Modifier.weight(1f),
                    )
                    ThresholdCard(
                        threshold = uiState.threshold,
                        onThresholdChanged = onThresholdChanged,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                ComparisonCard(
                    uiState = uiState,
                    onOperatorSelected = onOperatorSelected,
                    onOperandTypeSelected = onOperandTypeSelected,
                    onStaticValueChanged = onStaticValueChanged,
                    onCounterClicked = onCounterClicked,
                    onNumberFormatSelected = onNumberFormatSelected,
                )
                EffectCard(effectDescription = uiState.effectDescription)
                DetectionCard(
                    uiState = uiState,
                    onShouldBeDetectedClicked = onShouldBeDetectedClicked,
                    onDetectionAreaClicked = onDetectionAreaClicked,
                )
                ThresholdCard(
                    threshold = uiState.threshold,
                    onThresholdChanged = onThresholdChanged,
                )
            }
        }
    }
}

@Composable
private fun ComparisonCard(
    uiState: NumberConditionUiState,
    onOperatorSelected: (ComparisonOperationDropdownItem) -> Unit,
    onOperandTypeSelected: (CounterOperandType) -> Unit,
    onStaticValueChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
    onNumberFormatSelected: (NumberFormatDropdownItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    CounterComparisonCard(
        operator = uiState.operator,
        operand = uiState.operand,
        onOperatorSelected = onOperatorSelected,
        onOperandTypeSelected = onOperandTypeSelected,
        onStaticValueChanged = onStaticValueChanged,
        onCounterClicked = onCounterClicked,
        modifier = modifier,
        operatorModifier = Modifier
            .tutorialMonitored(MonitoredViewType.NUMBER_CONDITION_DIALOG_FIELD_OPERATOR_DROPDOWN),
        operatorItemModifier = { item ->
            if (item.operation == ComparisonOperation.GREATER) Modifier.tutorialMonitored(
                MonitoredViewType.NUMBER_CONDITION_DIALOG_FIELD_OPERATOR_DROPDOWN_ITEM_GREATER
            )
            else Modifier
        },
        staticValueModifier = Modifier.tutorialMonitored(
            type = MonitoredViewType.NUMBER_CONDITION_DIALOG_FIELD_VALUE_TO_DETECT,
            text = (uiState.operand as? CounterOperandUiItem.StaticValue)?.value?.toString(),
        ),
    ) {
        DropdownField(
            items = allNumberFormatDropdownItems(),
            selectedItem = uiState.numberFormat,
            onItemSelected = onNumberFormatSelected,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = KlickrTheme.spacing.m),
            label = stringResource(R.string.field_number_condition_number_format_label),
        )
    }
}

@Composable
private fun DetectionCard(
    uiState: NumberConditionUiState,
    onShouldBeDetectedClicked: () -> Unit,
    onDetectionAreaClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        SwitchField(
            title = stringResource(R.string.field_condition_visibility_title),
            checked = uiState.shouldBeDetected,
            onCheckedChange = { onShouldBeDetectedClicked() },
            description = FieldDescription.Stable(
                texts = listOf(
                    stringResource(R.string.field_number_condition_visibility_desc_absent),
                    stringResource(R.string.field_number_condition_visibility_desc_present),
                ),
                selectedIndex = if (uiState.shouldBeDetected) 1 else 0,
            ),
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
}

@Composable
private fun EffectCard(
    effectDescription: String,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier.fillMaxWidth(),
        title = stringResource(R.string.field_number_condition_effect_title),
    ) {
        Text(
            text = effectDescription,
            style = KlickrTheme.typography.fieldDescription,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ThresholdCard(
    threshold: Int,
    onThresholdChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        val thresholdLabel = stringResource(R.string.item_image_condition_desc_threshold, threshold)
        SliderField(
            title = stringResource(R.string.generic_condition_threshold_title),
            value = threshold.toFloat(),
            onValueChange = { onThresholdChanged(it.toInt()) },
            valueRange = 0f..MAX_THRESHOLD,
            valueLabel = { thresholdLabel },
        )
    }
}

private const val TAG = "NumberConditionDialog"

@ScreenPreviews
@Composable
private fun NumberConditionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            NumberConditionDialog(
                uiState = NumberConditionUiState(
                    canBeSaved = true,
                    name = "Score",
                    nameError = false,
                    operator = ComparisonOperationDropdownItem(ComparisonOperation.GREATER),
                    operand = CounterOperandUiItem.StaticValue(150.0),
                    effectDescription = "The detected number must be greater than 150",
                    numberFormat = NumberFormatDropdownItem.Auto,
                    shouldBeDetected = true,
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
                onShouldBeDetectedClicked = {},
                onNumberFormatSelected = {},
                onDetectionAreaClicked = {},
                onThresholdChanged = {},
            )
        }
    }
}
