/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.click

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.actions.GESTURE_DURATION_MAX_VALUE
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_DELAY_MAX_MS
import com.buzbuz.smartautoclicker.feature.dumb.config.R
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.common.InfiniteValueUiState
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.common.RepeatCountField

/**
 * The configuration of a dumb click. Exactly one of the callbacks is called once the dialog is closed.
 *
 * The overlay windows are not restored after a process death, holding the callbacks in the destination is safe.
 *
 * @param dumbClick the click to configure.
 * @param onDumbClickSaved called with the configured click when the user saves it.
 * @param onDumbClickDeleted called with the configured click when the user deletes it.
 * @param onDumbClickDiscarded called when the dialog is closed without saving nor deleting.
 */
internal class DumbClickDestination(
    val dumbClick: DumbAction.DumbClick,
    val onDumbClickSaved: (DumbAction.DumbClick) -> Unit,
    val onDumbClickDeleted: (DumbAction.DumbClick) -> Unit,
    val onDumbClickDiscarded: () -> Unit,
) : DialogDestination

@Composable
internal fun DumbClickScreen(
    backStack: OverlayBackStack,
    destination: DumbClickDestination,
    viewModel: DumbClickViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === destination }
        onClosed()
    }
    val onDismiss: () -> Unit = { close(viewModel::discardDumbClick) }

    BackHandler(onBack = onDismiss)

    DumbClickDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveDumbClick) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteDumbClick) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onPressDurationChanged = viewModel::setPressDuration,
        onRepeatCountChanged = viewModel::setRepeatCount,
        onRepeatInfiniteClicked = viewModel::toggleInfiniteRepeat,
        onRepeatDelayChanged = viewModel::setRepeatDelay,
        onXChanged = viewModel::setPositionX,
        onYChanged = viewModel::setPositionY,
        onSelectPositionClicked = dropUnlessResumed(block = ::showPositionSelector),
    )
}

@Composable
internal fun DumbClickDialog(
    uiState: DumbClickDialogUiState,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onPressDurationChanged: (String) -> Unit,
    onRepeatCountChanged: (String) -> Unit,
    onRepeatInfiniteClicked: () -> Unit,
    onRepeatDelayChanged: (String) -> Unit,
    onXChanged: (String) -> Unit,
    onYChanged: (String) -> Unit,
    onSelectPositionClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.item_title_dumb_click),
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

            TextInputField(
                value = uiState.pressDuration,
                onValueChange = onPressDurationChanged,
                label = stringResource(R.string.input_field_label_click_press_duration),
                isError = uiState.pressDurationError,
                inputTransformation = digitsWithMaxLength(PRESS_DURATION_MAX_LENGTH),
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

            Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
                TextInputField(
                    value = uiState.positionX,
                    onValueChange = onXChanged,
                    label = stringResource(R.string.field_title_position_x),
                    modifier = Modifier.weight(1f),
                    inputTransformation = digitsWithMaxLength(POSITION_MAX_LENGTH),
                )

                TextInputField(
                    value = uiState.positionY,
                    onValueChange = onYChanged,
                    label = stringResource(R.string.field_title_position_y),
                    modifier = Modifier.weight(1f),
                    inputTransformation = digitsWithMaxLength(POSITION_MAX_LENGTH),
                )
            }

            IconTextButton(
                icon = R.drawable.ic_position,
                text = stringResource(R.string.button_title_position),
                onClick = onSelectPositionClicked,
                modifier = Modifier.fillMaxWidth(),
                style = IconTextButtonStyle.FilledTonal,
            )
        }
    }
}

// TODO: PositionSelectorMenu is not migrated to the Compose overlays for the dumb clicks yet. Push it with the position
//  of the click and its press duration, setting the selected point as the click position.
private fun showPositionSelector() {
    Log.w(TAG, "Position selection is not available yet")
}

private fun digitsWithMaxLength(maxLength: Int): InputTransformation =
    InputTransformation.digits().then(InputTransformation.maxLength(maxLength))

/** Enough digits for the maximum gesture duration. */
private val PRESS_DURATION_MAX_LENGTH = GESTURE_DURATION_MAX_VALUE.toString().length
/** Enough digits for the maximum repeat delay. */
private val REPEAT_DELAY_MAX_LENGTH = REPEAT_DELAY_MAX_MS.toString().length
/** Keeps the coordinates below [Int.MAX_VALUE]. */
private val POSITION_MAX_LENGTH = Int.MAX_VALUE.toString().length - 1

private const val TAG = "DumbClickDialog"

@ScreenPreviews
@Composable
private fun DumbClickDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        DumbClickDialog(
            uiState = DumbClickDialogUiState(
                canBeSaved = true,
                name = "Click on play",
                nameError = false,
                pressDuration = "50",
                pressDurationError = false,
                repeatCount = InfiniteValueUiState(value = "3", isInError = false, isInfinite = false),
                repeatDelay = "100",
                repeatDelayError = false,
                positionX = "540",
                positionY = "1200",
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onPressDurationChanged = {},
            onRepeatCountChanged = {},
            onRepeatInfiniteClicked = {},
            onRepeatDelayChanged = {},
            onXChanged = {},
            onYChanged = {},
            onSelectPositionClicked = {},
        )
    }
}
