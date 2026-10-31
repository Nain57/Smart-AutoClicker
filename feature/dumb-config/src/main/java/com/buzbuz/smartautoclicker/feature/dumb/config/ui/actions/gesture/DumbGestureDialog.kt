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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.animateReorder
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_DELAY_MAX_MS
import com.buzbuz.smartautoclicker.feature.dumb.config.R
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.common.InfiniteValueUiState
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.common.RepeatCountField
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.common.digitsWithMaxLength

/**
 * The configuration of a dumb gesture. Exactly one of the callbacks is called once the dialog is closed.
 *
 * The overlay windows are not restored after a process death, holding the callbacks in the destination is safe.
 *
 * @param dumbGesture the gesture to configure.
 */
internal class DumbGestureDestination(
    val dumbGesture: DumbAction.DumbGesture,
    val onDumbGestureSaved: (DumbAction.DumbGesture) -> Unit,
    val onDumbGestureDeleted: (DumbAction.DumbGesture) -> Unit,
    val onDumbGestureDiscarded: () -> Unit,
) : DialogDestination

@Composable
internal fun DumbGestureScreen(
    backStack: OverlayBackStack,
    destination: DumbGestureDestination,
    viewModel: DumbGestureViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === destination }
        onClosed()
    }
    val onDismiss: () -> Unit = { close(viewModel::discardDumbGesture) }

    BackHandler(onBack = onDismiss)

    DumbGestureDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveDumbGesture) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteDumbGesture) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onRepeatCountChanged = viewModel::setRepeatCount,
        onRepeatInfiniteClicked = viewModel::toggleInfiniteRepeat,
        onRepeatDelayChanged = viewModel::setRepeatDelay,
        onFingerClicked = viewModel::selectFinger,
        onAddFingerClicked = viewModel::addFinger,
        onDeleteFingerClicked = viewModel::deleteFinger,
        onRecordFingerClicked = dropUnlessResumed {
            showFingerRecorder(viewModel.getEditedDumbGesture(), viewModel.getSelectedFingerIndex())
        },
        onStartTimeChanged = viewModel::setFingerStartTime,
        onAddMoveClicked = viewModel::addMove,
        onAddWaitClicked = viewModel::addWait,
        motionCallbacks = DumbGestureMotionCallbacks(
            onExpandToggled = viewModel::toggleMotionExpanded,
            onMoveUpClicked = viewModel::moveMotionUp,
            onMoveDownClicked = viewModel::moveMotionDown,
            onDeleteClicked = viewModel::deleteMotion,
            onDurationChanged = viewModel::setMotionDuration,
            onXChanged = viewModel::setMotionX,
            onYChanged = viewModel::setMotionY,
            onSelectPositionClicked = { motionId -> showMotionPositionSelector(viewModel.getEditedDumbGesture(), motionId) },
        ),
    )
}

@Composable
internal fun DumbGestureDialog(
    uiState: DumbGestureUiState,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onRepeatCountChanged: (String) -> Unit,
    onRepeatInfiniteClicked: () -> Unit,
    onRepeatDelayChanged: (String) -> Unit,
    onFingerClicked: (Int) -> Unit,
    onAddFingerClicked: () -> Unit,
    onDeleteFingerClicked: () -> Unit,
    onRecordFingerClicked: () -> Unit,
    onStartTimeChanged: (String) -> Unit,
    onAddMoveClicked: () -> Unit,
    onAddWaitClicked: () -> Unit,
    motionCallbacks: DumbGestureMotionCallbacks,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_gesture),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ic_delete,
                contentDescription = null,
                onClick = onDeleteClicked,
            )
            ActionIconButton(
                icon = R.drawable.ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
                enabled = uiState.canBeSaved,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            TextInputField(
                value = uiState.name,
                onValueChange = onNameChanged,
                label = stringResource(R.string.input_field_label_name),
                isError = uiState.nameError,
                inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
                TextInputField(
                    value = uiState.repeatDelay,
                    onValueChange = onRepeatDelayChanged,
                    label = stringResource(R.string.input_field_label_repeat_delay),
                    modifier = Modifier.weight(1f),
                    isError = uiState.repeatDelayError,
                    inputTransformation = digitsWithMaxLength(REPEAT_DELAY_MAX_LENGTH),
                )

                RepeatCountField(
                    state = uiState.repeatCount,
                    onValueChanged = onRepeatCountChanged,
                    onInfiniteClicked = onRepeatInfiniteClicked,
                    modifier = Modifier.weight(1f),
                )
            }

            DumbGestureFingerCard(
                finger = uiState.finger,
                onFingerClicked = onFingerClicked,
                onAddFingerClicked = onAddFingerClicked,
                onDeleteFingerClicked = onDeleteFingerClicked,
                onRecordFingerClicked = onRecordFingerClicked,
                onStartTimeChanged = onStartTimeChanged,
            )

            uiState.motions.forEachIndexed { index, motion ->
                if (motion is DumbGestureMotionUiState.Release) {
                    AddMotionCard(
                        isAddWaitVisible = uiState.isAddWaitVisible,
                        onAddMoveClicked = onAddMoveClicked,
                        onAddWaitClicked = onAddWaitClicked,
                    )
                }

                key(uiState.finger.selectedIndex, motion.id) {
                    DumbGestureMotionCard(
                        motion = motion,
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
private fun DumbGestureFingerCard(
    finger: DumbGestureFingerUiState,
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
                    icon = R.drawable.ic_delete,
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
                inputTransformation = digitsWithMaxLength(DURATION_MAX_LENGTH),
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
                icon = R.drawable.ic_add,
                text = stringResource(R.string.item_title_gesture_move),
                onClick = onAddMoveClicked,
                modifier = Modifier.weight(1f),
                style = IconTextButtonStyle.Outlined,
            )
            if (isAddWaitVisible) {
                IconTextButton(
                    icon = R.drawable.ic_add,
                    text = stringResource(R.string.item_title_gesture_wait),
                    onClick = onAddWaitClicked,
                    modifier = Modifier.weight(1f),
                    style = IconTextButtonStyle.Outlined,
                )
            }
        }
    }
}

// TODO: DumbGestureEditorOverlayMenu is not migrated to the Compose overlays yet. Push it in AllMotions mode for the
//  finger at fingerIndex, replacing the edited gesture with DumbGestureViewModel.setEditedDumbGesture.
private fun showFingerRecorder(gesture: DumbAction.DumbGesture, fingerIndex: Int) {
    Log.w(TAG, "Finger recording is not available yet, can't record finger $fingerIndex of $gesture")
}

// TODO: DumbGestureEditorOverlayMenu is not migrated to the Compose overlays yet. Push it in SingleMotion mode for the
//  motion, setting the confirmed position with DumbGestureViewModel.setMotionPosition.
private fun showMotionPositionSelector(gesture: DumbAction.DumbGesture, motionId: Identifier) {
    Log.w(TAG, "Position selection is not available yet, can't select position of $motionId in $gesture")
}

/** Enough digits for the maximum repeat delay. */
private val REPEAT_DELAY_MAX_LENGTH = REPEAT_DELAY_MAX_MS.toString().length

private const val TAG = "DumbGestureDialog"

@ScreenPreviews
@Composable
private fun DumbGestureDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        DumbGestureDialog(
            uiState = DumbGestureUiState(
                canBeSaved = true,
                name = "Swipe up",
                nameError = false,
                repeatCount = InfiniteValueUiState(value = "1", isInError = false, isInfinite = false),
                repeatDelay = "0",
                repeatDelayError = false,
                finger = previewFingerUiState(),
                motions = listOf(
                    previewPressUiState(isExpanded = false),
                    previewMoveUiState(isExpanded = true),
                    previewReleaseUiState(),
                ),
                isAddWaitVisible = true,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onRepeatCountChanged = {},
            onRepeatInfiniteClicked = {},
            onRepeatDelayChanged = {},
            onFingerClicked = {},
            onAddFingerClicked = {},
            onDeleteFingerClicked = {},
            onRecordFingerClicked = {},
            onStartTimeChanged = {},
            onAddMoveClicked = {},
            onAddWaitClicked = {},
            motionCallbacks = previewDumbGestureMotionCallbacks(),
        )
    }
}

@ComponentPreviews
@Composable
private fun DumbGestureFingerCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DumbGestureFingerCard(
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
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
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

private fun previewFingerUiState() = DumbGestureFingerUiState(
    count = 2,
    selectedIndex = 0,
    indexesInError = emptySet(),
    startTimeMs = "0",
    isStartTimeEditable = false,
    isDeletable = false,
    durationDescription = "300ms / 60000ms",
    durationError = false,
)
