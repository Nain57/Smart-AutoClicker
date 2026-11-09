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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.ChildSelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.FieldChild
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SegmentedButtonsField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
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
        onEventTogglesClicked = dropUnlessResumed {
            val eventToggles = viewModel.getEventToggles() ?: return@dropUnlessResumed
            backStack.push(
                EventTogglesDestination(
                    scenarioEvents = viewModel.getScenarioEvents(),
                    eventToggles = eventToggles,
                    onConfirmClicked = viewModel::setEventToggles,
                ),
                displayOverCurrent = true,
            )
        },
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param onToggleAllTypeChanged called with the type applied to all events, or null to select the toggles manually.
 */
@Composable
internal fun ToggleEventDialog(
    uiState: ToggleEventUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onToggleAllTypeChanged: (ToggleEvent.ToggleType?) -> Unit,
    onEventTogglesClicked: () -> Unit,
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
                inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
            )

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                ToggleAllField(
                    toggleAllType = uiState.toggleAllType,
                    onToggleAllTypeChanged = onToggleAllTypeChanged,
                )

                HorizontalFieldDivider()

                EventTogglesField(
                    eventToggles = uiState.eventToggles,
                    onClick = onEventTogglesClicked,
                )
            }
        }
    }
}

@Composable
private fun ToggleAllField(
    toggleAllType: ToggleEvent.ToggleType?,
    onToggleAllTypeChanged: (ToggleEvent.ToggleType?) -> Unit,
) {
    val selectedIndex = toggleAllType.toButtonIndex()

    SegmentedButtonsField(
        title = stringResource(R.string.field_change_all_title),
        items = toggleTypeButtonItems,
        selectedIndex = selectedIndex,
        onSelectionChange = { index -> onToggleAllTypeChanged(index.toToggleType()) },
        selectionRequired = false,
        description = FieldDescription.Stable(
            texts = listOf(
                stringResource(R.string.field_change_all_desc_manual),
                stringResource(R.string.field_change_all_desc_enable_all),
                stringResource(R.string.field_change_all_desc_invert_all),
                stringResource(R.string.field_change_all_desc_disable_all),
            ),
            selectedIndex = if (selectedIndex == null) 0 else selectedIndex + 1,
        ),
    )
}

@Composable
private fun EventTogglesField(
    eventToggles: EventTogglesSummary,
    onClick: () -> Unit,
) {
    val isEmpty = eventToggles.totalCount == 0

    ChildSelectorField(
        title =
            if (isEmpty) stringResource(R.string.field_select_toggle_events_title_empty)
            else stringResource(R.string.field_select_toggle_events_title, eventToggles.totalCount),
        onClick = onClick,
        modifier = Modifier.tutorialMonitored(MonitoredViewType.TOGGLE_EVENT_DIALOG_SELECT_TOGGLES),
        children =
            if (isEmpty) emptyList()
            else listOf(
                FieldChild(icon = R.drawable.ds_ic_confirm, text = eventToggles.enableCount.toString()),
                FieldChild(icon = R.drawable.ic_invert, text = eventToggles.toggleCount.toString()),
                FieldChild(icon = R.drawable.ds_ic_cancel, text = eventToggles.disableCount.toString()),
            ),
        emptyDescription = stringResource(R.string.field_select_toggle_events_desc_empty),
        enabled = eventToggles.isEnabled,
    )
}

private const val TAG = "ToggleEventDialog"

@ScreenPreviews
@Composable
private fun ToggleEventDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ToggleEventDialog(
            uiState = ToggleEventUiState(
                canBeSaved = true,
                name = "Enable rewards",
                nameError = false,
                toggleAllType = null,
                eventToggles = EventTogglesSummary(isEnabled = true, enableCount = 2, toggleCount = 0, disableCount = 1),
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onToggleAllTypeChanged = {},
            onEventTogglesClicked = {},
        )
    }
}
