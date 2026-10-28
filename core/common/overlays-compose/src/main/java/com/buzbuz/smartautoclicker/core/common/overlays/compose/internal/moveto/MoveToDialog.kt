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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.moveto

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.R
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.MoveToDialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack

@Composable
internal fun MoveToScreen(
    destination: MoveToDialogDestination,
    backStack: OverlayBackStack,
    viewModel: MoveToViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler { backStack.pop() }

    MoveToDialog(
        uiState = uiState,
        onPositionChanged = viewModel::setPosition,
        onConfirmClicked = dropUnlessResumed {
            viewModel.getSelectedIndex()?.let { index ->
                backStack.pop()
                destination.onIndexSelected(index)
            }
        },
        onCancelClicked = dropUnlessResumed { backStack.pop() },
    )
}

@Composable
internal fun MoveToDialog(
    uiState: MoveToUiState,
    onPositionChanged: (String) -> Unit,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    AlertDialogContent(
        title = stringResource(R.string.dialog_move_to_title),
        modifier = modifier,
        confirmButton = {
            TextButton(onClick = onConfirmClicked, enabled = uiState.isPositionValid) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelClicked) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    ) {
        TextInputField(
            value = uiState.position,
            onValueChange = onPositionChanged,
            label = stringResource(R.string.dialog_move_to_position_label),
            modifier = Modifier.focusRequester(focusRequester),
            isError = !uiState.isPositionValid,
            errorText = "1 - ${uiState.maxPosition}",
            inputTransformation = InputTransformation.digits()
                .then(InputTransformation.maxLength(uiState.maxPosition.toString().length)),
        )
    }
}

@ComponentPreviews
@Composable
private fun MoveToDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(
            modifier = Modifier.width(320.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            MoveToDialog(
                uiState = MoveToUiState(position = "3", maxPosition = 12, isPositionValid = true),
                onPositionChanged = {},
                onConfirmClicked = {},
                onCancelClicked = {},
            )
        }
    }
}
