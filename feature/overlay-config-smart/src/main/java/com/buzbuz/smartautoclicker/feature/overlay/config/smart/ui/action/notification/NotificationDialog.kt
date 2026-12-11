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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.notification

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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterReferenceTextField
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushNotificationSettings
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination

/**
 * The configuration of the edited notification. The action edition must be started before pushing it, and this
 * dialog ends it: the action is either saved, deleted or discarded once closed.
 * The notification permission must be granted before pushing it.
 */
internal data object NotificationDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.NOTIFICATION
}

@Composable
internal fun NotificationScreen(
    backStack: OverlayBackStack,
    viewModel: NotificationViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === NotificationDestination }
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

            Log.e(TAG, "Closing NotificationDialog because there is no action edited")
            backStack.popUpTo(inclusive = true) { it === NotificationDestination }
        }
    }

    NotificationDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveAction) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteAction) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onMessageChanged = viewModel::setMessage,
        onAddCounterClicked = { cursorIndex ->
            backStack.push(
                CounterSelectionDestination(
                    onCounterSelected = { counterName -> viewModel.insertCounterReference(counterName, cursorIndex) },
                ),
                displayOverCurrent = true,
            )
        },
        onImportanceSelected = viewModel::setImportance,
        onNotificationSettingsClicked =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) dropUnlessResumed { backStack.pushNotificationSettings() }
            else null,
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param onAddCounterClicked called with the cursor position in the message, where the counter should be inserted.
 * @param onNotificationSettingsClicked null if the notification settings can't be opened on this device.
 */
@Composable
internal fun NotificationDialog(
    uiState: NotificationUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onMessageChanged: (String) -> Unit,
    onAddCounterClicked: (cursorIndex: Int) -> Unit,
    onImportanceSelected: (NotificationImportanceItem) -> Unit,
    onNotificationSettingsClicked: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_notification),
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
                    text = uiState.message,
                    label = stringResource(R.string.field_notification_message_text_label),
                    maxLength = MESSAGE_MAX_LENGTH,
                    onTextChanged = onMessageChanged,
                    onAddCounterClicked = onAddCounterClicked,
                    isError = uiState.messageError,
                )
            }

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                DropdownField(
                    items = notificationImportanceItems,
                    selectedItem = uiState.importance,
                    onItemSelected = onImportanceSelected,
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.field_dropdown_notification_importance_title),
                )

                if (onNotificationSettingsClicked != null) {
                    HorizontalFieldDivider()

                    Text(
                        text = stringResource(R.string.message_notification_config),
                        modifier = Modifier.padding(vertical = KlickrTheme.spacing.s),
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    IconTextButton(
                        icon = R.drawable.ds_ic_settings,
                        text = stringResource(R.string.button_notification_config),
                        onClick = onNotificationSettingsClicked,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private const val MESSAGE_MAX_LENGTH = 300

private const val TAG = "NotificationDialog"

@ScreenPreviews
@Composable
private fun NotificationDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        NotificationDialog(
            uiState = NotificationUiState(
                canBeSaved = true,
                name = "Notify me",
                nameError = false,
                message = "Clicked {clicks} times",
                messageError = false,
                importance = NotificationImportanceItem.Default,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onMessageChanged = {},
            onAddCounterClicked = {},
            onImportanceSelected = {},
            onNotificationSettingsClicked = {},
        )
    }
}
