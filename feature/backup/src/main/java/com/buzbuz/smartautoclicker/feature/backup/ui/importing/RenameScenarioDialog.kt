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
package com.buzbuz.smartautoclicker.feature.backup.ui.importing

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import com.buzbuz.smartautoclicker.core.common.backup.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.rememberSyncedTextFieldState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R

/** Changes the name a scenario will be imported with. Only the preview is changed, nothing is written. */
@Composable
internal fun RenameScenarioDialog(
    state: RenameDialogState,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(dismissOnClickOutside = false)) {
        RenameScenarioDialogContent(
            state = state,
            onNameChange = onNameChange,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun RenameScenarioDialogContent(
    state: RenameDialogState,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val nameState = rememberSyncedTextFieldState(state.name, onNameChange, interactionSource)

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    // The selection is restored with the text, don't override it when the Activity is recreated
    var shouldSelectName by rememberSaveable { mutableStateOf(true) }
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
            title = stringResource(R.string.backup_import_rename_title),
            confirmButton = {
                TextButton(onClick = onConfirm, enabled = state.isNameValid) {
                    Text(text = stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            },
        ) {
            TextInputField(
                state = nameState,
                label = stringResource(R.string.backup_import_rename_label),
                modifier = Modifier.focusRequester(focusRequester),
                isError = !state.isNameValid,
                errorText = stringResource(R.string.backup_import_rename_error),
                inputTransformation = InputTransformation.maxLengthReject(SCENARIO_NAME_MAX_LENGTH),
                interactionSource = interactionSource,
            )
        }
    }
}

/** Same as the scenario name fields of the rest of the app (`name_max_length` in `core:common:ui`). */
private const val SCENARIO_NAME_MAX_LENGTH = 60

@ComponentPreviews
@Composable
private fun RenameScenarioDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        RenameScenarioDialogContent(
            state = RenameDialogState(
                key = ScenarioKey(ScenarioKey.Type.SMART, 1),
                originalName = "Farm loop",
                name = "Farm loop",
            ),
            onNameChange = {},
            onConfirm = {},
            onDismiss = {},
        )
    }
}
