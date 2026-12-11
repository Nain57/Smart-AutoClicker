/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.settext

import android.os.Build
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

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterReferenceTextField
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination

/**
 * The configuration of the edited set text action. The action edition must be started before pushing it, and this
 * dialog ends it: the action is either saved, deleted or discarded once closed.
 */
internal data object SetTextDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.SET_TEXT
}

@Composable
internal fun SetTextScreen(
    backStack: OverlayBackStack,
    viewModel: SetTextViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === SetTextDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert {
            close(viewModel::discardAction)
        }
        else close(viewModel::discardAction)
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingAction.collect { isEditingAction ->
            if (isEditingAction) return@collect

            Log.e(TAG, "Closing SetTextDialog because there is no action edited")
            backStack.popUpTo(inclusive = true) { it === SetTextDestination }
        }
    }

    SetTextDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveAction) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteAction) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onTextToWriteChanged = viewModel::setTextToWrite,
        onAddCounterClicked = { cursorIndex ->
            backStack.push(
                CounterSelectionDestination(
                    onCounterSelected = { counterName -> viewModel.insertCounterReference(counterName, cursorIndex) },
                ),
                displayOverCurrent = true,
            )
        },
        onValidateInputChanged =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) viewModel::setValidateInput
            else null,
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param onAddCounterClicked called with the cursor position in the text, where the counter should be inserted.
 * @param onValidateInputChanged null if the input validation isn't supported on this device.
 */
@Composable
internal fun SetTextDialog(
    uiState: SetTextUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onTextToWriteChanged: (String) -> Unit,
    onAddCounterClicked: (cursorIndex: Int) -> Unit,
    onValidateInputChanged: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_set_text_action),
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
                inputTransformation = InputTransformation.maxLengthReject(integerResource(R.integer.name_max_length)),
            )

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                CounterReferenceTextField(
                    text = uiState.textToWrite,
                    label = stringResource(R.string.field_input_set_text_text_to_write_title),
                    maxLength = integerResource(R.integer.set_text_action_max_length),
                    onTextChanged = onTextToWriteChanged,
                    onAddCounterClicked = onAddCounterClicked,
                )
            }

            if (onValidateInputChanged != null) {
                ContentCard(modifier = Modifier.fillMaxWidth()) {
                    SwitchField(
                        title = stringResource(R.string.field_set_text_validate_title),
                        checked = uiState.validateInput,
                        onCheckedChange = onValidateInputChanged,
                        description = FieldDescription.Stable(
                            texts = listOf(
                                stringResource(R.string.field_set_text_validate_desc_disabled),
                                stringResource(R.string.field_set_text_validate_desc_enabled),
                            ),
                            selectedIndex = if (uiState.validateInput) 1 else 0,
                        ),
                    )
                }
            }

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.message_set_text_focus),
                    modifier = Modifier.padding(vertical = KlickrTheme.spacing.s),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private const val TAG = "SetTextDialog"

@ScreenPreviews
@Composable
private fun SetTextDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        SetTextDialog(
            uiState = SetTextUiState(
                canBeSaved = true,
                name = "Write score",
                nameError = false,
                textToWrite = "Score: {score}",
                validateInput = true,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onTextToWriteChanged = {},
            onAddCounterClicked = {},
            onValidateInputChanged = {},
        )
    }
}
