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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.common

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.rememberSyncedTextFieldState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Content of a dialog requesting the name of a scenario.
 *
 * @param selectNameOnOpen true to select the whole name when the dialog opens, false to put the cursor at its end.
 */
@Composable
internal fun ScenarioNameDialog(
    title: String,
    name: String,
    nameError: Boolean,
    confirmEnabled: Boolean,
    onNameChanged: (String) -> Unit,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    modifier: Modifier = Modifier,
    selectNameOnOpen: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val nameState = rememberSyncedTextFieldState(name, onNameChanged, interactionSource)

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    // The selection is restored with the text, don't override it when the Activity is recreated
    var shouldSelectName by rememberSaveable { mutableStateOf(selectNameOnOpen) }
    LaunchedEffect(nameState) {
        if (!shouldSelectName) return@LaunchedEffect
        nameState.edit { selectAll() }
        shouldSelectName = false
    }

    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        AlertDialogContent(
            title = title,
            confirmButton = {
                TextButton(onClick = onConfirmClicked, enabled = confirmEnabled) {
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
                state = nameState,
                label = stringResource(R.string.input_field_label_scenario_name),
                modifier = Modifier.focusRequester(focusRequester),
                isError = nameError,
                inputTransformation = InputTransformation.maxLengthReject(integerResource(R.integer.name_max_length)),
                interactionSource = interactionSource,
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun ScenarioNameDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ScenarioNameDialog(
            title = stringResource(R.string.dialog_title_copy_scenario),
            name = "My cool scenario",
            nameError = false,
            confirmEnabled = true,
            onNameChanged = {},
            onConfirmClicked = {},
            onCancelClicked = {},
        )
    }
}
