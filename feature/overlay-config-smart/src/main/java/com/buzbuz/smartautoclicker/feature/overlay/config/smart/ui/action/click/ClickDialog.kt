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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click

import android.graphics.Bitmap
import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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

import com.buzbuz.smartautoclicker.core.common.actions.GESTURE_DURATION_MAX_VALUE
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click.position.ClickPositionSelectorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset.GestureOffsetDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.position.GesturePositionField
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.selection.ScreenConditionSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination

/**
 * The configuration of the edited click. The action edition must be started before pushing it, and this dialog ends
 * it: the action is either saved, deleted or discarded once closed.
 */
internal data object ClickDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.CLICK
}

@Composable
internal fun ClickScreen(
    backStack: OverlayBackStack,
    viewModel: ClickViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === ClickDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert {
            close(viewModel::discardAction)
        }
        else close(viewModel::discardAction)
    }
    val pushCounterSelection: (onCounterSelected: (String) -> Unit) -> Unit = { onCounterSelected ->
        backStack.push(CounterSelectionDestination(onCounterSelected = onCounterSelected), displayOverCurrent = true)
    }
    val pushConditionSelection: () -> Unit = {
        backStack.push(
            ScreenConditionSelectionDestination(
                conditions = viewModel.getSelectableConditions(),
                onConditionSelected = viewModel::setConditionToBeClicked,
            ),
            displayOverCurrent = true,
        )
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingAction.collect { isEditingAction ->
            if (isEditingAction) return@collect

            Log.e(TAG, "Closing ClickDialog because there is no action edited")
            backStack.popUpTo(inclusive = true) { it === ClickDestination }
        }
    }

    ClickDialog(
        uiState = uiState,
        bitmapProvider = viewModel::getConditionBitmap,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveAction) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteAction) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onPressDurationChanged = viewModel::setPressDuration,
        onXChanged = viewModel::setPositionX,
        onYChanged = viewModel::setPositionY,
        onXCounterClicked = dropUnlessResumed { pushCounterSelection(viewModel::setPositionXCounter) },
        onYCounterClicked = dropUnlessResumed { pushCounterSelection(viewModel::setPositionYCounter) },
        onSelectPositionClicked = dropUnlessResumed {
            backStack.push(
                ClickPositionSelectorDestination(
                    initialPosition = viewModel.getLiteralPosition(),
                    pressDurationMs = viewModel.getPressDurationMs(),
                    onPositionSelected = viewModel::setPosition,
                ),
            )
        },
        onConditionButtonClicked = dropUnlessResumed {
            when {
                uiState?.position is GesturePositionUiState.OnCondition -> viewModel.removeClickOnCondition()
                viewModel.shouldSelectCondition() -> pushConditionSelection()
                else -> viewModel.setClickOnDetectedCondition()
            }
        },
        onConditionClicked = dropUnlessResumed(block = pushConditionSelection),
        onOffsetClicked = dropUnlessResumed {
            backStack.push(
                GestureOffsetDestination(currentOffset = viewModel.getOffset(), onNewOffset = viewModel::setOffset),
                displayOverCurrent = true,
            )
        },
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param bitmapProvider loads the bitmap of the condition clicked on, null if it can't be loaded.
 */
@Composable
internal fun ClickDialog(
    uiState: ClickUiState?,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onPressDurationChanged: (String) -> Unit,
    onXChanged: (String) -> Unit,
    onYChanged: (String) -> Unit,
    onXCounterClicked: () -> Unit,
    onYCounterClicked: () -> Unit,
    onSelectPositionClicked: () -> Unit,
    onConditionButtonClicked: () -> Unit,
    onConditionClicked: () -> Unit,
    onOffsetClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_click),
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
                modifier = Modifier.tutorialMonitored(MonitoredViewType.CLICK_DIALOG_BUTTON_SAVE),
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

            TextInputField(
                value = uiState.pressDuration,
                onValueChange = onPressDurationChanged,
                label = stringResource(R.string.input_field_label_click_press_duration),
                isError = uiState.pressDurationError,
                inputTransformation = InputTransformation.digits()
                    .then(InputTransformation.maxLength(PRESS_DURATION_MAX_LENGTH)),
            )

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                GesturePositionField(
                    position = uiState.position,
                    isConditionSelectionVisible = uiState.isConditionSelectionVisible,
                    bitmapProvider = bitmapProvider,
                    onXChanged = onXChanged,
                    onYChanged = onYChanged,
                    onXCounterClicked = onXCounterClicked,
                    onYCounterClicked = onYCounterClicked,
                    onSelectPositionClicked = onSelectPositionClicked,
                    onConditionButtonClicked = onConditionButtonClicked,
                    onConditionClicked = onConditionClicked,
                    selectPositionButtonModifier =
                        Modifier.tutorialMonitored(MonitoredViewType.CLICK_DIALOG_BUTTON_POSITION),
                    conditionButtonModifier =
                        Modifier.tutorialMonitored(MonitoredViewType.CLICK_DIALOG_BUTTON_CONDITION),
                )

                if (uiState.isOffsetVisible) {
                    HorizontalFieldDivider()
                    SelectorField(
                        title = stringResource(R.string.field_click_offset_title),
                        onClick = onOffsetClicked,
                        description = FieldDescription.Single(uiState.offsetDescription),
                    )
                }
            }
        }
    }
}

/** Enough digits for the maximum gesture duration. */
private val PRESS_DURATION_MAX_LENGTH = GESTURE_DURATION_MAX_VALUE.toString().length

private const val TAG = "ClickDialog"

@ScreenPreviews
@Composable
private fun ClickDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            ClickDialog(
                uiState = ClickUiState(
                    canBeSaved = true,
                    name = "Click on play",
                    nameError = false,
                    pressDuration = "50",
                    pressDurationError = false,
                    position = GesturePositionUiState.Coordinates(x = "540", y = "{offset}"),
                    isConditionSelectionVisible = true,
                    isOffsetVisible = true,
                    offsetDescription = "X=0 Y=0",
                ),
                bitmapProvider = { null },
                onSaveClicked = {},
                onDeleteClicked = {},
                onDismissClicked = {},
                onNameChanged = {},
                onPressDurationChanged = {},
                onXChanged = {},
                onYChanged = {},
                onXCounterClicked = {},
                onYCounterClicked = {},
                onSelectPositionClicked = {},
                onConditionButtonClicked = {},
                onConditionClicked = {},
                onOffsetClicked = {},
            )
        }
    }
}
