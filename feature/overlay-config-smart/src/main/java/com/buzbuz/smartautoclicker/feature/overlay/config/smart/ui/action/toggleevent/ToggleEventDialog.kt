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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert

/**
 * The configuration of the edited toggle event action. The action edition must be started before pushing it, and this
 * dialog ends it: the action is either saved, deleted or discarded once closed.
 */
internal data object ToggleEventDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.TOGGLE_EVENT
}

@Composable
internal fun ToggleEventScreen(
    backStack: OverlayBackStack,
    viewModel: ToggleEventViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === ToggleEventDestination }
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

            Log.e(TAG, "Closing ToggleEventDialog because there is no action edited")
            backStack.popUpTo(inclusive = true) { it === ToggleEventDestination }
        }
    }

    ToggleEventDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveAction) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteAction) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onToggleAllTypeChanged = viewModel::setToggleAllType,
        onGroupToggleTypeChanged = viewModel::setGroupToggleType,
        onGroupExpandedChanged = viewModel::setGroupExpanded,
        onEventToggleTypeChanged = viewModel::setEventToggleType,
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param onToggleAllTypeChanged called with the type applied to all groups and events, or null to pick them one by one.
 */
@Composable
internal fun ToggleEventDialog(
    uiState: ToggleEventUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onToggleAllTypeChanged: (ToggleEvent.ToggleType?) -> Unit,
    onGroupToggleTypeChanged: (groupId: Identifier, type: ToggleEvent.ToggleType?) -> Unit,
    onGroupExpandedChanged: (groupId: Identifier, expanded: Boolean) -> Unit,
    onEventToggleTypeChanged: (eventId: Identifier, type: ToggleEvent.ToggleType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_toggle_event),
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

            ChangeAllCard(
                toggleAllType = uiState.toggleAllType,
                onToggleAllTypeChanged = onToggleAllTypeChanged,
            )

            Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
                TargetsSectionHeader(
                    isLocked = uiState.isListLocked,
                    changesCount = uiState.changesCount,
                )

                if (uiState.groups.isEmpty()) {
                    EmptyListContent(
                        title = stringResource(R.string.message_empty_scenario_events_title),
                        description = stringResource(R.string.message_empty_scenario_events_desc),
                    )
                } else {
                    GroupToggleTree(
                        groups = uiState.groups,
                        isLocked = uiState.isListLocked,
                        onGroupToggleTypeChanged = onGroupToggleTypeChanged,
                        onGroupExpandedChanged = onGroupExpandedChanged,
                        onEventToggleTypeChanged = onEventToggleTypeChanged,
                    )

                    Column(
                        modifier = Modifier.padding(horizontal = KlickrTheme.spacing.xs, vertical = KlickrTheme.spacing.s),
                        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
                    ) {
                        Text(
                            text = stringResource(R.string.message_toggle_event_disabled_group),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.message_toggle_event_disabled_performance),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangeAllCard(
    toggleAllType: ToggleEvent.ToggleType?,
    onToggleAllTypeChanged: (ToggleEvent.ToggleType?) -> Unit,
) {
    val description = when (toggleAllType) {
        null -> R.string.field_change_all_desc_manual
        ToggleEvent.ToggleType.ENABLE -> R.string.field_change_all_desc_enable_all
        ToggleEvent.ToggleType.TOGGLE -> R.string.field_change_all_desc_invert_all
        ToggleEvent.ToggleType.DISABLE -> R.string.field_change_all_desc_disable_all
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.field_change_all_title),
                    style = KlickrTheme.typography.listItemTitle,
                )
                Text(
                    text = stringResource(description),
                    style = KlickrTheme.typography.fieldDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SegmentedButtons(
                items = toggleTypeButtonItems,
                selectedIndex = toggleAllType.toButtonIndex(),
                onSelectionChange = { index -> onToggleAllTypeChanged(index.toToggleType()) },
                selectionRequired = false,
            )
        }
    }
}

@Composable
private fun TargetsSectionHeader(
    isLocked: Boolean,
    changesCount: Int,
) {
    Column(modifier = Modifier.padding(horizontal = KlickrTheme.spacing.xs)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.list_header_toggle_event_targets).uppercase(),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = when {
                    isLocked -> stringResource(R.string.message_toggle_event_list_locked)
                    changesCount == 0 -> stringResource(R.string.field_select_toggle_events_title_empty)
                    else -> pluralStringResource(R.plurals.item_toggle_event_changes_count, changesCount, changesCount)
                },
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    isLocked -> MaterialTheme.colorScheme.onSurfaceVariant
                    changesCount == 0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary
                },
            )
        }

        if (!isLocked && changesCount == 0) {
            Text(
                text = stringResource(R.string.field_select_toggle_events_desc_empty),
                style = KlickrTheme.typography.fieldDescription,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val TAG = "ToggleEventDialog"

@ScreenPreviews
@Composable
private fun ToggleEventDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ToggleEventDialog(
            uiState = ToggleEventUiState(
                canBeSaved = true,
                name = "Toggle event",
                nameError = false,
                toggleAllType = null,
                changesCount = 4,
                groups = listOf(
                    previewGroup(1L, "Farming", isExpanded = false, ToggleEvent.ToggleType.DISABLE, eventsCount = 2),
                    previewGroup(
                        id = 2L,
                        name = "Combat",
                        isExpanded = true,
                        toggleType = null,
                        eventsCount = 3,
                        eventTypes = listOf(ToggleEvent.ToggleType.ENABLE, ToggleEvent.ToggleType.TOGGLE),
                    ),
                    previewGroup(3L, "Daily rewards", isExpanded = false, null, eventsCount = 1, hiddenChanges = 1),
                ),
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onToggleAllTypeChanged = {},
            onGroupToggleTypeChanged = { _, _ -> },
            onGroupExpandedChanged = { _, _ -> },
            onEventToggleTypeChanged = { _, _ -> },
        )
    }
}
