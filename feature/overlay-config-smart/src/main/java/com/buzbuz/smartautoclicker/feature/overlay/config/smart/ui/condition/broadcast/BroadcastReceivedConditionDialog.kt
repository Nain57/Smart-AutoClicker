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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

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
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushThirdPartyApp
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushThirdPartyAppFix
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.TargetDropdownField
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.ThirdPartyAppContent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.ThirdPartyAppUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.copyToClipboard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.getBroadcastSourceItems
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.message.pushThirdPartyMessageSelection
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.system.SystemEventSelectionDestination

/**
 * The configuration of the edited broadcast received condition. The condition edition must be started before pushing
 * it, and this dialog ends it: the condition is either saved, deleted or discarded once closed.
 */
internal data object BroadcastReceivedConditionDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.BROADCAST_RECEIVED_CONDITION
}

@Composable
internal fun BroadcastReceivedConditionScreen(
    backStack: OverlayBackStack,
    viewModel: BroadcastReceivedConditionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === BroadcastReceivedConditionDestination }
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

            Log.e(TAG, "Closing BroadcastReceivedConditionDialog because there is no condition edited")
            backStack.popUpTo(inclusive = true) { it === BroadcastReceivedConditionDestination }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshThirdPartyApps() }

    BroadcastReceivedConditionDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveCondition) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteCondition) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onSourceSelected = viewModel::setSource,
        onSystemEventClicked = dropUnlessResumed {
            backStack.push(
                SystemEventSelectionDestination(
                    currentAction = viewModel.getIntentAction(),
                    onEventSelected = { event -> viewModel.setIntentAction(event.action) },
                ),
                displayOverCurrent = true,
            )
        },
        onIntentActionChanged = viewModel::setIntentAction,
        onAppMessageChanged = viewModel::setAppMessage,
        onPickAppMessageClicked = { app ->
            backStack.pushThirdPartyMessageSelection(app, viewModel::setAppMessage)
        },
        onAppFixClicked = { app, status -> backStack.pushThirdPartyAppFix(context, app, status) },
        onCopyClicked = context::copyToClipboard,
        onOpenAppClicked = { packageName -> backStack.pushThirdPartyApp(context, packageName) },
        onClearWhenVerifiedChanged = viewModel::setClearWhenVerified,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun BroadcastReceivedConditionDialog(
    uiState: BroadcastReceivedConditionUiState?,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onSourceSelected: (BroadcastSource) -> Unit,
    onSystemEventClicked: () -> Unit,
    onIntentActionChanged: (String) -> Unit,
    onAppMessageChanged: (String) -> Unit,
    onPickAppMessageClicked: (ThirdPartyAppUiState) -> Unit,
    onAppFixClicked: (ThirdPartyApp, ThirdPartyAppStatus) -> Unit,
    onCopyClicked: (String) -> Unit,
    onOpenAppClicked: (packageName: String) -> Unit,
    onClearWhenVerifiedChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_broadcast_received),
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

        val maxLength = integerResource(R.integer.name_max_length)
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
                inputTransformation = InputTransformation.maxLengthReject(maxLength),
            )

            TargetDropdownField(
                items = uiState.sources,
                selectedValue = uiState.source,
                onValueSelected = onSourceSelected,
                label = stringResource(R.string.dropdown_broadcast_source_label),
            )

            // The fields can't share their state between two sources using the same content
            key(uiState.source) {
                when (val content = uiState.content) {
                    is BroadcastContentUiState.System -> SystemEventCard(
                        event = content.event,
                        onClick = onSystemEventClicked,
                    )

                    is BroadcastContentUiState.Raw -> TextInputField(
                        value = content.intentAction,
                        onValueChange = onIntentActionChanged,
                        label = stringResource(R.string.field_intent_broadcast_action_label),
                        isError = content.intentActionError,
                        inputTransformation = InputTransformation.maxLengthReject(maxLength),
                    )

                    is BroadcastContentUiState.App -> ThirdPartyAppContent(
                        uiState = content.app,
                        onMessageChanged = onAppMessageChanged,
                        onPickMessageClicked = dropUnlessResumed { onPickAppMessageClicked(content.app) },
                        onFixClicked = { status -> onAppFixClicked(content.app.app, status) },
                        onCopyClicked = onCopyClicked,
                        onOpenAppClicked = onOpenAppClicked,
                    )
                }
            }

            ClearWhenVerifiedCard(
                clearWhenVerified = uiState.clearWhenVerified,
                onClearWhenVerifiedChanged = onClearWhenVerifiedChanged,
            )
        }
    }
}

private const val TAG = "BroadcastReceivedConditionDialog"

@ScreenPreviews
@Composable
private fun BroadcastReceivedConditionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        BroadcastReceivedConditionDialog(
            uiState = BroadcastReceivedConditionUiState(
                canBeSaved = true,
                name = "Screen on",
                nameError = false,
                source = BroadcastSource.SYSTEM,
                sources = getBroadcastSourceItems(appsState = emptyMap(), keptSources = emptySet()),
                content = BroadcastContentUiState.System(SystemBroadcast.SCREEN_ON),
                clearWhenVerified = true,
            ),
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onSourceSelected = {},
            onSystemEventClicked = {},
            onIntentActionChanged = {},
            onAppMessageChanged = {},
            onPickAppMessageClicked = {},
            onAppFixClicked = { _, _ -> },
            onCopyClicked = {},
            onOpenAppClicked = {},
            onClearWhenVerifiedChanged = {},
        )
    }
}
