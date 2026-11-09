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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.navigation.getDebuggingNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief.SmartActionsBriefDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy.SmartActionsLegacyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushDeleteEventWithAssociatedActionsAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.brief.ScreenConditionsBriefDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.TriggerConditionListDestination

/**
 * The configuration of the edited event. The event edition must be started before pushing it, and this dialog ends
 * it: the event is either saved, deleted or discarded once closed.
 */
internal data object EventDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.EVENT
}

@Composable
internal fun EventScreen(
    backStack: OverlayBackStack,
    viewModel: EventDialogViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === EventDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert { close(viewModel::discardEvent) }
        else close(viewModel::discardEvent)
    }
    val onDelete: () -> Unit = {
        if (viewModel.isEventHaveRelatedActions()) backStack.pushDeleteEventWithAssociatedActionsAlert {
            close(viewModel::deleteEvent)
        }
        else close(viewModel::deleteEvent)
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingEvent.collect { isEditingEvent ->
            if (isEditingEvent) return@collect

            Log.e(TAG, "Closing EventDialog because there is no event edited")
            backStack.popUpTo(inclusive = true) { it === EventDestination }
        }
    }

    EventDialog(
        uiState = uiState,
        bitmapProvider = viewModel::getConditionBitmap,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveEvent) },
        onDeleteClicked = dropUnlessResumed(block = onDelete),
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setEventName,
        onConditionsClicked = dropUnlessResumed {
            if (uiState is EventDialogUiState.Trigger) backStack.push(TriggerConditionListDestination)
            else backStack.push(ScreenConditionsBriefDestination(initialFocusedIndex = 0))
        },
        onScreenConditionClicked = { index -> backStack.push(ScreenConditionsBriefDestination(index)) },
        onConditionOperatorChanged = viewModel::setConditionOperator,
        onActionsClicked = dropUnlessResumed {
            if (viewModel.isLegacyActionUiEnabled()) backStack.push(SmartActionsLegacyDestination)
            else backStack.push(SmartActionsBriefDestination(initialFocusedIndex = 0))
        },
        onActionClicked = { index ->
            if (viewModel.isLegacyActionUiEnabled()) backStack.push(SmartActionsLegacyDestination)
            else backStack.push(SmartActionsBriefDestination(index))
        },
        onEnabledOnStartClicked = viewModel::toggleEventState,
        onKeepDetectingClicked = viewModel::toggleKeepDetectingState,
        onCooldownClicked = viewModel::toggleCooldownState,
        onCooldownValueChanged = viewModel::setCooldownValue,
        onCooldownUnitSelected = viewModel::setCooldownTimeUnit,
        onTryClicked = dropUnlessResumed {
            viewModel.getTryInfo()?.let { (scenario, event) ->
                context.getDebuggingNavigator().pushTryEventMenu(backStack, scenario, event)
            }
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun EventDialog(
    uiState: EventDialogUiState?,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onConditionsClicked: () -> Unit,
    onScreenConditionClicked: (index: Int) -> Unit,
    onConditionOperatorChanged: (operator: Int) -> Unit,
    onActionsClicked: () -> Unit,
    onActionClicked: (index: Int) -> Unit,
    onEnabledOnStartClicked: () -> Unit,
    onKeepDetectingClicked: () -> Unit,
    onCooldownClicked: () -> Unit,
    onCooldownValueChanged: (String) -> Unit,
    onCooldownUnitSelected: (TimeUnitDropdownItem) -> Unit,
    onTryClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = when (uiState) {
            is EventDialogUiState.Screen -> stringResource(R.string.dialog_title_image_event)
            is EventDialogUiState.Trigger -> stringResource(R.string.dialog_title_trigger_event)
            null -> ""
        },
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
                modifier = Modifier.tutorialMonitored(MonitoredViewType.EVENT_DIALOG_BUTTON_SAVE),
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

            if (LocalDialogSizeClass.current.isTwoPanes) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                ) {
                    EventConditionsCard(
                        uiState = uiState,
                        bitmapProvider = bitmapProvider,
                        onConditionsClicked = onConditionsClicked,
                        onScreenConditionClicked = onScreenConditionClicked,
                        onConditionOperatorChanged = onConditionOperatorChanged,
                        modifier = Modifier.weight(1f),
                    )
                    EventActionsCard(
                        actions = uiState.actions,
                        onActionsClicked = onActionsClicked,
                        onActionClicked = onActionClicked,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                EventConditionsCard(
                    uiState = uiState,
                    bitmapProvider = bitmapProvider,
                    onConditionsClicked = onConditionsClicked,
                    onScreenConditionClicked = onScreenConditionClicked,
                    onConditionOperatorChanged = onConditionOperatorChanged,
                )
                EventActionsCard(
                    actions = uiState.actions,
                    onActionsClicked = onActionsClicked,
                    onActionClicked = onActionClicked,
                )
            }

            EventStateCard(
                uiState = uiState,
                onEnabledOnStartClicked = onEnabledOnStartClicked,
                onKeepDetectingClicked = onKeepDetectingClicked,
                onCooldownClicked = onCooldownClicked,
                onCooldownValueChanged = onCooldownValueChanged,
                onCooldownUnitSelected = onCooldownUnitSelected,
            )

            if (uiState is EventDialogUiState.Screen) {
                TryEventCard(canTryEvent = uiState.canTryEvent, onTryClicked = onTryClicked)
            }
        }
    }
}

@Composable
private fun TryEventCard(canTryEvent: Boolean, onTryClicked: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(TryEventCardBorderWidth, colorResource(R.color.event_test_color)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.item_title_try_element,
                    stringResource(R.string.dialog_title_image_event),
                ),
                modifier = Modifier.weight(1f),
                style = KlickrTheme.typography.cardTitle,
            )

            ActionIconButton(
                icon = R.drawable.ic_play_arrow,
                contentDescription = null,
                onClick = onTryClicked,
                style = IconButtonStyle.Filled,
                enabled = canTryEvent,
            )
        }
    }
}

private val TryEventCardBorderWidth = 2.dp

private const val TAG = "EventDialog"

@ScreenPreviews
@Composable
private fun EventDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {

            EventDialog(
                uiState = EventDialogUiState.Screen(
                    canBeSaved = false,
                    name = "Collect the daily reward",
                    nameError = false,
                    enabledOnStart = true,
                    conditionOperator = AND,
                    actions = listOf(
                        EventChildUiItem(icon = R.drawable.ic_action_click, name = "Click on reward", isInError = false),
                        EventChildUiItem(icon = R.drawable.ic_action_pause, name = "Wait", isInError = true),
                    ),
                    conditions = listOf(
                        previewScreenConditionItem(
                            name = "Red pixel",
                            visualization = ScreenConditionVisualization.Color(Color.RED),
                            isInError = false,
                        ),
                        previewScreenConditionItem(
                            name = "Victory",
                            visualization = ScreenConditionVisualization.Text("Victory"),
                            isInError = true,
                        ),
                    ),
                    keepDetecting = false,
                    cooldown = CooldownUiState(isEnabled = true, value = "5", unit = TimeUnitDropdownItem.Seconds),
                    canTryEvent = false,
                ),
                bitmapProvider = { null },
                onSaveClicked = {},
                onDeleteClicked = {},
                onDismissClicked = {},
                onNameChanged = {},
                onConditionsClicked = {},
                onScreenConditionClicked = {},
                onConditionOperatorChanged = {},
                onActionsClicked = {},
                onActionClicked = {},
                onEnabledOnStartClicked = {},
                onKeepDetectingClicked = {},
                onCooldownClicked = {},
                onCooldownValueChanged = {},
                onCooldownUnitSelected = {},
                onTryClicked = {},
            )
        }
    }
}
