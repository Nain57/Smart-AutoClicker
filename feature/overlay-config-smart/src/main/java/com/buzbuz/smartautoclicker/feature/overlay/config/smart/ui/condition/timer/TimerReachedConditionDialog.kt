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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.timer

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
import androidx.compose.foundation.text.input.then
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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert

/**
 * The configuration of the edited timer reached condition. The condition edition must be started before pushing it,
 * and this dialog ends it: the condition is either saved, deleted or discarded once closed.
 */
internal data object TimerReachedConditionDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.TIMER_REACHED_CONDITION
}

@Composable
internal fun TimerReachedConditionScreen(
    backStack: OverlayBackStack,
    viewModel: TimerReachedConditionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === TimerReachedConditionDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert {
            close(viewModel::discardCondition)
        }
        else close(viewModel::discardCondition)
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingCondition.collect { isEditingCondition ->
            if (isEditingCondition) return@collect

            Log.e(TAG, "Closing TimerReachedConditionDialog because there is no condition edited")
            backStack.popUpTo(inclusive = true) { it === TimerReachedConditionDestination }
        }
    }

    TimerReachedConditionDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveCondition) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteCondition) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onDurationChanged = viewModel::setDuration,
        onTimeUnitSelected = viewModel::setTimeUnit,
        onRestartClicked = viewModel::toggleRestartWhenReached,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun TimerReachedConditionDialog(
    uiState: TimerReachedConditionUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onDurationChanged: (String) -> Unit,
    onTimeUnitSelected: (TimeUnitDropdownItem) -> Unit,
    onRestartClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_timer_reached),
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
                modifier = Modifier.tutorialMonitored(MonitoredViewType.TIMER_REACHED_CONDITION_BUTTON_SAVE),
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextInputField(
                    value = uiState.duration,
                    onValueChange = onDurationChanged,
                    label = stringResource(R.string.input_field_label_timer_duration_no_unit),
                    modifier = Modifier
                        .weight(0.5f)
                        .tutorialMonitored(MonitoredViewType.TIMER_REACHED_CONDITION_FIELD_AFTER, uiState.duration),
                    isError = uiState.durationError,
                    inputTransformation = InputTransformation.digits()
                        .then(InputTransformation.maxLengthReject(DURATION_VALUE_MAX_LENGTH)),
                )

                TimeUnitDropdownField(
                    selectedUnit = uiState.unit,
                    onUnitSelected = onTimeUnitSelected,
                    modifier = Modifier.weight(0.5f),
                )
            }

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                SwitchField(
                    title = stringResource(R.string.field_timer_restart_title),
                    checked = uiState.restartWhenReached,
                    onCheckedChange = { onRestartClicked() },
                    modifier = Modifier.tutorialMonitored(MonitoredViewType.TIMER_REACHED_CONDITION_FIELD_RESTART),
                    description = FieldDescription.Stable(
                        texts = listOf(
                            stringResource(R.string.field_timer_restart_desc_off),
                            stringResource(R.string.field_timer_restart_desc_on),
                        ),
                        selectedIndex = if (uiState.restartWhenReached) 1 else 0,
                    ),
                )
            }
        }
    }
}

/** Keeps the duration in milliseconds below [Long.MAX_VALUE], even in hours. */
private const val DURATION_VALUE_MAX_LENGTH = 9

private const val TAG = "TimerReachedConditionDialog"

@ScreenPreviews
@Composable
private fun TimerReachedConditionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        TimerReachedConditionDialog(
            uiState = TimerReachedConditionUiState(
                canBeSaved = true,
                name = "Every 10 seconds",
                nameError = false,
                duration = "10",
                durationError = false,
                unit = TimeUnitDropdownItem.Seconds,
                restartWhenReached = true,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onDurationChanged = {},
            onTimeUnitSelected = {},
            onRestartClicked = {},
        )
    }
}
