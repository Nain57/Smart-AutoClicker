/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.counter

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterComparisonCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterSelectorField
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.operation.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination

/**
 * The configuration of the edited counter reached condition. The condition edition must be started before pushing it,
 * and this dialog ends it: the condition is either saved, deleted or discarded once closed.
 */
internal data object CounterReachedConditionDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.COUNTER_REACHED_CONDITION
}

@Composable
internal fun CounterReachedConditionScreen(
    backStack: OverlayBackStack,
    viewModel: CounterReachedConditionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === CounterReachedConditionDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert {
            close(viewModel::discardCondition)
        }
        else close(viewModel::discardCondition)
    }
    val pushCounterSelection: (onCounterSelected: (String) -> Unit) -> Unit = { onCounterSelected ->
        backStack.push(CounterSelectionDestination(onCounterSelected = onCounterSelected), displayOverCurrent = true)
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingCondition.collect { isEditingCondition ->
            if (isEditingCondition) return@collect

            Log.e(TAG, "Closing CounterReachedConditionDialog because there is no condition edited")
            backStack.popUpTo(inclusive = true) { it === CounterReachedConditionDestination }
        }
    }

    CounterReachedConditionDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveCondition) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteCondition) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onCounterClicked = dropUnlessResumed { pushCounterSelection(viewModel::setCounter) },
        onOperatorSelected = viewModel::setComparisonOperation,
        onOperandTypeSelected = viewModel::setOperandType,
        onStaticValueChanged = viewModel::setStaticValue,
        onOperandCounterClicked = dropUnlessResumed { pushCounterSelection(viewModel::setOperandCounter) },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun CounterReachedConditionDialog(
    uiState: CounterReachedConditionUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
    onOperatorSelected: (ComparisonOperationDropdownItem) -> Unit,
    onOperandTypeSelected: (CounterOperandType) -> Unit,
    onStaticValueChanged: (String) -> Unit,
    onOperandCounterClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_counter_reached),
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
                modifier = Modifier.tutorialMonitored(MonitoredViewType.COUNTER_REACHED_DIALOG_BUTTON_SAVE),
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

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                CounterSelectorField(
                    counter = uiState.counter,
                    onClick = onCounterClicked,
                    modifier = Modifier
                        .tutorialMonitored(MonitoredViewType.COUNTER_REACHED_DIALOG_FIELD_COUNTER_SELECTION),
                )
            }

            CounterComparisonCard(
                operator = uiState.operator,
                operand = uiState.operand,
                onOperatorSelected = onOperatorSelected,
                onOperandTypeSelected = onOperandTypeSelected,
                onStaticValueChanged = onStaticValueChanged,
                onCounterClicked = onOperandCounterClicked,
            )

            ContentCard(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.field_change_counter_check_effect_title),
            ) {
                Text(
                    text = uiState.effectDescription,
                    style = KlickrTheme.typography.fieldDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private const val TAG = "CounterReachedConditionDialog"

@ScreenPreviews
@Composable
private fun CounterReachedConditionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        CounterReachedConditionDialog(
            uiState = CounterReachedConditionUiState(
                canBeSaved = true,
                name = "Enough points",
                nameError = false,
                counter = Counter(counterName = "Score", defaultValue = 0.0, scenarioId = Identifier(id = 1L)),
                operator = ComparisonOperationDropdownItem(ComparisonOperation.GREATER_OR_EQUALS),
                operand = CounterOperandUiItem.StaticValue(100.0),
                effectDescription = "Fulfilled when Score is greater or equals to 100",
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onCounterClicked = {},
            onOperatorSelected = {},
            onOperandTypeSelected = {},
            onStaticValueChanged = {},
            onOperandCounterClicked = {},
        )
    }
}
