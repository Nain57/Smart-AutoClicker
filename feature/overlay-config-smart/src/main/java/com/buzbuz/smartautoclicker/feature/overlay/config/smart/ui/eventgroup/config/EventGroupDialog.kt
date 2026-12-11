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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.config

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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushDeleteEventGroupWithAssociatedActionsAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushDeleteEventGroupWithEventsAlert

/**
 * The configuration of the edited event group. The group edition must be started before pushing it, and this dialog
 * ends it: the group is either saved, deleted or discarded once closed.
 */
internal data object EventGroupDestination : DialogDestination

@Composable
internal fun EventGroupScreen(
    backStack: OverlayBackStack,
    viewModel: EventGroupViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === EventGroupDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert {
            close(viewModel::discardGroup)
        }
        else close(viewModel::discardGroup)
    }
    val confirmDeleteWithRelatedActions: () -> Unit = {
        if (viewModel.isGroupHaveRelatedActions()) backStack.pushDeleteEventGroupWithAssociatedActionsAlert {
            close(viewModel::deleteGroup)
        }
        else close(viewModel::deleteGroup)
    }
    val onDelete: () -> Unit = {
        val eventCount = viewModel.getGroupEventCount()
        if (eventCount > 0) backStack.pushDeleteEventGroupWithEventsAlert(eventCount, confirmDeleteWithRelatedActions)
        else confirmDeleteWithRelatedActions()
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingEventGroup.collect { isEditingEventGroup ->
            if (isEditingEventGroup) return@collect

            Log.e(TAG, "Closing EventGroupDialog because there is no event group edited")
            backStack.popUpTo(inclusive = true) { it === EventGroupDestination }
        }
    }

    EventGroupDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveGroup) },
        onDeleteClicked = dropUnlessResumed(block = onDelete),
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onEnabledOnStartClicked = viewModel::toggleEnabledOnStart,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun EventGroupDialog(
    uiState: EventGroupUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onEnabledOnStartClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_event_group),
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

            SwitchField(
                title = stringResource(R.string.field_event_group_state_title),
                checked = uiState.enabledOnStart,
                onCheckedChange = { onEnabledOnStartClicked() },
                description = FieldDescription.Stable(
                    texts = listOf(
                        stringResource(R.string.field_event_group_state_desc_disabled),
                        stringResource(R.string.field_event_group_state_desc_enabled),
                    ),
                    selectedIndex = if (uiState.enabledOnStart) 1 else 0,
                ),
            )
        }
    }
}

private const val TAG = "EventGroupDialog"

@ScreenPreviews
@Composable
private fun EventGroupDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        EventGroupDialog(
            uiState = EventGroupUiState(
                canBeSaved = true,
                name = "Battle loop",
                nameError = false,
                enabledOnStart = true,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onEnabledOnStartClicked = {},
        )
    }
}
