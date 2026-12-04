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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture

import android.graphics.Bitmap
import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FingerSelector
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.animateReorder
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.editor.GestureEditorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.editor.GestureEditorMode
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset.GestureOffsetDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ScreenConditionSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination

/**
 * The configuration of the edited gesture. The action edition must be started before pushing it, and this dialog ends
 * it: the action is either saved, deleted or discarded once closed.
 */
internal data object GestureDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.GESTURE
}

@Composable
internal fun GestureScreen(
    backStack: OverlayBackStack,
    viewModel: GestureViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === GestureDestination }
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
    val pushGestureEditor: (mode: GestureEditorMode) -> Unit = { mode ->
        viewModel.getEditedGesture()?.let { gesture -> backStack.push(GestureEditorDestination(gesture, mode)) }
    }
    val pushConditionSelection: (motionId: Identifier) -> Unit = { motionId ->
        backStack.push(
            ScreenConditionSelectionDestination(
                conditions = viewModel.getSelectableConditions(),
                onConditionSelected = { condition -> viewModel.setMotionCondition(motionId, condition) },
                onFirstDetectedSelected = { viewModel.setMotionOnDetectedCondition(motionId) },
            ),
            displayOverCurrent = true,
        )
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingAction.collect { isEditingAction ->
            if (isEditingAction) return@collect

            Log.e(TAG, "Closing GestureDialog because there is no action edited")
            backStack.popUpTo(inclusive = true) { it === GestureDestination }
        }
    }

    GestureDialog(
        uiState = uiState,
        bitmapProvider = viewModel::getConditionBitmap,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveAction) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteAction) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onFingerClicked = viewModel::selectFinger,
        onAddFingerClicked = viewModel::addFinger,
        onDeleteFingerClicked = viewModel::deleteFinger,
        onRecordFingerClicked = dropUnlessResumed {
            pushGestureEditor(
                GestureEditorMode.AllMotions(
                    fingerIndex = viewModel.getSelectedFingerIndex(),
                    onGestureEdited = viewModel::setEditedGesture,
                )
            )
        },
        onStartTimeChanged = viewModel::setFingerStartTime,
        onAddMoveClicked = viewModel::addMove,
        onAddWaitClicked = viewModel::addWait,
        motionCallbacks = GestureMotionCallbacks(
            onExpandToggled = viewModel::toggleMotionExpanded,
            onMoveUpClicked = viewModel::moveMotionUp,
            onMoveDownClicked = viewModel::moveMotionDown,
            onDeleteClicked = viewModel::deleteMotion,
            onDurationChanged = viewModel::setMotionDuration,
            onXChanged = viewModel::setMotionX,
            onYChanged = viewModel::setMotionY,
            onXCounterClicked = { motionId ->
                pushCounterSelection { counterName -> viewModel.setMotionXCounter(motionId, counterName) }
            },
            onYCounterClicked = { motionId ->
                pushCounterSelection { counterName -> viewModel.setMotionYCounter(motionId, counterName) }
            },
            onSelectPositionClicked = { motionId ->
                pushGestureEditor(
                    GestureEditorMode.SingleMotion(
                        motionId = motionId,
                        onPositionConfirmed = { position -> viewModel.setMotionPosition(motionId, position) },
                    )
                )
            },
            onConditionButtonClicked = { motionId, isOnCondition ->
                when {
                    isOnCondition -> viewModel.removeMotionCondition(motionId)
                    viewModel.shouldSelectCondition() -> pushConditionSelection(motionId)
                    else -> viewModel.setMotionOnDetectedCondition(motionId)
                }
            },
            onConditionClicked = pushConditionSelection,
            onOffsetClicked = { motionId ->
                backStack.push(
                    GestureOffsetDestination(
                        currentOffset = viewModel.getMotionOffset(motionId),
                        condition = viewModel.getMotionOffsetCondition(motionId),
                        onNewOffset = { offset -> viewModel.setMotionOffset(motionId, offset) },
                    ),
                    displayOverCurrent = true,
                )
            },
            onReleaseWhenSelected = viewModel::setReleaseWhen,
            onHoldDurationChanged = viewModel::setReleaseHoldDuration,
        ),
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param bitmapProvider loads the bitmap of the condition pressed on, null if it can't be loaded.
 */
@Composable
internal fun GestureDialog(
    uiState: GestureUiState?,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onFingerClicked: (Int) -> Unit,
    onAddFingerClicked: () -> Unit,
    onDeleteFingerClicked: () -> Unit,
    onRecordFingerClicked: () -> Unit,
    onStartTimeChanged: (String) -> Unit,
    onAddMoveClicked: () -> Unit,
    onAddWaitClicked: () -> Unit,
    motionCallbacks: GestureMotionCallbacks,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_gesture),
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

            GestureFingerCard(
                finger = uiState.finger,
                onFingerClicked = onFingerClicked,
                onAddFingerClicked = onAddFingerClicked,
                onDeleteFingerClicked = onDeleteFingerClicked,
                onRecordFingerClicked = onRecordFingerClicked,
                onStartTimeChanged = onStartTimeChanged,
            )

            uiState.motions.forEachIndexed { index, motion ->
                if (motion is GestureMotionUiState.Release) {
                    AddMotionCard(
                        isAddWaitVisible = uiState.isAddWaitVisible,
                        onAddMoveClicked = onAddMoveClicked,
                        onAddWaitClicked = onAddWaitClicked,
                    )
                }

                key(uiState.finger.selectedIndex, motion.id) {
                    GestureMotionCard(
                        motion = motion,
                        bitmapProvider = bitmapProvider,
                        callbacks = motionCallbacks,
                        modifier = Modifier.animateReorder(index, uiState.motions.size),
                    )
                }
            }
        }
    }
}

/** The selection of the finger displayed, and its timing. */
@Composable
private fun GestureFingerCard(
    finger: GestureFingerUiState,
    onFingerClicked: (Int) -> Unit,
    onAddFingerClicked: () -> Unit,
    onDeleteFingerClicked: () -> Unit,
    onRecordFingerClicked: () -> Unit,
    onStartTimeChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m)) {
            FingerSelector(
                fingerCount = finger.count,
                selectedIndex = finger.selectedIndex,
                onFingerClick = onFingerClicked,
                onAddClick = onAddFingerClicked,
                fingersInError = finger.indexesInError,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TitleAndDescription(
                    title = stringResource(R.string.item_header_finger_title, finger.selectedIndex + 1),
                    modifier = Modifier.weight(1f),
                    description = FieldDescription.Single(finger.durationDescription),
                    isError = finger.durationError,
                )
                IconTextButton(
                    icon = R.drawable.ic_position,
                    text = stringResource(R.string.item_header_button_capture),
                    onClick = onRecordFingerClicked,
                    style = IconTextButtonStyle.FilledTonal,
                )
                ActionIconButton(
                    icon = R.drawable.ds_ic_delete,
                    contentDescription = null,
                    onClick = onDeleteFingerClicked,
                    style = IconButtonStyle.Outlined,
                    enabled = finger.isDeletable,
                )
            }

            TextInputField(
                value = finger.startTimeMs,
                onValueChange = onStartTimeChanged,
                label = stringResource(R.string.item_header_finger_start_at),
                enabled = finger.isStartTimeEditable,
                inputTransformation = InputTransformation.digits().then(InputTransformation.maxLength(DURATION_MAX_LENGTH)),
            )
        }
    }
}

/** Adds a motion before the release of the finger. */
@Composable
private fun AddMotionCard(
    isAddWaitVisible: Boolean,
    onAddMoveClicked: () -> Unit,
    onAddWaitClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(MotionBorderWidth, colorResource(R.color.gesture_add_color)),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
            IconTextButton(
                icon = R.drawable.ds_ic_add,
                text = stringResource(R.string.item_title_gesture_move),
                onClick = onAddMoveClicked,
                modifier = Modifier.weight(1f),
                style = IconTextButtonStyle.Outlined,
            )
            if (isAddWaitVisible) {
                IconTextButton(
                    icon = R.drawable.ds_ic_add,
                    text = stringResource(R.string.item_title_gesture_wait),
                    onClick = onAddWaitClicked,
                    modifier = Modifier.weight(1f),
                    style = IconTextButtonStyle.Outlined,
                )
            }
        }
    }
}

private const val TAG = "GestureDialog"

@ScreenPreviews
@Composable
private fun GestureDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        GestureDialog(
            uiState = GestureUiState(
                canBeSaved = true,
                name = "Swipe up",
                nameError = false,
                finger = previewFingerUiState(),
                motions = listOf(
                    previewPressUiState(isExpanded = false),
                    previewMoveUiState(isExpanded = true),
                    previewReleaseUiState(isExpanded = false),
                ),
                isAddWaitVisible = true,
            ),
            bitmapProvider = { null },
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onFingerClicked = {},
            onAddFingerClicked = {},
            onDeleteFingerClicked = {},
            onRecordFingerClicked = {},
            onStartTimeChanged = {},
            onAddMoveClicked = {},
            onAddWaitClicked = {},
            motionCallbacks = previewGestureMotionCallbacks(),
        )
    }
}

@ComponentPreviews
@Composable
private fun GestureFingerCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                GestureFingerCard(
                    finger = previewFingerUiState(),
                    onFingerClicked = {},
                    onAddFingerClicked = {},
                    onDeleteFingerClicked = {},
                    onRecordFingerClicked = {},
                    onStartTimeChanged = {},
                )
                GestureFingerCard(
                    finger = previewFingerUiState().copy(
                        selectedIndex = 1,
                        indexesInError = setOf(1),
                        startTimeMs = "200",
                        isStartTimeEditable = true,
                        isDeletable = true,
                        durationDescription = "60200ms / 60000ms",
                        durationError = true,
                    ),
                    onFingerClicked = {},
                    onAddFingerClicked = {},
                    onDeleteFingerClicked = {},
                    onRecordFingerClicked = {},
                    onStartTimeChanged = {},
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun AddMotionCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            AddMotionCard(
                isAddWaitVisible = true,
                onAddMoveClicked = {},
                onAddWaitClicked = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}

private fun previewFingerUiState() = GestureFingerUiState(
    count = 2,
    selectedIndex = 0,
    indexesInError = emptySet(),
    startTimeMs = "0",
    isStartTimeEditable = false,
    isDeletable = false,
    durationDescription = "300ms / 60000ms",
    durationError = false,
)

internal fun previewPressUiState(isExpanded: Boolean) = GestureMotionUiState.Press(
    id = Identifier(id = 1L),
    isExpanded = isExpanded,
    description = "Press at [540, 1800]",
    isInError = false,
    position = GesturePositionUiState.Coordinates(x = "540", y = "1800"),
    offsetDescription = "None",
)

internal fun previewMoveUiState(isExpanded: Boolean) = GestureMotionUiState.Move(
    id = Identifier(id = 2L),
    isExpanded = isExpanded,
    description = "Move at [540, {top}]",
    isInError = false,
    canMoveUp = false,
    canMoveDown = false,
    position = GesturePositionUiState.Coordinates(x = "540", y = "{top}"),
    offsetDescription = "X=0 Y=0",
    durationMs = "300",
    durationError = false,
)

internal fun previewReleaseUiState(isExpanded: Boolean) = GestureMotionUiState.Release(
    id = Identifier(id = 3L),
    isExpanded = isExpanded,
    description = "Release immediately",
    isInError = false,
    isExpandable = true,
    releaseWhen = ReleaseWhenItem.Now,
    releaseWhenDescription = "Release the finger immediately.",
    holdDurationMs = null,
    holdDurationError = false,
)
