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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.copy

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Copies a scenario, letting the user choose the name of the copy.
 *
 * @param onDismiss closes the dialog. Called by the user, or once the scenario is copied.
 */
@Composable
fun ScenarioCopyScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScenarioCopyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(uiState.isCopied) {
        if (uiState.isCopied) currentOnDismiss()
    }

    ScenarioCopyDialog(
        uiState = uiState,
        onConfirmClicked = viewModel::copyScenario,
        onCancelClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        modifier = modifier,
    )
}

@Composable
internal fun ScenarioCopyDialog(
    uiState: ScenarioCopyUiState,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        AlertDialogContent(
            title = stringResource(R.string.dialog_title_copy_scenario),
            confirmButton = {
                TextButton(onClick = onConfirmClicked, enabled = uiState.canBeSaved) {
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
                value = uiState.name,
                onValueChange = onNameChanged,
                label = stringResource(R.string.input_field_label_scenario_name),
                modifier = Modifier.focusRequester(focusRequester),
                isError = uiState.nameError,
                inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun ScenarioCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ScenarioCopyDialog(
            uiState = ScenarioCopyUiState(
                name = "My cool scenario",
                nameError = false,
                canBeSaved = true,
                isCopied = false,
            ),
            onConfirmClicked = {},
            onCancelClicked = {},
            onNameChanged = {},
        )
    }
}
